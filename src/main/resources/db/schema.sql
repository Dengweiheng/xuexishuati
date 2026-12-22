-- T6 学习刷题应用建表脚本（MySQL 8.0）
-- 6 张业务表（含知识点标签档案）均包含审计字段 create_time / update_time 与逻辑删除字段 is_deleted。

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
