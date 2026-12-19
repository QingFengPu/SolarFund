-- 按照外键依赖关系，先删除子表
DROP TABLE IF EXISTS `iam_scope`;
DROP TABLE IF EXISTS `iam_account_role`;
DROP TABLE IF EXISTS `iam_role_module`;

-- 再删除基础表
DROP TABLE IF EXISTS `iam_module`;
DROP TABLE IF EXISTS `iam_role`;
DROP TABLE IF EXISTS `iam_account`;

DROP TABLE IF EXISTS `audit_outbox`;


-- 账号
CREATE TABLE `iam_account` (
                               `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '账号编号，主键',
                               `username`      VARCHAR(64) NOT NULL COMMENT '登录名，唯一，入库前统一转小写',
                               `display_name`  VARCHAR(100) NOT NULL COMMENT '显示名称，界面展示用',
                               `password`      VARCHAR(255) NOT NULL COMMENT '密码哈希',
                               `status`        VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' COMMENT '账号状态：DISABLED PENDING ACTIVE',
                               `created_at`    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                               `updated_at`    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                               PRIMARY KEY (`id`),
                               UNIQUE KEY `uq_account_login` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='账号表';


-- 角色
CREATE TABLE `iam_role` (
                            `role_code` VARCHAR(32) NOT NULL COMMENT '角色编码，权限判断用，主键',
                            `role_name` VARCHAR(60) NOT NULL COMMENT '角色显示名称',
                            PRIMARY KEY (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预设角色表';


-- 功能模块
CREATE TABLE `iam_module` (
                              `module_code` CHAR(3) NOT NULL COMMENT '模块编号 M01~M13，主键',
                              `module_name` VARCHAR(80) NOT NULL COMMENT '模块业务名称',
                              PRIMARY KEY (`module_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='功能模块表';


-- 角色模块许可
CREATE TABLE `iam_role_module` (
                                   `role_code` VARCHAR(32) NOT NULL COMMENT '角色编码',
                                   `module_code` CHAR(3) NOT NULL COMMENT '被许可访问的模块编号',
                                   PRIMARY KEY (`role_code`, `module_code`),
                                   FOREIGN KEY (`role_code`) REFERENCES `iam_role`(`role_code`),
                                   FOREIGN KEY (`module_code`) REFERENCES `iam_module`(`module_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色模块许可表，无记录即拒绝';


-- 账号角色任期
CREATE TABLE `iam_account_role` (
                                    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '分配编号，主键',
                                    `account_id` BIGINT UNSIGNED NOT NULL COMMENT '被分配角色的账号编号',
                                    `role_code` VARCHAR(32) NOT NULL COMMENT '取得的角色编码',
                                    `valid_from` DATETIME(6) NOT NULL COMMENT '任期开始时刻',
                                    `valid_to` DATETIME(6) NULL COMMENT '任期结束时刻，空表示未截止',
                                    PRIMARY KEY (`id`),
                                    UNIQUE KEY `uk_assignment_role` (`id`, `role_code`),
                                    KEY `ix_ar` (`account_id`, `role_code`, `valid_from`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='账号角色任期表';


-- 模块范围授权
CREATE TABLE `iam_scope` (
                             `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '授权记录编号，主键',
                             `assignment_id` BIGINT UNSIGNED NOT NULL COMMENT '账号角色任期编号',
                             `role_code` VARCHAR(32) NOT NULL COMMENT '角色编码，用于校验任期与模块许可',
                             `module_code` CHAR(3) NOT NULL COMMENT '范围授权适用的模块编号',
                             `scope_type` VARCHAR(16) NOT NULL COMMENT '可访问对象层级',
                             `scope_id` BIGINT UNSIGNED NULL COMMENT '公司/地区/电站编号，平台级或公共范围为空',
                             `valid_from` DATETIME(6) NOT NULL COMMENT '范围授权生效时刻',
                             `valid_to` DATETIME(6) NULL COMMENT '范围授权撤销或到期时刻，空表示未截止',
                             PRIMARY KEY (`id`),
                             KEY `ix_scope` (`assignment_id`, `module_code`, `scope_type`, `scope_id`, `valid_from`),
                             FOREIGN KEY (`assignment_id`, `role_code`)
                                 REFERENCES `iam_account_role`(`id`, `role_code`),
                             FOREIGN KEY (`role_code`, `module_code`)
                                 REFERENCES `iam_role_module`(`role_code`, `module_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='模块范围授权表';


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


START TRANSACTION;

-- =============================================
-- 1. 初始化角色
-- =============================================
INSERT INTO iam_role (role_code, role_name) VALUES
                                                ('SYSTEM_ADMIN', '系统管理员'),
                                                ('OPERATION_MANAGER', '运营管理人员'),
                                                ('OPERATOR', '运维人员'),
                                                ('TECH_MAINTAINER', '技术维护人员');


-- =============================================
-- 2. 初始化13个功能模块
-- =============================================
INSERT INTO iam_module (module_code, module_name) VALUES
                                                      ('M01', '用户与模块权限'),
                                                      ('M02', '电站与设备档案'),
                                                      ('M03', '数据接入与质量管理'),
                                                      ('M04', '运行监控'),
                                                      ('M05', '发电预测与效果查询'),
                                                      ('M06', '异常与巡检档案查询'),
                                                      ('M07', '运维作业'),
                                                      ('M08', '设备知识库管理'),
                                                      ('M09', '设备知识问答'),
                                                      ('M10', '运营分析助手'),
                                                      ('M11', '算法与检测规则管理'),
                                                      ('M12', '运营报表与导出'),
                                                      ('M13', '操作日志与审计');


-- =============================================
-- 3. 系统管理员模块权限
-- M01、M02、M03、M13
-- =============================================
INSERT INTO iam_role_module (role_code, module_code) VALUES
                                                         ('SYSTEM_ADMIN', 'M01'),
                                                         ('SYSTEM_ADMIN', 'M02'),
                                                         ('SYSTEM_ADMIN', 'M03'),
                                                         ('SYSTEM_ADMIN', 'M13');


-- =============================================
-- 4. 运营管理人员模块权限
-- M04、M05、M06、M09、M10、M12
-- =============================================
INSERT INTO iam_role_module (role_code, module_code) VALUES
                                                         ('OPERATION_MANAGER', 'M04'),
                                                         ('OPERATION_MANAGER', 'M05'),
                                                         ('OPERATION_MANAGER', 'M06'),
                                                         ('OPERATION_MANAGER', 'M09'),
                                                         ('OPERATION_MANAGER', 'M10'),
                                                         ('OPERATION_MANAGER', 'M12');


-- =============================================
-- 5. 运维人员模块权限
-- M04、M05、M06、M07、M09、M10、M12
-- =============================================
INSERT INTO iam_role_module (role_code, module_code) VALUES
                                                         ('OPERATOR', 'M04'),
                                                         ('OPERATOR', 'M05'),
                                                         ('OPERATOR', 'M06'),
                                                         ('OPERATOR', 'M07'),
                                                         ('OPERATOR', 'M09'),
                                                         ('OPERATOR', 'M10'),
                                                         ('OPERATOR', 'M12');


-- =============================================
-- 6. 技术维护人员模块权限
-- M04、M05、M06、M08、M09、M10、M11、M12
-- =============================================
INSERT INTO iam_role_module (role_code, module_code) VALUES
                                                         ('TECH_MAINTAINER', 'M04'),
                                                         ('TECH_MAINTAINER', 'M05'),
                                                         ('TECH_MAINTAINER', 'M06'),
                                                         ('TECH_MAINTAINER', 'M08'),
                                                         ('TECH_MAINTAINER', 'M09'),
                                                         ('TECH_MAINTAINER', 'M10'),
                                                         ('TECH_MAINTAINER', 'M11'),
                                                         ('TECH_MAINTAINER', 'M12');


-- =============================================
-- 5. 创建两个账号
-- =============================================
INSERT INTO iam_account (
    id,
    username,
    display_name,
    password,
    status
) VALUES
      (1, 'admin', '系统管理员',
       '$10$74W2ER/EY6ugQ1QcgO.gjeWbeEH7N.PtD.EjQPkCpSK6dOaAPsM/e', 'ACTIVE'),
      (2, 'tech', '技术维护人员',
       '$10$74W2ER/EY6ugQ1QcgO.gjeWbeEH7N.PtD.EjQPkCpSK6dOaAPsM/e', 'ACTIVE');


-- =============================================
-- 6. 分配角色
-- =============================================
INSERT INTO iam_account_role (
    account_id,
    role_code,
    valid_from,
    valid_to
) VALUES
      (1, 'SYSTEM_ADMIN', CURRENT_TIMESTAMP(6), NULL),
      (2, 'TECH_MAINTAINER', CURRENT_TIMESTAMP(6), NULL);


-- =============================================
-- 7. 授予系统管理员平台级数据范围
-- =============================================
INSERT INTO iam_scope (
    assignment_id,
    role_code,
    module_code,
    scope_type,
    scope_id,
    valid_from,
    valid_to
)
SELECT
    1,
    'SYSTEM_ADMIN',
    module_code,
    'PLATFORM',
    NULL,
    CURRENT_TIMESTAMP(6),
    NULL
FROM iam_module
WHERE module_code IN ('M01', 'M02', 'M03', 'M13');


-- =============================================
-- 8. 授予技术维护人员平台级数据范围
-- =============================================
INSERT INTO iam_scope (
    assignment_id,
    role_code,
    module_code,
    scope_type,
    scope_id,
    valid_from,
    valid_to
)
SELECT
    2,
    'TECH_MAINTAINER',
    module_code,
    'PLATFORM',
    NULL,
    CURRENT_TIMESTAMP(6),
    NULL
FROM iam_module
WHERE module_code IN ('M04', 'M05', 'M06', 'M08', 'M09', 'M10', 'M11', 'M12');

COMMIT;
