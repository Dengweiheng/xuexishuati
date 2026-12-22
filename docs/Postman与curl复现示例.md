# T6 学习刷题应用 · Postman 与 curl 复现示例

本文档提供两种可复现方式：**Postman 集合**（导入后按顺序执行）与 **curl 脚本 / 手工命令**。接口字段与错误码的完整定义见 [后端接口文档](后端接口文档.md)。

## 1 准备

1. 启动 MySQL 8.0、Redis 与 Spring Boot 应用（默认 `http://localhost:8080`）；
2. 确保已执行种子数据（默认 3 个账号 `admin`、`student`、`reviewer`，密码均为 `123456`；3 个知识点、15 道题）；
3. 使用 curl 时，`-c` 保存登录 Cookie、`-b` 携带 Cookie；使用 Postman 时，登录响应的 `JSESSIONID` 会由 Cookie Jar 自动保存。

## 2 Postman 集合

集合文件：`docs/postman/T6学习刷题应用.postman_collection.json`（Postman Collection v2.1，共 9 个文件夹、36 个请求）。

导入步骤：Postman → Import → 选择该 JSON 文件；集合变量已预置 `baseUrl=http://localhost:8080`、`questionId`、`tagId`、`practiceId`、`itemId1`、`itemId2`、`wrongId`。

执行顺序与预期结果：

| 文件夹 | 关键请求 | 预期 |
| --- | --- | --- |
| 01 鉴权 | 未登录访问题目列表 | 401（需先清空 Postman 中该域名的 Cookie） |
| 01 鉴权 | 登录-管理员 `admin` | 200，返回 `role=ADMIN` |
| 02 知识点标签 | 列表、新增、更新、删除 | 200；重复名称 409；有题目占用时删除 409 |
| 03 G1 | 题目详情、分页（知识点/关键字） | 200，返回分页结构与题目详情 |
| 04 G2 | 新增、更新、单删、批量删 | 200；重复编号 409；未维护知识点 400 |
| 05 学员登录与 G3 | 登录 `student`、按知识点组卷、指定题目组卷 | 200；测试脚本自动保存 `practiceId`、`itemId1`、`itemId2` |
| 06 G4/G5 | 练习详情、练习记录分页、组合筛选 | 200；详情一次返回主单与明细 |
| 07 G6 | 开始答题、重复开始、交卷、重复交卷 | 200 / 409 / 200 / 409 |
| 08 错题本与统计 | 错题分页、标记已掌握、统计概览 | 200；错题本包含答错题目 |
| 09 审核员只读 | 登录 `reviewer`、查询练习、组卷、新增题目、标记错题 | 查询 200；写操作均 403 |

> 提示：Postman 的 Cookie Jar 按域名保存 Cookie，同一集合中后执行的登录会覆盖前一个账号的会话。请按上表顺序执行，或使用 Collection Runner 一次跑完。

## 3 curl 一键复现脚本

脚本文件：`docs/curl复现.sh`（需要 bash、curl、python3 或 python）。

```bash
# 在项目根目录执行（默认 http://localhost:8080）
bash docs/curl复现.sh

# 指定其他地址
BASE=http://localhost:8080 bash docs/curl复现.sh
```

脚本依次验证：未登录 401 → 管理员登录 → G1 分页/详情 → G2 新增/更新/删除 → 学员登录 → G3 组卷 → G4 详情 → G5 组合筛选 → G6 开始/交卷/重复交卷 409 → 错题本/统计 → 审核员只读 200 与写操作 403，共 21 项断言。全部通过时输出 `通过 21 项，失败 0 项`。

> 脚本会写入一条“curl 复现练习”记录和一道已删除的临时题目，建议在测试环境执行。

## 4 分组 curl 示例

### 4.1 鉴权

```bash
BASE=http://localhost:8080

# 未登录访问接口：401
curl -i "$BASE/api/questions"

# 管理员登录并保存 Cookie
curl -c admin.cookie -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"123456"}' "$BASE/api/auth/login"

# 当前用户
curl -b admin.cookie "$BASE/api/auth/me"
```

### 4.2 G1 基础档案查询

```bash
# 题目详情（首次查库并写 Redis 缓存）
curl -b admin.cookie "$BASE/api/questions/1"

# 题目分页 + 知识点筛选
curl -b admin.cookie "$BASE/api/questions?pageNum=1&pageSize=5&tag=SpringBoot"

# 题目分页 + 关键字
curl -b admin.cookie "$BASE/api/questions?pageNum=1&pageSize=10&keyword=Redis"

# 知识点名称列表
curl -b admin.cookie "$BASE/api/questions/tags"
```

### 4.3 G2 基础档案维护（仅 ADMIN）

