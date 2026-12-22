#!/usr/bin/env bash
# T6 学习刷题应用 · curl 全流程复现脚本
# 用法：BASE=http://localhost:8080 bash docs/curl复现.sh
# 说明：脚本会向数据库写入一条 curl 复现练习与一道临时题目（已删除），建议在测试环境执行。

set -euo pipefail

BASE="${BASE:-http://localhost:8080}"
PYTHON="${PYTHON:-python3}"
if ! command -v "$PYTHON" >/dev/null 2>&1; then
  PYTHON="python"
fi

TMP="$(mktemp -d)"
trap 'rm -rf "$TMP" >/dev/null 2>&1 || true' EXIT

PASS=0
FAIL=0

check() {
  local name="$1" expected="$2" actual="$3"
  if [ "$expected" = "$actual" ]; then
    echo "[PASS] $name (HTTP $actual)"
    PASS=$((PASS + 1))
  else
    echo "[FAIL] $name (期望 HTTP $expected，实际 $actual)"
    FAIL=$((FAIL + 1))
  fi
}

# 发送请求并把响应体写入指定文件，输出 HTTP 状态码
req() {
  local out="$1"
  shift
  curl -s -o "$out" -w '%{http_code}' "$@"
}

# 从 JSON 文件按路径取值，例如 data.id、data.items[0].id
json_get() {
  "$PYTHON" - "$1" "$2" <<'PY'
import json
import sys

with open(sys.argv[1], encoding="utf-8") as f:
    cur = json.load(f)
for part in sys.argv[2].split("."):
    if "[" in part:
        key, idx = part[:-1].split("[")
        if key:
            cur = cur[key]
        cur = cur[int(idx)]
    else:
        cur = cur[part]
print(cur)
PY
}

echo "== 目标服务：$BASE =="

# 1. 未登录 401
code=$(req "$TMP/unauth.json" "$BASE/api/questions?pageNum=1&pageSize=5")
check "未登录访问题目列表" 401 "$code"

# 2. 管理员登录
code=$(req "$TMP/admin-login.json" -c "$TMP/admin.cookie" \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"123456"}' \
  "$BASE/api/auth/login")
check "管理员登录" 200 "$code"

# 3. G1 题目分页与详情
code=$(req "$TMP/questions.json" -b "$TMP/admin.cookie" \
  "$BASE/api/questions?pageNum=1&pageSize=5&tag=SpringBoot")
check "G1 题目分页（按知识点）" 200 "$code"

code=$(req "$TMP/question-detail.json" -b "$TMP/admin.cookie" "$BASE/api/questions/1")
check "G1 题目详情（Redis 缓存）" 200 "$code"

# 4. G2 新增 / 更新 / 删除题目
CODE="CURL$(date +%H%M%S)"
code=$(req "$TMP/question-create.json" -b "$TMP/admin.cookie" \
  -H "Content-Type: application/json" \
  -d "{\"questionCode\":\"$CODE\",\"knowledgeTag\":\"SpringBoot\",\"title\":\"curl 复现临时题目\",\"options\":{\"A\":\"a\",\"B\":\"b\",\"C\":\"c\",\"D\":\"d\"},\"correctAnswer\":\"A\",\"analysis\":\"临时题目\",\"score\":5}" \
  "$BASE/api/questions")
check "G2 新增题目" 200 "$code"
NEW_QID=$(json_get "$TMP/question-create.json" "data.id")

code=$(req "$TMP/question-update.json" -b "$TMP/admin.cookie" -X PUT \
  -H "Content-Type: application/json" \
  -d "{\"questionCode\":\"$CODE\",\"knowledgeTag\":\"SpringBoot\",\"title\":\"curl 复现临时题目（已更新）\",\"options\":{\"A\":\"a\",\"B\":\"b\",\"C\":\"c\",\"D\":\"d\"},\"correctAnswer\":\"B\",\"analysis\":\"临时题目\",\"score\":5}" \
  "$BASE/api/questions/$NEW_QID")
check "G2 更新题目" 200 "$code"

code=$(req "$TMP/question-delete.json" -b "$TMP/admin.cookie" -X DELETE \
  "$BASE/api/questions/$NEW_QID")
check "G2 逻辑删除题目" 200 "$code"

# 5. 学员登录
code=$(req "$TMP/student-login.json" -c "$TMP/student.cookie" \
  -H "Content-Type: application/json" \
  -d '{"username":"student","password":"123456"}' \
  "$BASE/api/auth/login")
