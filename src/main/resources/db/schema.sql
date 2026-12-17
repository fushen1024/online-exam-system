-- Run once against a fresh DEVELOPMENT schema only.
-- ============================================================================
-- 在线考试系统 · 数据库建表脚本
-- MySQL 8.0 / utf8mb4 / InnoDB
-- 依据 docs/02-数据库设计.md
-- ============================================================================

CREATE DATABASE IF NOT EXISTS exam_system_demo
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE exam_system_demo;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------------------------------------------------------
-- 1. sys_user 账号表
-- ----------------------------------------------------------------------------
CREATE TABLE sys_user (
  id            BIGINT        NOT NULL AUTO_INCREMENT,
  username      VARCHAR(50)   NOT NULL COMMENT '登录名：学生=学号，教师/管理员=工号',
  password_hash VARCHAR(100)  NOT NULL COMMENT 'BCrypt 哈希',
  real_name     VARCHAR(50)   NOT NULL COMMENT '姓名（用于水印与成绩单）',
  student_no    VARCHAR(30)   NULL     COMMENT '学号（学生必填），用于水印',
  role          VARCHAR(20)   NOT NULL COMMENT 'ADMIN / TEACHER / STUDENT',
  phone         VARCHAR(20)   NULL,
  email         VARCHAR(100)  NULL,
  enabled       TINYINT(1)    NOT NULL DEFAULT 1 COMMENT '1 启用 / 0 停用',
  fail_count    INT           NOT NULL DEFAULT 0 COMMENT '连续登录失败次数',
  lock_until    DATETIME      NULL     COMMENT '锁定截止时间',
  last_login_at DATETIME      NULL,
  created_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username),
  UNIQUE KEY uk_student_no (student_no),
  KEY idx_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='账号';

