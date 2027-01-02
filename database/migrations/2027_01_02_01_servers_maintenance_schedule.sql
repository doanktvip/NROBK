-- Migration: 2027_01_02_01_servers_maintenance_schedule.sql
-- Lưu cấu hình thời gian bảo trì mặc định và lịch bảo trì tự động hằng ngày trong bảng nrobakhi_common.servers
-- An toàn chạy lại nhiều lần (idempotent) trên MySQL 8 / MariaDB 10.4+

SET @db := DATABASE();

SET @sql := (
    SELECT IF(
        EXISTS(
            SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'servers' AND COLUMN_NAME = 'maintenance_seconds'
        ),
        'SELECT 1',
        'ALTER TABLE servers ADD COLUMN maintenance_seconds INT(11) UNSIGNED NOT NULL DEFAULT 60 AFTER is_maintenance'
    )
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (
    SELECT IF(
        EXISTS(
            SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'servers' AND COLUMN_NAME = 'auto_maintenance_enabled'
        ),
        'SELECT 1',
        'ALTER TABLE servers ADD COLUMN auto_maintenance_enabled TINYINT(1) NOT NULL DEFAULT 0 AFTER maintenance_seconds'
    )
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (
    SELECT IF(
        EXISTS(
            SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'servers' AND COLUMN_NAME = 'auto_maintenance_time'
        ),
        'SELECT 1',
        'ALTER TABLE servers ADD COLUMN auto_maintenance_time CHAR(5) DEFAULT NULL AFTER auto_maintenance_enabled'
    )
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
