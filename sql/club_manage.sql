CREATE DATABASE IF NOT EXISTS club_manage DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE club_manage;

-- 用户
CREATE TABLE `user` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT,
  `username`        VARCHAR(32)  NOT NULL COMMENT '登录账号',
  `password`        VARCHAR(100) NOT NULL COMMENT 'BCrypt 密文',
  `real_name`       VARCHAR(32)  NOT NULL COMMENT '真实姓名',
  `student_no`      VARCHAR(32)  DEFAULT NULL COMMENT '学号',
  `gender`          TINYINT      NOT NULL DEFAULT 0,
  `avatar`          VARCHAR(255) DEFAULT NULL,
  `phone`           VARCHAR(20)  DEFAULT NULL,
  `email`           VARCHAR(64)  DEFAULT NULL,
  `college`         VARCHAR(64)  DEFAULT NULL COMMENT '学院',
  `major`           VARCHAR(64)  DEFAULT NULL COMMENT '专业',
  `bio`             VARCHAR(255) DEFAULT NULL COMMENT '个人简介',
  `role`            VARCHAR(16)  NOT NULL DEFAULT 'STUDENT',
  `status`          TINYINT      NOT NULL DEFAULT 1,
  `last_login_time` DATETIME     DEFAULT NULL,
  `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`         TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  UNIQUE KEY `uk_student_no` (`student_no`)
) COMMENT='用户';

-- 社团分类
CREATE TABLE `club_category` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT,
  `name`        VARCHAR(32) NOT NULL,
  `icon`        VARCHAR(64) DEFAULT NULL COMMENT '前端图标名',
  `sort`        INT         NOT NULL DEFAULT 0,
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`)
) COMMENT='社团分类';

-- 社团
CREATE TABLE `club` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `name`         VARCHAR(64)  NOT NULL,
  `category_id`  BIGINT       NOT NULL,
  `logo`         VARCHAR(255) DEFAULT NULL,
  `cover`        VARCHAR(255) DEFAULT NULL COMMENT '详情页横幅',
  `intro`        VARCHAR(200) DEFAULT NULL COMMENT '一句话简介',
  `description`  TEXT         COMMENT '详细介绍(富文本)',
  `leader_id`    BIGINT       NOT NULL COMMENT '负责人/申请人',
  `apply_reason` VARCHAR(500) DEFAULT NULL,
  `status`       TINYINT      NOT NULL DEFAULT 0,
  `audit_reason` VARCHAR(255) DEFAULT NULL,
  `audit_time`   DATETIME     DEFAULT NULL,
  `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`      TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`),
  KEY `idx_leader` (`leader_id`),
  KEY `idx_category` (`category_id`)
) COMMENT='社团';

-- 社团成员
CREATE TABLE `club_member` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `club_id`      BIGINT       NOT NULL,
  `user_id`      BIGINT       NOT NULL,
  `position`     VARCHAR(16)  NOT NULL DEFAULT '成员',
  `apply_reason` VARCHAR(500) DEFAULT NULL,
  `status`       TINYINT      NOT NULL DEFAULT 0,
  `join_time`    DATETIME     DEFAULT NULL COMMENT '审批通过时间',
  `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_club_user` (`club_id`, `user_id`),
  KEY `idx_user` (`user_id`)
) COMMENT='社团成员（退出/移除时物理删除，驳回后再申请则更新原记录）';

