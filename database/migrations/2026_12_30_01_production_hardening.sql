-- Migration: 2026_12_30_01_production_hardening.sql
-- Target DB: nrobakhi_common
-- Purpose:
--   1. Protect financial audit history in `bank_transfers` by switching
--      `fk_bank_transfers_account` from ON DELETE CASCADE to ON DELETE RESTRICT.
--   2. Prevent duplicate giftcode codes by deduplicating any legacy duplicates
--      and adding UNIQUE KEY `uk_giftcode_code` (`code`) on `giftcode`.

-- 1) Update FK `fk_bank_transfers_account` to ON DELETE RESTRICT (idempotent)
SET @fk_exists := (
    SELECT COUNT(*)
    FROM information_schema.TABLE_CONSTRAINTS
    WHERE CONSTRAINT_SCHEMA = DATABASE()
      AND TABLE_NAME = 'bank_transfers'
      AND CONSTRAINT_NAME = 'fk_bank_transfers_account'
      AND CONSTRAINT_TYPE = 'FOREIGN KEY'
);

SET @sql_drop_fk := IF(
    @fk_exists > 0,
    'ALTER TABLE `bank_transfers` DROP FOREIGN KEY `fk_bank_transfers_account`',
    'SELECT 1'
);
PREPARE stmt_drop_fk FROM @sql_drop_fk;
EXECUTE stmt_drop_fk;
DEALLOCATE PREPARE stmt_drop_fk;

ALTER TABLE `bank_transfers`
    ADD CONSTRAINT `fk_bank_transfers_account`
    FOREIGN KEY (`account_id`) REFERENCES `account` (`id`)
    ON DELETE RESTRICT;

-- 2) Deduplicate any duplicate `giftcode.code` rows (preserving the lowest `id`)
UPDATE `giftcode` g
INNER JOIN (
    SELECT `code`, MIN(`id`) AS keep_id
    FROM `giftcode`
    GROUP BY `code`
    HAVING COUNT(*) > 1
) dup ON g.`code` = dup.`code` AND g.`id` > dup.keep_id
SET g.`code` = CONCAT(LEFT(g.`code`, 230), '_dup_', g.`id`);

-- 3) Add UNIQUE KEY `uk_giftcode_code` on `giftcode`(`code`) (idempotent)
SET @uk_exists := (
    SELECT COUNT(*)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'giftcode'
      AND INDEX_NAME = 'uk_giftcode_code'
);

SET @sql_add_uk := IF(
    @uk_exists = 0,
    'ALTER TABLE `giftcode` ADD UNIQUE KEY `uk_giftcode_code` (`code`)',
    'SELECT 1'
);
PREPARE stmt_add_uk FROM @sql_add_uk;
EXECUTE stmt_add_uk;
DEALLOCATE PREPARE stmt_add_uk;