check "学员登录" 200 "$code"

# 6. G3 组卷（按知识点抽 2 题）
code=$(req "$TMP/practice-create.json" -b "$TMP/student.cookie" \
  -H "Content-Type: application/json" \
  -d '{"title":"curl 复现练习","knowledgeTag":"SpringBoot","count":2,"durationMinutes":10}' \
  "$BASE/api/practices")
check "G3 组卷生成练习单" 200 "$code"
PRACTICE_ID=$(json_get "$TMP/practice-create.json" "data.id")
ITEM1=$(json_get "$TMP/practice-create.json" "data.items[0].id")
ITEM2=$(json_get "$TMP/practice-create.json" "data.items[1].id")
echo "     practiceId=$PRACTICE_ID, item1=$ITEM1, item2=$ITEM2"

# 7. G4 详情联查
code=$(req "$TMP/practice-detail.json" -b "$TMP/student.cookie" \
  "$BASE/api/practices/$PRACTICE_ID")
check "G4 练习详情多表联查" 200 "$code"

# 8. G5 分页与组合筛选
code=$(req "$TMP/practices.json" -b "$TMP/student.cookie" \
  "$BASE/api/practices?pageNum=1&pageSize=10&status=NOT_STARTED&keyword=curl")
check "G5 练习记录组合筛选" 200 "$code"

# 9. G6 开始答题
code=$(req "$TMP/start.json" -b "$TMP/student.cookie" -X POST \
  "$BASE/api/practices/$PRACTICE_ID/start")
check "G6 开始答题" 200 "$code"

# 10. G6 交卷（第 1 题选 A，第 2 题选 B）
ANSWERS="{\"answers\":{\"$ITEM1\":\"A\",\"$ITEM2\":\"B\"}}"
code=$(req "$TMP/submit.json" -b "$TMP/student.cookie" \
  -H "Content-Type: application/json" \
  -d "$ANSWERS" \
  "$BASE/api/practices/$PRACTICE_ID/submit")
check "G6 交卷并自动批改" 200 "$code"

# 11. G6 重复交卷应 409
code=$(req "$TMP/submit-again.json" -b "$TMP/student.cookie" \
  -H "Content-Type: application/json" \
  -d "$ANSWERS" \
  "$BASE/api/practices/$PRACTICE_ID/submit")
check "G6 重复交卷拦截" 409 "$code"

# 12. 错题本与统计
code=$(req "$TMP/wrong.json" -b "$TMP/student.cookie" \
  "$BASE/api/wrong-questions?pageNum=1&pageSize=10")
check "错题本分页" 200 "$code"

code=$(req "$TMP/stats.json" -b "$TMP/student.cookie" "$BASE/api/stats/overview")
check "学习统计概览" 200 "$code"

# 13. 教研审核员只读与越权拦截
code=$(req "$TMP/reviewer-login.json" -c "$TMP/reviewer.cookie" \
  -H "Content-Type: application/json" \
  -d '{"username":"reviewer","password":"123456"}' \
  "$BASE/api/auth/login")
check "教研审核员登录" 200 "$code"

code=$(req "$TMP/reviewer-practices.json" -b "$TMP/reviewer.cookie" \
  "$BASE/api/practices?pageNum=1&pageSize=10")
check "审核员只读查看全部练习" 200 "$code"

code=$(req "$TMP/reviewer-create-practice.json" -b "$TMP/reviewer.cookie" \
  -H "Content-Type: application/json" \
  -d '{"knowledgeTag":"SpringBoot","count":1,"durationMinutes":5}' \
  "$BASE/api/practices")
check "审核员组卷拦截" 403 "$code"

code=$(req "$TMP/reviewer-create-question.json" -b "$TMP/reviewer.cookie" \
  -H "Content-Type: application/json" \
  -d '{"questionCode":"CURL403","knowledgeTag":"SpringBoot","title":"越权","options":{"A":"a","B":"b","C":"c","D":"d"},"correctAnswer":"A","score":5}' \
  "$BASE/api/questions")
check "审核员写题库拦截" 403 "$code"

code=$(req "$TMP/reviewer-master.json" -b "$TMP/reviewer.cookie" -X PUT \
  "$BASE/api/wrong-questions/1/master")
check "审核员标记错题拦截" 403 "$code"

echo "== 完成：通过 $PASS 项，失败 $FAIL 项 =="
if [ "$FAIL" -ne 0 ]; then
  exit 1
fi
