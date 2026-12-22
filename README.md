# T6 学习刷题应用

广东职业技术学院《Spring Boot 应用开发》期末大作业 T6 选题的完整工程，采用 Spring Boot 3 + MySQL + Redis + Thymeleaf 实现，覆盖 G1～G6 六组接口、四个加分点、三类角色、知识点标签管理与 8 个可操作页面。

> 当前阶段：**前后端已完成**。前端采用 Thymeleaf 模板 + 原生 JS/CSS + 本地 ECharts 静态资源，不依赖 Node 构建与外部 CDN，打包后单个 jar 即可运行。

## 1. 技术栈

| 层次 | 选型 |
| --- | --- |
| 构建 | Maven 3.9+、JDK 21、Spring Boot 3.5.11 |
| 持久层 | MySQL 8.0、MyBatis-Plus 3.5.12（常规 CRUD）、PageHelper 2.1.0（分页） |
| 缓存 | Redis（`StringRedisTemplate`，Cache-Aside） |
| 鉴权 | HttpSession + `HandlerInterceptor` + `@RequireRole`，不使用 Spring Security 过滤器链 |
| 密码 | `spring-security-crypto` 的 BCrypt |
| 定时任务 | Spring `@Scheduled` |
| 前端 | Thymeleaf 模板、原生 JavaScript/CSS、本地 ECharts 5.6.0（`static/lib/echarts.min.js`） |

> 共存说明：PageHelper 2.1.0 的自动配置引用了原生 `MybatisAutoConfiguration`，因此保留 `mybatis-spring-boot-starter` 的类依赖，并在 `application.yml` 中排除该自动配置，由 MyBatis-Plus 接管 `SqlSessionFactory`，PageHelper 再把分页拦截器挂到同一个工厂上。

## 2. 本地启动

### 2.1 前置条件

- JDK 21、Maven 3.9+
- MySQL 8.0 已启动（默认 `localhost:3306`，`root / 123456`）
- Redis 已启动（默认 `localhost:6379`）

### 2.2 配置项

`src/main/resources/application.yml` 支持环境变量覆盖，默认值仅用于本地运行：

| 环境变量 | 默认值 | 说明 |
| --- | --- | --- |
| `DB_HOST` | `localhost` | MySQL 主机 |
| `DB_PORT` | `3306` | MySQL 端口 |
| `DB_NAME` | `study_quiz` | 数据库名（JDBC 自动创建） |
| `DB_USERNAME` | `root` | MySQL 用户名 |
| `DB_PASSWORD` | `123456` | MySQL 密码 |
| `REDIS_HOST` | `localhost` | Redis 主机 |
| `REDIS_PORT` | `6379` | Redis 端口 |
| `SQL_INIT_MODE` | `always` | 启动时是否执行 `schema.sql` 与 `data.sql`；生产环境设为 `never` |

### 2.3 启动

```bash
# 在项目根目录执行
mvn clean package -DskipTests
java -jar target/study-quiz-1.0.0.jar
# 或开发时：mvn spring-boot:run
```

启动后访问 `http://localhost:8080`，未登录会自动跳转到 `/login`。应用启动时默认执行 `src/main/resources/db/schema.sql` 与 `data.sql`（`CREATE TABLE IF NOT EXISTS` + `INSERT IGNORE`，可重复执行）。生产环境可通过环境变量 `SQL_INIT_MODE=never` 关闭自动初始化，改为手工导入这两个脚本后再启动。

### 2.4 演示账号

| 角色 | 账号 | 密码 | 说明 |
| --- | --- | --- | --- |
| 题库管理员/教师 `ADMIN` | `admin` | `123456` | 维护题库与知识点标签，查看全站练习与统计 |
| 学员 `STUDENT` | `student` | `123456` | 组卷、答题、错题本、个人统计 |
| 教研审核员 `REVIEWER` | `reviewer` | `123456` | 只读查看题库、全部练习记录与统计，不能修改数据或操作他人练习 |

密码在数据库中以 BCrypt 密文保存；种子数据自带 3 个知识点（SpringBoot / MySQL / Redis）与 15 道单选题（每个知识点 5 道）。

