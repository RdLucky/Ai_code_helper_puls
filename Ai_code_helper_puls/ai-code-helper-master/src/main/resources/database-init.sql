-- AI Code Helper 数据库初始化脚本
-- 在启动应用之前，请确保已创建数据库

-- 创建数据库（如果不存在）
CREATE DATABASE IF NOT EXISTS ai_code_helper 
CHARACTER SET utf8mb4 
COLLATE utf8mb4_unicode_ci;

-- 使用数据库
USE ai_code_helper;

-- 用户表（由JPA自动创建，此处仅作参考）
-- CREATE TABLE IF NOT EXISTS users (
--     id BIGINT AUTO_INCREMENT PRIMARY KEY,
--     username VARCHAR(50) NOT NULL UNIQUE,
--     password VARCHAR(255) NOT NULL,
--     created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
--     INDEX idx_username (username)
-- ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 注意：
-- 1. 请确保MySQL服务已启动
-- 2. 请根据实际情况修改 application.yml 中的数据库连接信息
-- 3. 默认用户名: root, 密码: 123456, 端口: 3306
-- 4. JPA 会自动创建表结构，无需手动执行 CREATE TABLE 语句