```bash
# 新增题目
curl -b admin.cookie -H "Content-Type: application/json" \
  -d '{"questionCode":"Q9001","knowledgeTag":"SpringBoot","title":"示例题目","options":{"A":"a","B":"b","C":"c","D":"d"},"correctAnswer":"A","analysis":"示例解析","score":10}' \
  "$BASE/api/questions"

# 更新题目（把 {id} 换成上一步返回的 data.id）
curl -b admin.cookie -X PUT -H "Content-Type: application/json" \
  -d '{"questionCode":"Q9001","knowledgeTag":"SpringBoot","title":"示例题目（更新）","options":{"A":"a","B":"b","C":"c","D":"d"},"correctAnswer":"B","analysis":"更新解析","score":10}' \
  "$BASE/api/questions/{id}"

# 单个逻辑删除
curl -b admin.cookie -X DELETE "$BASE/api/questions/{id}"

# 批量逻辑删除
curl -b admin.cookie -X DELETE -H "Content-Type: application/json" \
  -d '{"ids":[9001,9002]}' "$BASE/api/questions/batch"
```

### 4.4 G3 业务主单生成

```bash
# 学员登录
curl -c student.cookie -H "Content-Type: application/json" \
  -d '{"username":"student","password":"123456"}' "$BASE/api/auth/login"

# 按知识点随机抽题（限时 10 分钟）
curl -b student.cookie -H "Content-Type: application/json" \
  -d '{"title":"SpringBoot 专项练习","knowledgeTag":"SpringBoot","count":5,"durationMinutes":10}' \
  "$BASE/api/practices"

# 指定题目 ID 组卷
curl -b student.cookie -H "Content-Type: application/json" \
  -d '{"title":"手动选题练习","questionIds":[1,2,3],"durationMinutes":15}' \
  "$BASE/api/practices"
```

响应中 `data.id` 为练习单 ID，`data.items[].id` 为明细 ID，后续 G4/G6 使用。

### 4.5 G4 主单详情多表联查

```bash
curl -b student.cookie "$BASE/api/practices/{practiceId}"
```

### 4.6 G5 主单分页与条件查询

```bash
# 学员查询本人练习
curl -b student.cookie "$BASE/api/practices?pageNum=1&pageSize=10"

# 组合筛选：状态 + 时间区间 + 关键字
curl -b student.cookie "$BASE/api/practices?pageNum=1&pageSize=10&status=GRADED&startTime=2026-01-01&endTime=2026-12-31&keyword=SpringBoot"
```

### 4.7 G6 状态流转与拦截

```bash
# 开始答题
curl -b student.cookie -X POST "$BASE/api/practices/{practiceId}/start"

# 交卷（itemId 为详情中的 items[].id）
curl -b student.cookie -H "Content-Type: application/json" \
  -d '{"answers":{"{itemId1}":"A","{itemId2}":"B"}}' \
  "$BASE/api/practices/{practiceId}/submit"

# 重复交卷：409
curl -i -b student.cookie -H "Content-Type: application/json" \
  -d '{"answers":{"{itemId1}":"A","{itemId2}":"B"}}' \
  "$BASE/api/practices/{practiceId}/submit"
```

### 4.8 错题本与统计

```bash
curl -b student.cookie "$BASE/api/wrong-questions?pageNum=1&pageSize=10"
curl -b student.cookie -X PUT "$BASE/api/wrong-questions/{wrongId}/master"
curl -b student.cookie "$BASE/api/stats/overview"
```

### 4.9 教研审核员只读与 403 验证

```bash
curl -c reviewer.cookie -H "Content-Type: application/json" \
  -d '{"username":"reviewer","password":"123456"}' "$BASE/api/auth/login"

# 只读查询：200
curl -b reviewer.cookie "$BASE/api/practices?pageNum=1&pageSize=10"
curl -b reviewer.cookie "$BASE/api/stats/overview"

# 写操作：均 403
curl -i -b reviewer.cookie -H "Content-Type: application/json" \
  -d '{"knowledgeTag":"SpringBoot","count":1,"durationMinutes":5}' "$BASE/api/practices"
curl -i -b reviewer.cookie -X POST "$BASE/api/practices/1/start"
curl -i -b reviewer.cookie -X PUT "$BASE/api/wrong-questions/1/master"
curl -i -b reviewer.cookie -H "Content-Type: application/json" \
  -d '{"questionCode":"Q9002","knowledgeTag":"SpringBoot","title":"越权","options":{"A":"a","B":"b","C":"c","D":"d"},"correctAnswer":"A","score":5}' \
  "$BASE/api/questions"
```

## 5 常见问题

| 现象 | 处理 |
| --- | --- |
| 所有请求返回 401 | 未保存或未携带 Cookie；确认登录成功，curl 使用 `-c/-b`，Postman 检查 Cookie Jar |
| 审核员请求返回 200 而不是 403 | 上一个登录账号的 Cookie 仍生效；重新登录 `reviewer` 或清理 Cookie 后重试 |
| 组卷返回 400 题目不足 | 该知识点可用题目数量小于 `count`；减少题量或改用已维护的知识点 |
| 新增题目返回 400 知识点未维护 | 先在 `/api/tags` 新增对应知识点，或使用种子数据中的 `SpringBoot`、`MySQL`、`Redis` |
| 交卷返回 409 | 已超时、未开始、重复提交或并发提交被拦截；查看响应 `message` |
| 端口被占用 / 服务未启动 | 确认 8080 未被占用，查看应用启动日志与 MySQL、Redis 状态 |