## 3. 已实现清单

| 要求 | 实现 |
| --- | --- |
| 角色与权限 | `ADMIN`、`STUDENT`、`REVIEWER` 三类角色；未登录 401，越权 403 |
| 知识点标签管理 | `GET/POST/PUT/DELETE /api/tags`；独立 `knowledge_tag` 表；改名同步更新题目并清理缓存；有题目占用时禁止删除 |
| G1 基础档案查询 | `GET /api/questions/{id}`（Redis 缓存）、`GET /api/questions`（PageHelper 分页 + 标签/关键字）、`GET /api/questions/tags` |
| G2 基础档案维护 | 新增、更新、单个逻辑删除、批量逻辑删除；仅 `ADMIN`，其他角色返回 403；题目标签必须已在知识点档案中维护 |
| G3 业务主单生成 | `POST /api/practices`：按知识点随机抽题或指定题目 ID 组卷；仅 `ADMIN`/`STUDENT`，教研审核员返回 403；服务端重算总题数/总分；写入题目/选项/答案/解析/分值快照 |
| G4 主单详情联查 | `GET /api/practices/{id}`：MyBatis XML 一次 `LEFT JOIN` + `<collection>` 返回主单与全部明细；本人或 `ADMIN`/`REVIEWER` 可查看 |
| G5 主单分页与条件查询 | `GET /api/practices`：状态、时间区间、关键字组合筛选 + PageHelper 分页；学员仅本人，管理员/教研审核员查看全部 |
| G6 状态流转与拦截 | `POST /api/practices/{id}/start`、`POST /api/practices/{id}/submit`；仅 `ADMIN`/`STUDENT` 且只能操作本人练习；五态状态机；条件更新（CAS）拦截越序与并发重复提交 |
| 加分点 1：题目与选项快照 | 组卷时冗余写入 `practice_item`，原题修改/删除后历史练习不受影响 |
| 加分点 2：并发提交幂等 | `UPDATE ... WHERE status='DOING' AND deadline >= NOW()` 条件更新，仅一个并发请求成功 |
| 加分点 3：限时交卷定时任务 | `@EnableScheduling` + `@Scheduled(fixedDelay=60000)` 批量置为 `EXPIRED`；交卷接口再做一次实时超时校验 |
| 加分点 4：错题本与统计 | 答错幂等写入/累计错题；错题列表、标记已掌握（仅 `ADMIN`/`STUDENT`）；2 条聚合 SQL 返回总体与知识点正确率 |
| 前端页面 | 8 个 Thymeleaf 页面：登录、题库、知识点管理、组卷、练习详情/答题、练习记录、错题本、学习统计；未登录跳转登录页，按角色显示菜单与按钮 |
| 工程规范 | Controller / Service / Mapper / Entity 分层；统一响应体；全局异常；参数校验；逻辑删除与审计字段；唯一约束 |
| 缓存一致性 | Cache-Aside：查题先读 Redis（TTL 30 分钟），题目更新/删除或知识点改名后删除对应缓存键；Redis 异常自动降级查库 |

### 3.1 前端页面与交互

| 页面 | 路由 | 模板 | 主要功能 |
| --- | --- | --- | --- |
| 登录 | `/login` | `login.html` | 用户名/密码必填校验、错误提示、三角色测试账号快捷填充 |
| 题库 | `/questions` | `questions.html` | 分页、知识点/关键字筛选、题目详情弹窗；`ADMIN` 可新增、编辑、单删、批量删除 |
| 知识点管理 | `/tags` | `tags.html` | 标签列表；`ADMIN` 可新增、编辑、删除，改名同步题目，有题目占用时提示错误；`REVIEWER` 只读 |
| 组卷练习 | `/compose` | `compose.html` | 按知识点随机抽题或手动勾选题目、设置限时，表单校验后生成练习单 |
| 练习详情 | `/practices/{id}` | `practice.html` | 状态跟踪、开始答题、倒计时、单选作答、交卷、自动批改结果与解析展示 |
| 练习记录 | `/practices` | `records.html` | 状态、日期区间、关键字组合筛选与分页；学员仅本人，管理员/审核员查看全部 |
| 错题本 | `/wrong` | `wrong.html` | 状态/知识点/关键字筛选、查看解析、标记已掌握 |
| 学习统计 | `/stats` | `stats.html` | 统计卡片、各知识点正确率柱状图、练习状态分布饼图（本地 ECharts）、知识点明细；管理员/审核员可按学员 ID 查询 |

