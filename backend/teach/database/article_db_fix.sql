-- =============================================
-- 文章中心数据库表结构修复脚本
-- 修复时间: 2026-02-05
-- 问题描述: Article实体类包含coverUrl字段，但数据库表中缺失该字段
-- =============================================

-- 1. 为article表添加cover_url字段
ALTER TABLE `article` 
ADD COLUMN `cover_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '文章封面图地址' AFTER `summary`;

-- 2. 验证字段添加成功
DESCRIBE `article`;

-- 3. 更新现有数据的cover_url字段（如果需要的话）
-- UPDATE `article` SET `cover_url` = '' WHERE `cover_url` IS NULL;

-- 4. 验证数据完整性
SELECT COUNT(*) as total_articles FROM `article`;
SELECT COUNT(*) as articles_with_cover FROM `article` WHERE `cover_url` IS NOT NULL;

-- =============================================
-- 其他可能需要检查的表结构差异
-- =============================================

-- 检查user_video_interaction表是否存在（如果不存在则创建）
CREATE TABLE IF NOT EXISTS `user_video_interaction` (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint UNSIGNED NOT NULL COMMENT '用户ID',
  `video_id` bigint UNSIGNED NOT NULL COMMENT '视频ID',
  `interaction_type` enum('LIKE','COLLECT','SHARE','UNLIKE','CANCEL_COLLECT') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '交互类型：LIKE(点赞)、COLLECT(收藏)、SHARE(分享)、UNLIKE(取消点赞)、CANCEL_COLLECT(取消收藏)',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted_at` datetime NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_video_type`(`user_id`, `video_id`, `interaction_type`, `deleted_at`) USING BTREE,
  INDEX `idx_user_id`(`user_id`) USING BTREE,
  INDEX `idx_video_id`(`video_id`) USING BTREE,
  INDEX `idx_interaction_type`(`interaction_type`) USING BTREE,
  INDEX `idx_created_at`(`created_at`) USING BTREE,
  CONSTRAINT `fk_interaction_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_interaction_video` FOREIGN KEY (`video_id`) REFERENCES `video` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户视频交互记录表' ROW_FORMAT = DYNAMIC;

-- 检查所有相关表的完整性
SHOW TABLES LIKE '%article%';
SHOW TABLES LIKE '%video%';
SHOW TABLES LIKE '%user%';

-- =============================================
-- 索引优化建议
-- =============================================

-- 为文章表添加复合索引以提高查询性能
ALTER TABLE `article` 
ADD INDEX `idx_status_subject` (`status`, `subject_id`) USING BTREE,
ADD INDEX `idx_author_status` (`author_id`, `status`) USING BTREE;

-- 为用户表添加常用查询索引
ALTER TABLE `user` 
ADD INDEX `idx_email_status` (`email`, `status`) USING BTREE;

-- 为视频表添加状态和学科索引
ALTER TABLE `video` 
ADD INDEX `idx_status_subject` (`status`, `subject_id`) USING BTREE;

-- =============================================
-- 数据验证查询
-- =============================================

-- 验证所有外键关系
SELECT 
    TABLE_NAME,
    COLUMN_NAME,
    CONSTRAINT_NAME,
    REFERENCED_TABLE_NAME,
    REFERENCED_COLUMN_NAME
FROM INFORMATION_SCHEMA.KEY_COLUMN_USAGE 
WHERE TABLE_SCHEMA = 'ai_teach_platform' 
AND REFERENCED_TABLE_NAME IS NOT NULL
ORDER BY TABLE_NAME;

-- 检查表行数统计
SELECT 
    table_name,
    table_rows,
    ROUND(((data_length + index_length) / 1024 / 1024), 2) AS 'Size(MB)'
FROM information_schema.tables 
WHERE table_schema = 'ai_teach_platform'
ORDER BY (data_length + index_length) DESC;

-- =============================================
-- 修复完成确认
-- =============================================
SELECT '数据库表结构修复完成' AS status_message;
SELECT NOW() AS completion_time;