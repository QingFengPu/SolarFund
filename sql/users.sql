-- 按照外键依赖关系，先删除子表
DROP TABLE IF EXISTS `iam_scope`;
DROP TABLE IF EXISTS `iam_account_role`;
DROP TABLE IF EXISTS `iam_role_module`;

-- 再删除基础表
DROP TABLE IF EXISTS `iam_module`;
DROP TABLE IF EXISTS `iam_role`;
DROP TABLE IF EXISTS `iam_account`;


-- 账号
CREATE TABLE `iam_account` (
                               `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '账号编号，主键',
                               `username`      VARCHAR(64) NOT NULL COMMENT '登录名，唯一，入库前统一转小写',
                               `display_name`  VARCHAR(100) NOT NULL COMMENT '显示名称，界面展示用',
                               `password`      VARCHAR(255) NOT NULL COMMENT '密码哈希',
                               `status`        TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '账号状态：0=停用 1=启用 2=待审核',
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