角色菜单与按钮：未登录访问业务页面统一重定向到 `/login`；`ADMIN` 显示全部菜单；`STUDENT` 不显示知识点管理；`REVIEWER` 隐藏组卷练习与错题本，只读查看题库、知识点、全部练习记录与统计，后端对应写接口同样返回 403。

## 4. 目录结构

```
.
├── pom.xml
├── README.md
├── docs/                     # 设计报告、测试报告、接口文档、部署手册、验收单、图表等
├── src/main
│   ├── java/com/example/studyquiz
│   │   ├── StudyQuizApplication.java
│   │   ├── auth/          # 登录用户、接口鉴权拦截器、页面登录拦截器
│   │   ├── common/        # 统一响应、分页、异常、角色常量、选项 JSON 工具
│   │   ├── config/        # 拦截器注册、BCrypt、Jackson 时间格式
│   │   ├── controller/    # Auth / Question / KnowledgeTag / Practice / WrongQuestion / Stats
│   │   ├── dto/           # 请求体
│   │   ├── entity/        # 6 张表实体
│   │   ├── mapper/        # MyBatis-Plus Mapper + 自定义方法
│   │   ├── scheduler/     # 限时交卷定时任务
│   │   ├── service/       # 业务逻辑与缓存
│   │   ├── vo/            # 响应视图对象
│   │   └── web/           # Thymeleaf 页面路由与模板登录用户注入
│   └── resources
│       ├── application.yml
│       ├── db/schema.sql  # 6 张表建表脚本
│       ├── db/data.sql    # 3 个账号、3 个知识点、15 道题种子数据
│       ├── mapper/*.xml   # G4 联查、G5 分页、CAS、统计、错题本 SQL
│       ├── templates/     # 8 个页面模板、公共片段 fragments/common.html、错误页
│       └── static
│           ├── css/app.css
│           ├── js/        # api.js 与各页面交互脚本
│           └── lib/echarts.min.js
└── src/test/java/com/example/studyquiz/StudyQuizIntegrationTest.java
```

## 5. 数据库设计

6 张业务表（5 张核心业务表 + 知识点标签档案表），均含 `create_time`、`update_time`、`is_deleted`（0 未删 / 1 已删）：

- `sys_user`：用户与角色，`uk_username(username)`
- `knowledge_tag`：知识点标签档案，`uk_tag_name(tag_name)`
- `question`：题库档案，`uk_question_code(question_code)`，通过 `knowledge_tag` 字段关联知识点名称
- `practice_record`：练习主单，`uk_practice_no(practice_no)`
- `practice_item`：练习明细与题目快照，`uk_practice_question(practice_id, question_id)`、`uk_practice_sort(practice_id, sort_no)`
- `wrong_question`：错题本，`uk_user_question(user_id, question_id)`

关系：`sys_user 1:N practice_record 1:N practice_item`；`question 1:N practice_item`；`knowledge_tag 1:N question`（按标签名称逻辑关联）；`sys_user 1:N wrong_question N:1 question`。详细字段见 `src/main/resources/db/schema.sql`。

## 6. 快速自测