-- ----------------------------------------------------------------------------
-- 2. sys_login_log 登录日志
-- ----------------------------------------------------------------------------
CREATE TABLE sys_login_log (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  user_id    BIGINT      NULL COMMENT '账号不存在时为 NULL',
  username   VARCHAR(50) NOT NULL,
  success    TINYINT(1)  NOT NULL DEFAULT 0,
  ip         VARCHAR(50) NULL,
  user_agent VARCHAR(255) NULL,
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_user_time (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='登录日志';

-- ----------------------------------------------------------------------------
-- 3. class_info 班级表
-- ----------------------------------------------------------------------------
CREATE TABLE class_info (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  name          VARCHAR(100) NOT NULL,
  class_code    CHAR(6)      NOT NULL COMMENT '6 位班级码',
  teacher_id    BIGINT       NOT NULL,
  description   VARCHAR(255) NULL,
  student_count INT          NOT NULL DEFAULT 0 COMMENT '冗余计数',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_class_code (class_code),
  KEY idx_teacher (teacher_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='班级';

-- ----------------------------------------------------------------------------
-- 4. class_member 班级成员表
-- ----------------------------------------------------------------------------
CREATE TABLE class_member (
  id         BIGINT   NOT NULL AUTO_INCREMENT,
  class_id   BIGINT   NOT NULL,
  student_id BIGINT   NOT NULL,
  joined_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_class_student (class_id, student_id),
  KEY idx_student (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='班级成员';

-- ----------------------------------------------------------------------------
-- 5. question_type 题型字典表
-- ----------------------------------------------------------------------------
CREATE TABLE question_type (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  name        VARCHAR(50) NOT NULL,
  answer_form VARCHAR(20) NOT NULL COMMENT 'SINGLE / MULTI / JUDGE / TEXT',
  teacher_id  BIGINT      NULL COMMENT 'NULL 表示系统内置题型',
  sort_order  INT         NOT NULL DEFAULT 0,
  enabled     TINYINT(1)  NOT NULL DEFAULT 1,
  created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_teacher (teacher_id),
  UNIQUE KEY uk_teacher_name (teacher_id, name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='题型字典';

-- ----------------------------------------------------------------------------
-- 6. question 题目表
-- ----------------------------------------------------------------------------
CREATE TABLE question (
  id               BIGINT        NOT NULL AUTO_INCREMENT,
  type_id          BIGINT        NOT NULL,
  teacher_id       BIGINT        NOT NULL,
  stem             TEXT          NOT NULL,
  stem_hash        CHAR(32)      NOT NULL COMMENT '题干规范化后 MD5',
  answer           VARCHAR(500)  NULL COMMENT '客观题答案',
  reference_answer TEXT          NULL,
  rubric           TEXT          NULL,
  analysis         TEXT          NULL,
  difficulty       TINYINT       NOT NULL DEFAULT 3 COMMENT '1-5',
  knowledge        VARCHAR(100)  NULL,
  default_score    DECIMAL(5,1)  NOT NULL DEFAULT 1.0,
  enabled          TINYINT(1)    NOT NULL DEFAULT 1 COMMENT '软删除标志',
  created_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_teacher_type (teacher_id, type_id, enabled),
  KEY idx_stem_hash (teacher_id, stem_hash),
  KEY idx_difficulty (teacher_id, difficulty),
  KEY idx_knowledge (teacher_id, knowledge)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='题目';

-- ----------------------------------------------------------------------------
-- 7. question_option 选项表
-- ----------------------------------------------------------------------------
CREATE TABLE question_option (
  id          BIGINT     NOT NULL AUTO_INCREMENT,
  question_id BIGINT     NOT NULL,
  label       CHAR(1)    NOT NULL COMMENT 'A/B/C/D…',
  content     TEXT       NOT NULL,
  is_correct  TINYINT(1) NOT NULL DEFAULT 0,
  sort_order  INT        NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_question (question_id, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='题目选项';

-- ----------------------------------------------------------------------------
-- 8. paper_rule 组卷规则主表
-- ----------------------------------------------------------------------------
CREATE TABLE paper_rule (
  id               BIGINT        NOT NULL AUTO_INCREMENT,
  teacher_id       BIGINT        NOT NULL,
  name             VARCHAR(100)  NOT NULL,
  total_score      DECIMAL(6,1)  NOT NULL,
  suggest_duration INT           NOT NULL COMMENT '建议时长（分钟）',
  description      VARCHAR(255)  NULL,
  created_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_teacher (teacher_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='组卷规则';

-- ----------------------------------------------------------------------------
-- 9. paper_rule_item 组卷规则明细表
-- ----------------------------------------------------------------------------
CREATE TABLE paper_rule_item (
  id                  BIGINT       NOT NULL AUTO_INCREMENT,
  rule_id             BIGINT       NOT NULL,
  type_id             BIGINT       NOT NULL,
  question_count      INT          NOT NULL COMMENT '抽取数量 > 0',
  score_per_question  DECIMAL(5,1) NOT NULL COMMENT '每题分值 > 0',
  difficulty_min      TINYINT      NULL,
  difficulty_max      TINYINT      NULL,
  knowledge_filter    VARCHAR(255) NULL COMMENT '知识点过滤，逗号分隔',
  sort_order          INT          NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_rule (rule_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='组卷规则明细';

-- ----------------------------------------------------------------------------
-- 10. exam 考试表
-- ----------------------------------------------------------------------------
CREATE TABLE exam (
  id                  BIGINT         NOT NULL AUTO_INCREMENT,
  class_id            BIGINT         NOT NULL,
  teacher_id          BIGINT         NOT NULL,
  rule_id             BIGINT         NOT NULL,
  title               VARCHAR(150)   NOT NULL,
  description         VARCHAR(500)   NULL,
  start_time          DATETIME       NOT NULL,
  end_time            DATETIME       NOT NULL,
  duration_minutes    INT            NOT NULL,
  location_name       VARCHAR(150)   NULL,
  latitude            DECIMAL(10,7)  NULL COMMENT '组织教师定位纬度',
  longitude           DECIMAL(10,7)  NULL COMMENT '组织教师定位经度',
  radius_meters       INT            NOT NULL DEFAULT 30,
  max_switch_count    INT            NOT NULL DEFAULT 3,
  need_record         TINYINT(1)     NOT NULL DEFAULT 1,
  need_camera         TINYINT(1)     NOT NULL DEFAULT 1,
  status              VARCHAR(20)    NOT NULL DEFAULT 'DRAFT'
                      COMMENT 'DRAFT / PUBLISHED / ONGOING / ENDED / GRADING / GRADED',
  grade_published     TINYINT(1)     NOT NULL DEFAULT 0,
  grade_published_at  DATETIME       NULL,
  created_at          DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at          DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_class (class_id),
  KEY idx_teacher (teacher_id),
  KEY idx_status_time (status, start_time),
  KEY idx_time (start_time, end_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='考试';

-- ----------------------------------------------------------------------------
-- 11. exam_paper 学生试卷实例表（核心）
-- ----------------------------------------------------------------------------
CREATE TABLE exam_paper (
  id                    BIGINT        NOT NULL AUTO_INCREMENT,
  exam_id               BIGINT        NOT NULL,
  student_id            BIGINT        NOT NULL,
  paper_no              VARCHAR(30)   NOT NULL,
  status                VARCHAR(20)   NOT NULL DEFAULT 'IN_PROGRESS'
                        COMMENT 'NOT_STARTED / IN_PROGRESS / SUBMITTED / FORCE_SUBMITTED',
  started_at            DATETIME      NULL,
  deadline_at           DATETIME      NOT NULL COMMENT '个人截止时间（服务端计时依据）',
  submitted_at          DATETIME      NULL,
  submit_type           VARCHAR(20)   NULL COMMENT 'MANUAL / TIMEOUT / SWITCH_LIMIT / TEACHER_FORCE',
  switch_count          INT           NOT NULL DEFAULT 0,
  fullscreen_exit_count INT           NOT NULL DEFAULT 0,
  multi_tab_count       INT           NOT NULL DEFAULT 0,
  location_passed       TINYINT(1)    NULL,
  location_lat          DECIMAL(10,7) NULL,
  location_lng          DECIMAL(10,7) NULL,
  location_accuracy     DECIMAL(8,2)  NULL,
  location_distance     DECIMAL(8,2)  NULL,
  location_bypass       TINYINT(1)    NOT NULL DEFAULT 0,
  record_enabled        TINYINT(1)    NOT NULL DEFAULT 1,
  camera_enabled        TINYINT(1)    NOT NULL DEFAULT 1,
  last_active_at        DATETIME      NULL COMMENT '最近活跃时间',
  created_at            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_exam_student (exam_id, student_id),
  KEY idx_deadline (status, deadline_at),
  KEY idx_student (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学生试卷实例';

-- ----------------------------------------------------------------------------
-- 12. exam_paper_question 试卷题目快照表
-- ----------------------------------------------------------------------------
CREATE TABLE exam_paper_question (
  id               BIGINT        NOT NULL AUTO_INCREMENT,
  paper_id         BIGINT        NOT NULL,
  question_id      BIGINT        NOT NULL COMMENT '原题 ID，仅作追溯',
  sort_order       INT           NOT NULL,
  type_name        VARCHAR(50)   NOT NULL,
  answer_form      VARCHAR(20)   NOT NULL,
  stem_snapshot    TEXT          NOT NULL,
  options_snapshot JSON          NULL COMMENT '[{"label":"A","content":"..."}]',
  answer_snapshot  VARCHAR(500)  NULL,
  reference_snapshot TEXT        NULL,
  rubric_snapshot  TEXT          NULL,
  analysis_snapshot TEXT         NULL,
  score            DECIMAL(5,1)  NOT NULL,
  is_correct       TINYINT(1)    NULL,
  got_score        DECIMAL(5,1)  NULL COMMENT '最终得分，主观题未批改时为 NULL',
  ai_score         DECIMAL(5,1)  NULL COMMENT '大模型建议分，永不覆盖',
  ai_comment       VARCHAR(500)  NULL COMMENT '大模型评语，永不覆盖',
  teacher_comment  VARCHAR(500)  NULL,
  teacher_reviewed TINYINT(1)    NOT NULL DEFAULT 0,
  graded_at        DATETIME      NULL,
  PRIMARY KEY (id),
  KEY idx_paper (paper_id, sort_order),
  KEY idx_question (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='试卷题目快照';

-- ----------------------------------------------------------------------------
-- 13. exam_answer 作答记录表
-- ----------------------------------------------------------------------------
CREATE TABLE exam_answer (
  id                BIGINT      NOT NULL AUTO_INCREMENT,
  paper_id          BIGINT      NOT NULL,
  paper_question_id BIGINT      NOT NULL,
  answer_text       TEXT        NULL,
  answer_choice     VARCHAR(50) NULL,
  saved_at          DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_count     INT         NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_paper_question (paper_id, paper_question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='作答记录';

-- ----------------------------------------------------------------------------
-- 14. exam_grade 成绩表
-- ----------------------------------------------------------------------------
CREATE TABLE exam_grade (
  id               BIGINT       NOT NULL AUTO_INCREMENT,
  paper_id         BIGINT       NOT NULL,
  exam_id          BIGINT       NOT NULL,
  student_id       BIGINT       NOT NULL,
  objective_score  DECIMAL(6,1) NOT NULL DEFAULT 0,
  subjective_score DECIMAL(6,1) NOT NULL DEFAULT 0,
  total_score      DECIMAL(6,1) NOT NULL DEFAULT 0,
  full_score       DECIMAL(6,1) NOT NULL DEFAULT 0,
  llm_status       VARCHAR(20)  NOT NULL DEFAULT 'NONE'
                   COMMENT 'NONE / PENDING / DONE / PARTIAL_FAILED',
  teacher_reviewed TINYINT(1)   NOT NULL DEFAULT 0,
  reviewed_at      DATETIME     NULL,
  created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_paper (paper_id),
  KEY idx_exam (exam_id),
  KEY idx_student (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='成绩';

-- ----------------------------------------------------------------------------
-- 15. proctor_log 监考异常日志表
-- ----------------------------------------------------------------------------
CREATE TABLE proctor_log (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  exam_id     BIGINT       NOT NULL,
  paper_id    BIGINT       NOT NULL,
  student_id  BIGINT       NOT NULL,
  event_type  VARCHAR(30)  NOT NULL,
  detail      VARCHAR(500) NULL COMMENT '附加信息（JSON 字符串）',
  client_time DATETIME     NULL COMMENT '前端上报时间',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '服务端接收时间',
  PRIMARY KEY (id),
  KEY idx_paper (paper_id, created_at),
  KEY idx_exam_type (exam_id, event_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='监考日志';

-- ----------------------------------------------------------------------------
-- 16. screen_record 录屏分片表
-- ----------------------------------------------------------------------------
CREATE TABLE screen_record (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  exam_id     BIGINT       NOT NULL,
  paper_id    BIGINT       NOT NULL,
  student_id  BIGINT       NOT NULL,
  chunk_index INT          NOT NULL,
  file_path   VARCHAR(255) NOT NULL COMMENT '相对存储根目录的路径',
  file_size   BIGINT       NOT NULL DEFAULT 0,
  mime_type   VARCHAR(50)  NOT NULL DEFAULT 'video/webm',
  duration_ms INT          NULL,
  uploaded_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  expire_at   DATETIME     NOT NULL COMMENT '上传时间 + 3 天',
  deleted     TINYINT(1)   NOT NULL DEFAULT 0,
  deleted_at  DATETIME     NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_paper_chunk (paper_id, chunk_index),
  KEY idx_expire (deleted, expire_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='录屏分片';

-- ----------------------------------------------------------------------------
-- 17. camera_snapshot 摄像头抓拍表
-- ----------------------------------------------------------------------------
CREATE TABLE camera_snapshot (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  exam_id     BIGINT       NOT NULL,
  paper_id    BIGINT       NOT NULL,
  student_id  BIGINT       NOT NULL,
  file_path   VARCHAR(255) NOT NULL,
  file_size   BIGINT       NOT NULL DEFAULT 0,
  captured_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  expire_at   DATETIME     NOT NULL COMMENT '抓拍时间 + 3 天',
  deleted     TINYINT(1)   NOT NULL DEFAULT 0,
  deleted_at  DATETIME     NULL,
  PRIMARY KEY (id),
  KEY idx_paper (paper_id, captured_at),
  KEY idx_expire (deleted, expire_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='摄像头抓拍';

-- ----------------------------------------------------------------------------
-- 18. message 消息表
-- ----------------------------------------------------------------------------
CREATE TABLE message (
  id          BIGINT        NOT NULL AUTO_INCREMENT,
  sender_id   BIGINT        NOT NULL,
  msg_type    VARCHAR(20)   NOT NULL COMMENT 'EXAM / GRADE / CLASS / SYSTEM',
  title       VARCHAR(150)  NOT NULL,
  content     VARCHAR(1000) NOT NULL,
  ref_id      BIGINT        NULL COMMENT '关联对象 ID',
  target_type VARCHAR(20)   NOT NULL COMMENT 'CLASS / USER',
  target_id   BIGINT        NOT NULL,
  created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_target (target_type, target_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='消息';

-- ----------------------------------------------------------------------------
-- 19. message_read 消息已读表
-- ----------------------------------------------------------------------------
CREATE TABLE message_read (
  id         BIGINT     NOT NULL AUTO_INCREMENT,
  message_id BIGINT     NOT NULL,
  user_id    BIGINT     NOT NULL,
  is_read    TINYINT(1) NOT NULL DEFAULT 0,
  read_at    DATETIME   NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_msg_user (message_id, user_id),
  KEY idx_user_unread (user_id, is_read)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='消息已读状态';

-- ----------------------------------------------------------------------------
-- 20. llm_config 大模型配置表
-- ----------------------------------------------------------------------------
CREATE TABLE llm_config (
  id              BIGINT        NOT NULL AUTO_INCREMENT,
  provider        VARCHAR(30)   NOT NULL DEFAULT 'dmxapi',
  base_url        VARCHAR(255)  NOT NULL,
  api_key_cipher  VARCHAR(500)  NOT NULL DEFAULT '' COMMENT 'AES 加密后的 Key',
  model           VARCHAR(80)   NOT NULL,
  temperature     DECIMAL(3,2)  NOT NULL DEFAULT 0.20,
  max_tokens      INT           NOT NULL DEFAULT 800,
  timeout_seconds INT           NOT NULL DEFAULT 30,
  max_concurrency INT           NOT NULL DEFAULT 3,
  enabled         TINYINT(1)    NOT NULL DEFAULT 0,
  updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='大模型配置';

-- ----------------------------------------------------------------------------
-- 21. sys_config 系统参数表
-- ----------------------------------------------------------------------------
CREATE TABLE sys_config (
  id        BIGINT       NOT NULL AUTO_INCREMENT,
  cfg_key   VARCHAR(60)  NOT NULL,
  cfg_value VARCHAR(500) NOT NULL,
  remark    VARCHAR(255) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_cfg_key (cfg_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='系统参数';

SET FOREIGN_KEY_CHECKS = 1;
