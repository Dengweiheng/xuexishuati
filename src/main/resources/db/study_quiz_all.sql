-- ============================================================
-- T6 学习刷题应用：一键建库 + 建表 + 演示种子数据脚本（MySQL 8.0）
-- 说明：由 schema.sql 与 data.sql 合并生成，支持直接导入且可重复执行
-- ============================================================

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS study_quiz
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE study_quiz;

-- ============================================================
-- 一、建表脚本（来自 schema.sql）
-- ============================================================

CREATE TABLE IF NOT EXISTS sys_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username    VARCHAR(50)  NOT NULL COMMENT '登录账号',
    password    VARCHAR(100) NOT NULL COMMENT 'BCrypt 加密密码',
    nickname    VARCHAR(50)  NOT NULL DEFAULT '' COMMENT '昵称',
    role        VARCHAR(20)  NOT NULL DEFAULT 'STUDENT' COMMENT '角色：ADMIN / STUDENT',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted  TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删 / 1 已删',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户与角色表';

CREATE TABLE IF NOT EXISTS knowledge_tag (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    tag_name    VARCHAR(50)  NOT NULL COMMENT '知识点标签名称',
    description VARCHAR(200) NOT NULL DEFAULT '' COMMENT '标签说明',
    sort_no     INT          NOT NULL DEFAULT 0 COMMENT '排序号（升序）',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted  TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删 / 1 已删',
    PRIMARY KEY (id),
    UNIQUE KEY uk_tag_name (tag_name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '知识点标签档案表';

CREATE TABLE IF NOT EXISTS question (
    id             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    question_code  VARCHAR(40)   NOT NULL COMMENT '题目编号',
    knowledge_tag  VARCHAR(50)   NOT NULL COMMENT '知识点标签',
    title          VARCHAR(500)  NOT NULL COMMENT '题干',
    options_json   JSON          NOT NULL COMMENT 'A/B/C/D 选项 JSON',
    correct_answer CHAR(1)       NOT NULL COMMENT '正确答案：A/B/C/D',
    analysis       VARCHAR(1000) NOT NULL DEFAULT '' COMMENT '答案解析',
    score          INT           NOT NULL DEFAULT 10 COMMENT '分值',
    create_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted     TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删 / 1 已删',
    PRIMARY KEY (id),
    UNIQUE KEY uk_question_code (question_code),
    KEY idx_knowledge_tag (knowledge_tag)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '题库档案表';

CREATE TABLE IF NOT EXISTS practice_record (
    id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    practice_no      VARCHAR(40)  NOT NULL COMMENT '练习单号',
    user_id          BIGINT       NOT NULL COMMENT '所属学员 ID',
    title            VARCHAR(100) NOT NULL COMMENT '练习名称',
    knowledge_tag    VARCHAR(50)  NOT NULL DEFAULT '综合' COMMENT '所属知识点',
    total_count      INT          NOT NULL DEFAULT 0 COMMENT '总题数（服务端重算）',
    total_score      INT          NOT NULL DEFAULT 0 COMMENT '总分（服务端重算）',
    user_score       INT          NOT NULL DEFAULT 0 COMMENT '实得分',
    correct_count    INT          NOT NULL DEFAULT 0 COMMENT '答对题数',
    status           VARCHAR(20)  NOT NULL DEFAULT 'NOT_STARTED' COMMENT '状态：NOT_STARTED/DOING/SUBMITTED/GRADED/EXPIRED',
    duration_minutes INT          NOT NULL DEFAULT 10 COMMENT '限时时长（分钟）',
    start_time       DATETIME     NULL COMMENT '开始答题时间',
    deadline         DATETIME     NULL COMMENT '截止时间',
    submit_time      DATETIME     NULL COMMENT '交卷时间',
    create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted       TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删 / 1 已删',
    PRIMARY KEY (id),
    UNIQUE KEY uk_practice_no (practice_no),
    KEY idx_user_status (user_id, status),
    KEY idx_status_deadline (status, deadline),
    KEY idx_create_time (create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '练习主单表';

CREATE TABLE IF NOT EXISTS practice_item (
    id                BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    practice_id       BIGINT        NOT NULL COMMENT '练习主单 ID',
    question_id       BIGINT        NOT NULL COMMENT '原题目 ID',
    sort_no           INT           NOT NULL COMMENT '题号顺序',
    title_snapshot    VARCHAR(500)  NOT NULL COMMENT '题干快照',
    options_snapshot  JSON          NOT NULL COMMENT '选项快照',
    answer_snapshot   CHAR(1)       NOT NULL COMMENT '正确答案快照',
    analysis_snapshot VARCHAR(1000) NOT NULL DEFAULT '' COMMENT '解析快照',
    score_snapshot    INT           NOT NULL COMMENT '分值快照',
    user_answer       CHAR(1)       NULL COMMENT '学员作答',
    is_correct        TINYINT       NULL COMMENT '是否正确：0 错 / 1 对 / NULL 未批改',
    create_time       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted        TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删 / 1 已删',
    PRIMARY KEY (id),
    UNIQUE KEY uk_practice_question (practice_id, question_id),
    UNIQUE KEY uk_practice_sort (practice_id, sort_no),
    KEY idx_question_id (question_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '练习明细表（题目快照）';

CREATE TABLE IF NOT EXISTS wrong_question (
    id                BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id           BIGINT      NOT NULL COMMENT '学员 ID',
    question_id       BIGINT      NOT NULL COMMENT '题目 ID',
    wrong_count       INT         NOT NULL DEFAULT 1 COMMENT '累计错误次数',
    last_wrong_answer CHAR(1)     NULL COMMENT '最近一次错选',
    status            VARCHAR(20) NOT NULL DEFAULT 'UNRESOLVED' COMMENT '状态：UNRESOLVED / MASTERED',
    create_time       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted        TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删 / 1 已删',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_question (user_id, question_id),
    KEY idx_user_status (user_id, status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '错题本表';

-- ============================================================
-- 二、演示种子数据（来自 data.sql）
-- 演示账号：admin / 123456（ADMIN）、student / 123456（STUDENT）、reviewer / 123456（REVIEWER）
-- ============================================================

INSERT IGNORE INTO sys_user (username, password, nickname, role)
VALUES ('admin', '$2a$10$d2kW.bq8FivoxFvfWN8ubez/PxbaxPM3YL8dKwz2JoO7BZIcIX5qG', '题库管理员', 'ADMIN'),
       ('student', '$2a$10$4RRBE77x3Y/XySmJpTcXF.k7Z9fFWcK0UymAAYcjX0TXcjGyXBmM6', '演示学员', 'STUDENT'),
       ('reviewer', '$2a$10$4RRBE77x3Y/XySmJpTcXF.k7Z9fFWcK0UymAAYcjX0TXcjGyXBmM6', '教研审核员', 'REVIEWER');

INSERT IGNORE INTO knowledge_tag (tag_name, description, sort_no)
VALUES ('SpringBoot', 'Spring Boot 框架基础', 1),
       ('MySQL', 'MySQL 数据库基础', 2),
       ('Redis', 'Redis 缓存基础', 3);

INSERT IGNORE INTO question (question_code, knowledge_tag, title, options_json, correct_answer, analysis, score)
VALUES
('SB001', 'SpringBoot', 'Spring Boot 应用中，通常标注在主启动类上、用于开启自动配置的注解是？',
 '{"A":"@SpringBootApplication","B":"@Service","C":"@Repository","D":"@Controller"}', 'A',
 '@SpringBootApplication 是组合注解，包含 @SpringBootConfiguration、@EnableAutoConfiguration 和 @ComponentScan。', 10),
('SB002', 'SpringBoot', 'Spring Boot 默认推荐使用的配置文件名称是？',
 '{"A":"application.yml 或 application.properties","B":"web.xml","C":"pom.xml","D":"log4j.properties"}', 'A',
 'Spring Boot 会自动加载 classpath 下的 application.properties 或 application.yml。', 10),
('SB003', 'SpringBoot', '在 Spring Boot 中，读取 application.yml 里自定义配置项最常用的注解是？',
 '{"A":"@Value","B":"@Autowired","C":"@RequestMapping","D":"@TableName"}', 'A',
 '@Value 可以直接读取配置项；复杂配置也可以使用 @ConfigurationProperties 批量绑定。', 10),
('SB004', 'SpringBoot', 'Spring Boot 内置 Servlet 容器的默认 HTTP 端口是？',
 '{"A":"8080","B":"3306","C":"6379","D":"80"}', 'A',
 'Spring Boot 内置 Tomcat 的默认端口为 8080，可通过 server.port 修改。', 10),
('SB005', 'SpringBoot', '关于 @RestController 注解，下列说法正确的是？',
 '{"A":"相当于 @Controller 与 @ResponseBody 的组合","B":"只能用于返回 JSP 页面","C":"用于把接口注册为 Mapper","D":"用于开启数据库事务"}', 'A',
 '@RestController 表示控制器方法直接返回 JSON 等数据，而不是视图名称。', 10),

('DB001', 'MySQL', '在 MySQL 中，实现分页查询最常用的关键字是？',
 '{"A":"LIMIT","B":"ORDER BY","C":"GROUP BY","D":"HAVING"}', 'A',
 'LIMIT offset, size 可以限制查询返回的行数与起始位置，从而实现分页。', 10),
('DB002', 'MySQL', '下列哪一项不属于数据库事务的 ACID 特性？',
 '{"A":"原子性","B":"一致性","C":"隔离性","D":"可扩展性"}', 'D',
 'ACID 指原子性（Atomicity）、一致性（Consistency）、隔离性（Isolation）和持久性（Durability）。', 10),
('DB003', 'MySQL', 'InnoDB 存储引擎默认使用的索引结构是？',
 '{"A":"B+ 树","B":"哈希表","C":"跳表","D":"红黑树"}', 'A',
 'InnoDB 使用 B+ 树组织聚簇索引和二级索引，适合范围查询与排序。', 10),
('DB004', 'MySQL', '要保证某张表中某个字段的值不重复，应优先使用哪种约束？',
 '{"A":"UNIQUE","B":"DEFAULT","C":"NOT NULL","D":"AUTO_INCREMENT"}', 'A',
 'UNIQUE 唯一约束用于保证列值唯一，例如用户名、题目编号等。', 10),
('DB005', 'MySQL', '语句 SELECT COUNT(*) FROM student WHERE age > 18; 的作用是？',
 '{"A":"统计年龄大于 18 岁的学生人数","B":"删除年龄大于 18 岁的学生","C":"把学生年龄统一改为 18","D":"查询所有学生的成绩"}', 'A',
 'COUNT(*) 统计满足 WHERE 条件的记录数。', 10),

('RD001', 'Redis', 'Redis 服务默认监听的端口号是？',
 '{"A":"6379","B":"3306","C":"8080","D":"27017"}', 'A',
 'Redis 默认端口为 6379，可在配置文件中通过 port 修改。', 10),
('RD002', 'Redis', '在 Redis 中，保存单个字符串值（如验证码、缓存 JSON）最常用的数据类型是？',
 '{"A":"String","B":"List","C":"Hash","D":"Set"}', 'A',
 'String 是最基础的键值类型，适合保存序列化后的对象或单个值。', 10),
('RD003', 'Redis', '采用 Cache-Aside 模式保证缓存与数据库一致性时，更新数据库后通常应执行什么操作？',
 '{"A":"删除对应缓存","B":"永久保留旧缓存","C":"只修改缓存不修改数据库","D":"关闭缓存"}', 'A',
 '先更新数据库，再删除缓存；下一次读取缓存未命中时从数据库加载最新值并回填缓存。', 10),
('RD004', 'Redis', '为 Redis 中的键设置过期时间，应使用哪个命令？',
 '{"A":"EXPIRE","B":"DEL","C":"EXISTS","D":"KEYS"}', 'A',
 'EXPIRE key seconds 用于给指定键设置过期时间。', 10),
('RD005', 'Redis', '与关系型数据库相比，Redis 最突出的特点是？',
 '{"A":"基于内存、读写速度快","B":"必须使用 SQL 查询","C":"不支持键值存储","D":"只能保存二维表格"}', 'A',
 'Redis 是基于内存的键值数据库，常用于缓存、会话、计数器等高性能场景。', 10);