-- 活动
CREATE TABLE `activity` (
  `id`               BIGINT       NOT NULL AUTO_INCREMENT,
  `club_id`          BIGINT       NOT NULL,
  `title`            VARCHAR(100) NOT NULL,
  `cover`            VARCHAR(255) DEFAULT NULL,
  `summary`          VARCHAR(200) DEFAULT NULL,
  `content`          TEXT         COMMENT '详情(富文本 HTML)',
  `location`         VARCHAR(100) NOT NULL,
  `start_time`       DATETIME     NOT NULL,
  `end_time`         DATETIME     NOT NULL,
  `signup_start`     DATETIME     NOT NULL,
  `signup_end`       DATETIME     NOT NULL,
  `max_participants` INT          NOT NULL DEFAULT 0 COMMENT '0 表示不限',
  `plan_file_url`    VARCHAR(255) DEFAULT NULL COMMENT '活动方案附件',
  `plan_file_name`   VARCHAR(255) DEFAULT NULL,
  `status`           TINYINT      NOT NULL DEFAULT 0,
  `audit_reason`     VARCHAR(255) DEFAULT NULL,
  `audit_time`       DATETIME     DEFAULT NULL,
  `publisher_id`     BIGINT       NOT NULL,
  `view_count`       INT          NOT NULL DEFAULT 0,
  `create_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`          TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_club` (`club_id`),
  KEY `idx_status_start` (`status`, `start_time`)
) COMMENT='活动';

-- 活动报名
CREATE TABLE `activity_signup` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `activity_id`  BIGINT       NOT NULL,
  `user_id`      BIGINT       NOT NULL,
  `remark`       VARCHAR(255) DEFAULT NULL COMMENT '报名备注',
  `checked_in`   TINYINT      NOT NULL DEFAULT 0,
  `checkin_time` DATETIME     DEFAULT NULL,
  `checkin_type` TINYINT      DEFAULT NULL,
  `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_activity_user` (`activity_id`, `user_id`),
  KEY `idx_user` (`user_id`)
) COMMENT='活动报名（取消报名物理删除）';

-- 签到场次
CREATE TABLE `checkin_session` (
  `id`          BIGINT   NOT NULL AUTO_INCREMENT,
  `activity_id` BIGINT   NOT NULL,
  `code`        CHAR(6)  NOT NULL,
  `start_time`  DATETIME NOT NULL,
  `expire_time` DATETIME NOT NULL,
  `status`      TINYINT  NOT NULL DEFAULT 1,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_activity` (`activity_id`)
) COMMENT='签到场次';

-- 活动照片
CREATE TABLE `activity_photo` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `activity_id` BIGINT       NOT NULL,
  `url`         VARCHAR(255) NOT NULL,
  `uploader_id` BIGINT       NOT NULL,
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_activity` (`activity_id`)
) COMMENT='活动照片';

-- 活动评价
CREATE TABLE `activity_comment` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `activity_id` BIGINT       NOT NULL,
  `user_id`     BIGINT       NOT NULL,
  `rating`      TINYINT      NOT NULL COMMENT '1-5',
  `content`     VARCHAR(500) DEFAULT NULL,
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_activity_user` (`activity_id`, `user_id`)
) COMMENT='活动评价';

-- 公告
CREATE TABLE `notice` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `title`        VARCHAR(100) NOT NULL,
  `content`      TEXT         NOT NULL COMMENT '富文本 HTML',
  `scope`        TINYINT      NOT NULL DEFAULT 0,
  `club_id`      BIGINT       DEFAULT NULL,
  `publisher_id` BIGINT       NOT NULL,
  `is_top`       TINYINT      NOT NULL DEFAULT 0,
  `view_count`   INT          NOT NULL DEFAULT 0,
  `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`      TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_scope_club` (`scope`, `club_id`)
) COMMENT='公告';

-- 站内消息
CREATE TABLE `message` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT       NOT NULL COMMENT '接收人',
  `type`        VARCHAR(32)  NOT NULL,
  `title`       VARCHAR(100) NOT NULL,
  `content`     VARCHAR(500) DEFAULT NULL,
  `related_id`  BIGINT       DEFAULT NULL COMMENT '关联的社团/活动 id',
  `is_read`     TINYINT      NOT NULL DEFAULT 0,
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_read` (`user_id`, `is_read`)
) COMMENT='站内消息';

-- 文件记录
CREATE TABLE `file_record` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `original_name` VARCHAR(255) NOT NULL,
  `url`           VARCHAR(255) NOT NULL,
  `size`          BIGINT       NOT NULL,
  `content_type`  VARCHAR(100) DEFAULT NULL,
  `biz_type`      VARCHAR(16)  NOT NULL DEFAULT 'other',
  `uploader_id`   BIGINT       NOT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) COMMENT='上传文件记录';
