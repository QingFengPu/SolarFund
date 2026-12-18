
DROP TABLE IF EXISTS `audit_object`;
DROP TABLE IF EXISTS `audit_event`;

CREATE TABLE `audit_event` (
                               `event_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '审计事件编号',
                               `source_event_key` BINARY(32) NOT NULL COMMENT '源服务重试时沿用的幂等事件键',
                               `trace_id` VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '调用链追踪标识',
                               `actor_kind` VARCHAR(16) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '行为主体种类：ACCOUNT/SYSTEM/UNKNOWN',
                               `account_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '账号编号，逻辑引用iam_account.account_id',
                               `display_name` VARCHAR(16) DEFAULT NULL COMMENT '账号显示名称',
                               `source_domain` VARCHAR(16) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '事件来源服务',
                               `module_code` CHAR(3) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT '所属业务模块',
                               `action` VARCHAR(48) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '操作编码',
                               `occurred_at` DATETIME(6) NOT NULL COMMENT '操作发生时间',
                               `result` VARCHAR(16) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '操作结果：SUCCESS/FAILED/DENIED',
                               `reason` VARCHAR(48) DEFAULT NULL COMMENT '失败或拒绝原因码',
                               `before_summary` JSON DEFAULT NULL COMMENT '变更前脱敏摘要',
                               `after_summary` JSON DEFAULT NULL COMMENT '变更后脱敏摘要',
                               PRIMARY KEY (`event_id`),
                               UNIQUE KEY `uk_source_event` (`source_domain`, `source_event_key`),
                               KEY `idx_account_time` (`account_id`, `occurred_at`),
                               KEY `idx_module_time` (`module_code`, `occurred_at`),
                               KEY `idx_result_time` (`result`, `occurred_at`),
                               KEY `idx_trace_id` (`trace_id`),
                               KEY `idx_occurred_at` (`occurred_at`),
                               CONSTRAINT `chk_audit_actor_kind`
                                   CHECK (`actor_kind` IN ('ACCOUNT', 'SYSTEM', 'UNKNOWN')),
                               CONSTRAINT `chk_audit_actor_account`
                                   CHECK (`actor_kind` <> 'ACCOUNT' OR `account_id` IS NOT NULL),
                               CONSTRAINT `chk_audit_result`
                                   CHECK (`result` IN ('SUCCESS', 'FAILED', 'DENIED'))

) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci
    COMMENT='操作审计事件表';
CREATE TABLE `audit_object` (
                                `object_ref_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '审计对象引用编号',
                                `event_id` BIGINT UNSIGNED NOT NULL COMMENT '关联的审计事件编号',
                                `object_domain` VARCHAR(16) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '对象归属域',
                                `object_type` VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '对象类型编码',
                                `object_id` VARCHAR(80) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '对象稳定键',
                                `version_ref` VARCHAR(80) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT '相关版本标识',
                                `action_ref` VARCHAR(80) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT '相关处置或操作记录标识',
                                PRIMARY KEY (`object_ref_id`),
                                KEY `idx_object_lookup` (`object_domain`, `object_type`, `object_id`, `event_id`),
                                CONSTRAINT `fk_audit_object_event`
                                    FOREIGN KEY (`event_id`)
                                        REFERENCES `audit_event` (`event_id`)
                                        ON DELETE RESTRICT
                                        ON UPDATE RESTRICT

) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci
    COMMENT='审计对象引用表';