```bash
BASE=http://localhost:8080

# 未登录 401
curl -i "$BASE/api/questions"

# 管理员登录（保存 Cookie）
curl -c admin.cookie -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"123456"}' "$BASE/api/auth/login"

# 知识点标签列表与新增
curl -b admin.cookie "$BASE/api/tags"
curl -b admin.cookie -H "Content-Type: application/json" -X POST \
  -d '{"tagName":"Java基础","description":"Java 语言基础","sortNo":4}' "$BASE/api/tags"

# G1 分页
curl -b admin.cookie "$BASE/api/questions?pageNum=1&pageSize=5&tag=SpringBoot"

# 学员登录
curl -c student.cookie -H "Content-Type: application/json" \
  -d '{"username":"student","password":"123456"}' "$BASE/api/auth/login"

# G3 组卷（按知识点抽 5 题，限时 10 分钟）
curl -b student.cookie -H "Content-Type: application/json" \
  -d '{"knowledgeTag":"SpringBoot","count":5,"durationMinutes":10}' "$BASE/api/practices"

# G6 开始答题（把 {id} 换成上一步返回的练习 ID）
curl -b student.cookie -X POST "$BASE/api/practices/{id}/start"

# G6 交卷（itemId 为详情里的 items[].id）
curl -b student.cookie -H "Content-Type: application/json" \
  -d '{"answers":{"1":"A","2":"B"}}' "$BASE/api/practices/{id}/submit"

# 错题本与统计
curl -b student.cookie "$BASE/api/wrong-questions?pageNum=1&pageSize=10"
curl -b student.cookie "$BASE/api/stats/overview"

# 教研审核员登录（只读查看全部练习与统计）
curl -c reviewer.cookie -H "Content-Type: application/json" \
  -d '{"username":"reviewer","password":"123456"}' "$BASE/api/auth/login"
curl -b reviewer.cookie "$BASE/api/practices?pageNum=1&pageSize=10"
curl -b reviewer.cookie "$BASE/api/stats/overview"

# 教研审核员只读：组卷、开始/交卷、标记错题已掌握均应返回 403
curl -i -b reviewer.cookie -H "Content-Type: application/json" \
  -d '{"knowledgeTag":"SpringBoot","count":1,"durationMinutes":5}' "$BASE/api/practices"
curl -i -b reviewer.cookie -X POST "$BASE/api/practices/1/start"
curl -i -b reviewer.cookie -X PUT "$BASE/api/wrong-questions/1/master"

# 运行 JUnit 集成测试（需本地 MySQL 与 Redis 已启动）
mvn test
```

完整接口、入参出参、错误码与 curl 示例见 [docs/后端接口文档.md](docs/后端接口文档.md)。

## 7. 测试结论（本地实测）

已使用本地 MySQL 8.0.41、Redis 5.0.14、JDK 21、Maven 3.9.9 启动并逐项验证：

- 未登录 401、学员/教研审核员访问题库与知识点写接口 403、学员访问他人练习 403；
- 三类账号登录成功，教研审核员可只读查看全部练习详情、练习列表与统计，但不能开始/提交他人练习；
- G1 分页/标签/关键字、Redis 缓存写入（TTL 1800 秒）、更新/删除后缓存删除；
- 知识点标签：新增、重复 409、改名同步更新题目并清理题目缓存、有题目占用时删除 409、空标签删除成功、未维护标签创建题目 400；
- G2 新增、更新、单删、批量逻辑删除、重复编号 409、参数校验 400；
- G3 按知识点与按题目 ID 组卷，服务端重算总分，答案/解析在未批改前隐藏；
- G4 单条 SQL 联查（日志仅一条 `selectPracticeDetailById`）；
- G5 状态/时间/关键字组合筛选，学员仅本人、管理员与教研审核员查看全部；
- G6 越序提交 409、重复开始 409、重复提交 409、并发提交仅 1 个成功（另 1 个 409）；
- 快照隔离：原题修改或删除后，历史练习的题干/分值/判分结果不变；
- 限时：交卷实时校验超时并落为 `EXPIRED`；定时任务在下一轮扫描时把超时记录置为 `EXPIRED`（日志输出 `定时任务已将 1 份超时练习单置为 EXPIRED`）；
- 错题本：答错写入、重复答错累计 `wrong_count` 并重置为 `UNRESOLVED`、标记 `MASTERED`；
- 统计：总体与知识点正确率、管理员/教研审核员查看全站或指定学员；
- 教研审核员写接口拦截：组卷、开始答题、交卷、标记错题已掌握均返回 403（JUnit 覆盖）；
- 前端浏览器联调（Edge/Chromium）：22 项流程全部通过，页面脚本错误 0，覆盖登录校验、三角色菜单隔离、题库增删改查与批量删除、知识点增删改查、随机组卷、开始答题与倒计时、交卷自动批改、错题本查看解析与标记已掌握、手动选题组卷、练习记录组合筛选、ECharts 统计图表与教研审核员只读查看；
- JUnit 集成测试 `StudyQuizIntegrationTest`：3 项全部通过（未登录 401 与教研审核员只读 403、G6 状态机/幂等/错题写入、题库维护与知识点校验）。

