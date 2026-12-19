
DROP TABLE IF EXISTS `audit_outbox`;
DROP TABLE IF EXISTS `asset_duty`;
DROP TABLE IF EXISTS `asset_device_site`;
DROP TABLE IF EXISTS `asset_device`;
DROP TABLE IF EXISTS `asset_model`;
DROP TABLE IF EXISTS `asset_station`;
DROP TABLE IF EXISTS `asset_region`;
DROP TABLE IF EXISTS `asset_company`;


-- 1. 公司
CREATE TABLE `asset_company` (
                                 `company_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '公司编号',
                                 `company_code` VARCHAR(40) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '公司业务编码',
                                 `name` VARCHAR(128) NOT NULL COMMENT '企业名称',
                                 `status` VARCHAR(16) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'ACTIVE/DISABLED',
                                 PRIMARY KEY (`company_id`),
                                 UNIQUE KEY `uk_asset_company_code` (`company_code`),
                                 CONSTRAINT `ck_asset_company_status` CHECK (`status` IN ('ACTIVE', 'DISABLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='公司档案';

-- 2. 地区
CREATE TABLE `asset_region` (
                                `region_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '地区编号',
                                `company_id` BIGINT UNSIGNED NOT NULL COMMENT '所属公司编号',
                                `region_code` VARCHAR(40) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '公司内地区编码',
                                `name` VARCHAR(128) NOT NULL COMMENT '地区名称',
                                `status` VARCHAR(16) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'ACTIVE/DISABLED',
                                PRIMARY KEY (`region_id`),
                                UNIQUE KEY `uk_asset_region_company_code` (`company_id`, `region_code`),
                                CONSTRAINT `fk_asset_region_company` FOREIGN KEY (`company_id`) REFERENCES `asset_company` (`company_id`),
                                CONSTRAINT `ck_asset_region_status` CHECK (`status` IN ('ACTIVE', 'DISABLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='地区档案';

-- 3. 电站
CREATE TABLE `asset_station` (
                                 `station_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '电站编号',
                                 `region_id` BIGINT UNSIGNED NOT NULL COMMENT '所属地区编号',
                                 `station_code` VARCHAR(40) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '全平台电站编码',
                                 `name` VARCHAR(128) NOT NULL COMMENT '电站名称',
                                 `location` VARCHAR(255) NOT NULL COMMENT '位置或详细地址',
                                 `latitude` DECIMAL(10,7) NULL COMMENT '纬度(WGS84)',
                                 `longitude` DECIMAL(10,7) NULL COMMENT '经度(WGS84)',
                                 `installed_capacity_kw` DECIMAL(16,6) NOT NULL COMMENT '装机容量(kW)',
                                 `commissioned_at` DATETIME(6) NULL COMMENT '投运时刻',
                                 `status` VARCHAR(16) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'ACTIVE/DISABLED',
                                 PRIMARY KEY (`station_id`),
                                 UNIQUE KEY `uk_asset_station_code` (`station_code`),
                                 KEY `ix_asset_station_region_status` (`region_id`, `status`),
                                 CONSTRAINT `fk_asset_station_region`
                                     FOREIGN KEY (`region_id`)
                                         REFERENCES `asset_region` (`region_id`),
                                 CONSTRAINT `ck_asset_station_capacity`
                                     CHECK (`installed_capacity_kw` >= 0),
                                 CONSTRAINT `ck_asset_station_latitude`
                                     CHECK (`latitude` IS NULL OR `latitude` BETWEEN -90 AND 90),
                                 CONSTRAINT `ck_asset_station_longitude`
                                     CHECK (`longitude` IS NULL OR `longitude` BETWEEN -180 AND 180),
                                 CONSTRAINT `ck_asset_station_status`
                                     CHECK (`status` IN ('ACTIVE', 'DISABLED'))
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci
    COMMENT='电站档案';

-- 4. 设备型号
CREATE TABLE `asset_model` (
                               `device_model_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '设备型号编号',
                               `device_type` VARCHAR(24) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'PANEL/CONTROLLER/INVERTER',
                               `manufacturer` VARCHAR(120) NULL COMMENT '制造商，NULL表示未知',
                               `model_code` VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '厂商型号编码',
                               `specification` JSON NOT NULL COMMENT '型号级规格参数',
                               `status` VARCHAR(16) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'ACTIVE/DISABLED',
                               PRIMARY KEY (`device_model_id`),
                               UNIQUE KEY `uk_asset_model_type_mfr_code` (`device_type`, (COALESCE(`manufacturer`, _utf8mb4'')), `model_code`),
                               CONSTRAINT `ck_asset_model_status` CHECK (`status` IN ('ACTIVE', 'DISABLED')),
                               CONSTRAINT `ck_asset_model_manufacturer` CHECK (`manufacturer` IS NULL OR CHAR_LENGTH(TRIM(`manufacturer`)) > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='设备型号';

-- 5. 设备
CREATE TABLE `asset_device` (
                                `device_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '设备编号',
                                `device_code` VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '全平台设备资产编码',
                                `device_model_id` BIGINT UNSIGNED NOT NULL COMMENT '设备型号编号',
                                `name` VARCHAR(128) NOT NULL COMMENT '设备名称',
                                `parameters` JSON NOT NULL COMMENT '设备个体参数',
                                `status` VARCHAR(24) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'PENDING/ACTIVE/DISABLED/RETIRED',
                                `commissioned_at` DATETIME(6) NULL COMMENT '设备投运时刻(UTC)',
                                `retired_at` DATETIME(6) NULL COMMENT '设备退役时刻(UTC)',
                                PRIMARY KEY (`device_id`),
                                UNIQUE KEY `uk_asset_device_code` (`device_code`),
                                KEY `ix_asset_device_model` (`device_model_id`),
                                CONSTRAINT `fk_asset_device_model` FOREIGN KEY (`device_model_id`) REFERENCES `asset_model` (`device_model_id`),
                                CONSTRAINT `ck_asset_device_status` CHECK (`status` IN ('PENDING', 'ACTIVE', 'DISABLED', 'RETIRED')),
                                CONSTRAINT `ck_asset_device_retired` CHECK (`status` <> 'RETIRED' OR `retired_at` IS NOT NULL),
                                CONSTRAINT `ck_asset_device_time` CHECK (`commissioned_at` IS NULL OR `retired_at` IS NULL OR `retired_at` >= `commissioned_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='设备档案';

-- 6. 设备归属期：每次转站新增一条记录，不覆盖旧记录
CREATE TABLE `asset_device_site` (
                                     `placement_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '设备归属期编号',
                                     `device_id` BIGINT UNSIGNED NOT NULL COMMENT '设备编号',
                                     `station_id` BIGINT UNSIGNED NOT NULL COMMENT '所属电站编号',
                                     `valid_from` DATETIME(6) NOT NULL COMMENT '归属开始时刻(UTC)',
                                     `valid_to` DATETIME(6) NULL COMMENT '归属结束时刻(UTC)，NULL表示当前归属',
                                     PRIMARY KEY (`placement_id`),
                                     UNIQUE KEY `uk_asset_device_site_start` (`device_id`, `valid_from`),
                                     KEY `ix_asset_device_site_station_period` (`station_id`, `valid_from`, `valid_to`),
                                     CONSTRAINT `fk_asset_device_site_device` FOREIGN KEY (`device_id`) REFERENCES `asset_device` (`device_id`),
                                     CONSTRAINT `fk_asset_device_site_station` FOREIGN KEY (`station_id`) REFERENCES `asset_station` (`station_id`),
                                     CONSTRAINT `ck_asset_device_site_period` CHECK (`valid_to` IS NULL OR `valid_to` > `valid_from`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='设备电站归属历史';

-- 7. 负责人指派：account_id为跨服务逻辑引用，不建立iam_account外键
CREATE TABLE `asset_duty` (
                              `assignment_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '负责人指派编号',
                              `account_id` BIGINT UNSIGNED NOT NULL COMMENT '负责人账号编号',
                              `region_id` BIGINT UNSIGNED NULL COMMENT '地区编号',
                              `station_id` BIGINT UNSIGNED NULL COMMENT '电站编号',
                              `device_id` BIGINT UNSIGNED NULL COMMENT '设备编号',
                              `duty` VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '职责代码',
                              `valid_from` DATETIME(6) NOT NULL COMMENT '任期开始时刻(UTC)',
                              `valid_to` DATETIME(6) NULL COMMENT '任期结束时刻(UTC)',
                              PRIMARY KEY (`assignment_id`),
                              KEY `ix_asset_duty_region` (`region_id`, `duty`, `valid_from`),
                              KEY `ix_asset_duty_station` (`station_id`, `duty`, `valid_from`),
                              KEY `ix_asset_duty_device` (`device_id`, `duty`, `valid_from`),
                              KEY `ix_asset_duty_account` (`account_id`, `valid_from`),
                              CONSTRAINT `fk_asset_duty_region` FOREIGN KEY (`region_id`) REFERENCES `asset_region` (`region_id`),
                              CONSTRAINT `fk_asset_duty_station` FOREIGN KEY (`station_id`) REFERENCES `asset_station` (`station_id`),
                              CONSTRAINT `fk_asset_duty_device` FOREIGN KEY (`device_id`) REFERENCES `asset_device` (`device_id`),
                              CONSTRAINT `ck_asset_duty_one_target` CHECK (
                                  (CASE WHEN `region_id` IS NOT NULL THEN 1 ELSE 0 END) +
                                  (CASE WHEN `station_id` IS NOT NULL THEN 1 ELSE 0 END) +
                                  (CASE WHEN `device_id` IS NOT NULL THEN 1 ELSE 0 END) = 1
                                  ),
                              CONSTRAINT `ck_asset_duty_period` CHECK (`valid_to` IS NULL OR `valid_to` > `valid_from`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='地区、电站、设备负责人指派';



CREATE TABLE `audit_outbox` (
                                `outbox_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '待投递记录编号',
                                `source_event_key` BINARY(32) NOT NULL COMMENT '幂等事件键',
                                `payload` JSON NOT NULL COMMENT '待投递事件及对象引用的版本化数据',
                                `created_at` DATETIME(6) NOT NULL COMMENT '进入待投递队列的时间',
                                `next_attempt_at` DATETIME(6) NOT NULL COMMENT '下次允许发送的时间',
                                `attempt_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '任务已被领取次数',
                                `lease_token` BINARY(16) DEFAULT NULL COMMENT '当前投递任务持有令牌',
                                `lease_until` DATETIME(6) DEFAULT NULL COMMENT '当前投递租约过期时间',
                                `sent_at` DATETIME(6) DEFAULT NULL COMMENT '审计数据确认入库的时间',
                                PRIMARY KEY (`outbox_id`),
                                UNIQUE KEY `uk_source_event_key` (`source_event_key`),
                                KEY `idx_outbox_dispatch` (`sent_at`, `next_attempt_at`, `outbox_id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci
    COMMENT='待投递审计事件表';