## 8. 说明

- 仅支持单选题（A/B/C/D），自动批改采用字符串精确匹配。
- 鉴权采用 Session + Cookie，跨域前端联调时需通过代理或同源部署；接口文档使用 `-b cookie` 即可复现。
- 知识点名称全局唯一（逻辑删除后仍占用名称）；题目必须引用已维护的知识点；知识点改名会同步更新其下未删除题目。
- 题目编号全局唯一（逻辑删除后仍占用编号）；如需复用编号可改为物理删除或调整唯一索引。
- 教研审核员为只读角色：可查看题库、全部练习单与统计，不能修改题库/知识点；组卷、开始答题、交卷、标记错题已掌握等写接口在后端均返回 403。
- 错题本列表仅联查未逻辑删除的题目；被删除题目的历史练习仍可通过快照正常查看。
- 生产环境请通过环境变量配置数据库/Redis 地址与口令，并设置 `SQL_INIT_MODE=never` 关闭自动初始化，改为手工导入 SQL。

## 9 文档索引

| 文档 | 说明 |
| --- | --- |
| [docs/设计报告.md](docs/设计报告.md) | 按大作业 12 章模板编写的设计报告（含封面、目录、架构图、ER 图、状态机图、时序图、页面截图与性能数据） |
| [docs/后端接口文档.md](docs/后端接口文档.md) | 全部接口的入参、出参、错误码、权限矩阵与 curl 示例 |
| [docs/系统测试报告.md](docs/系统测试报告.md) | 功能用例 42 条、异常边界用例 18 条、缺陷清单、性能测试统计表、JUnit 与端到端联调结果 |
| [docs/需求追踪矩阵.md](docs/需求追踪矩阵.md) | 三层契约核对（PRD 编号 ↔ 接口/页面 ↔ 验收项）与上线阻断项清零说明 |
| [docs/AI协作记录表.md](docs/AI协作记录表.md) | 附件 2 模板：各阶段使用的模板/技能、提示词版本、AI 产出、人工评审与交付物 |
| [docs/云服务器上线验收单.md](docs/云服务器上线验收单.md) | 附件 3 模板：公网 URL、服务器规格、安全组、演示账号、自检结果与问题回归记录 |
| [docs/部署手册.md](docs/部署手册.md) | Ubuntu 云服务器部署步骤：JDK/MySQL/Redis、systemd、Nginx、安全组、日志与备份 |
| [docs/Postman与curl复现示例.md](docs/Postman与curl复现示例.md) | Postman 集合导入说明、curl 一键复现脚本与分组命令示例 |
| [docs/postman/T6学习刷题应用.postman_collection.json](docs/postman/T6学习刷题应用.postman_collection.json) | Postman Collection v2.1（9 个文件夹、36 个请求） |
| [docs/curl复现.sh](docs/curl复现.sh) | curl 全流程复现脚本（21 项断言） |
| [docs/项目计划与里程碑.md](docs/项目计划与里程碑.md) | M0～M5 里程碑计划、WBS 任务分解与当前进度 |
| [docs/images/](docs/images/) | 架构图、ER 图、状态机图、业务流程图、部署架构图与页面截图 |
| [docs/diagrams/](docs/diagrams/) | draw.io 图源文件与 PNG（系统架构图、ER 图、状态机图、交卷幂等时序图） |

> 提交前需由组员补充的内容：封面班级/成员姓名、个人体会、WorkBuddy 平台留痕截图（PRD、原型、计划看板、M0～M5）、真实公网部署信息与截图、上线后问题回归记录、AI 协作记录表中的提示词版本。
