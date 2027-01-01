package db.migration;

import java.util.List;

/**
 * V1 基线静态表结构 DDL 分组 1，由 V1 迁移按顺序执行。
 */
final class BaselineSchemaPartOne {

    private BaselineSchemaPartOne() {
    }

    static List<String> statements() {
        return List.of(
                """
                CREATE TABLE auth_credential (
                  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
                  user_id BIGINT UNSIGNED NOT NULL COMMENT '用户标识，逻辑关联 user_account.id',
                  password_hash VARCHAR(100) NOT NULL COMMENT '密码 BCrypt 加盐散列，不可逆存储，禁止存明文或可逆加密',
                  password_changed_time DATETIME(3) NOT NULL COMMENT '密码最近设置或修改时间（UTC+8）',
                  failed_attempt_count SMALLINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '连续密码失败次数，仅账号启用且密码不匹配时累计',
                  lock_until_time DATETIME(3) NULL DEFAULT NULL COMMENT '锁定截止时间（UTC+8），NULL 表示未锁定',
                  is_password_change_required TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否强制改密：0 否，1 是',
                  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
                  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
                  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
                  PRIMARY KEY (id),
                  UNIQUE KEY uk_auth_credential_user_id (user_id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='用户凭证与登录失败锁定状态（MOD-AUTH，高敏感）'
                """,
                """
                CREATE TABLE auth_session (
                  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
                  user_id BIGINT UNSIGNED NOT NULL COMMENT '用户标识，逻辑关联 user_account.id',
                  token_digest CHAR(64) NOT NULL COMMENT '会话令牌 SHA-256 摘要（64 位十六进制），不保存令牌明文',
                  login_time DATETIME(3) NOT NULL COMMENT '登录成功时间（UTC+8）',
                  last_active_time DATETIME(3) NOT NULL COMMENT '最后活动时间（UTC+8），按不超过 60 秒节流写回',
                  source_ip VARCHAR(64) NOT NULL DEFAULT '' COMMENT '登录来源地址，IPv4/IPv6 或可信代理解析后的来源地址',
                  absolute_expire_time DATETIME(3) NOT NULL COMMENT '绝对失效时间（UTC+8），登录时间加绝对有效期',
                  session_status TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '会话状态：1 有效 ACTIVE，2 到期失效 EXPIRED，3 主动退出 LOGOUT，4 强制下线 FORCED_OFFLINE，5 其他失效 INVALIDATED',
                  invalid_time DATETIME(3) NULL DEFAULT NULL COMMENT '失效时间（UTC+8），有效会话为 NULL',
                  is_redis_cleanup_pending TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Redis 活跃索引清理待补偿标志：0 否，1 是',
                  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
                  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
                  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
                  PRIMARY KEY (id),
                  UNIQUE KEY uk_auth_session_token_digest (token_digest),
                  KEY idx_auth_session_user_id_session_status_invalid_time (user_id, session_status, invalid_time),
                  KEY idx_auth_session_session_status_invalid_time (session_status, invalid_time),
                  KEY idx_auth_session_session_status_absolute_expire_time (session_status, absolute_expire_time),
                  KEY idx_auth_session_session_status_last_active_time (session_status, last_active_time)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='会话持久事实源（MOD-AUTH，高敏感，失效后保留 7 天）'
                """,
                """
                CREATE TABLE auth_security_policy (
                  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
                  policy_key VARCHAR(64) NOT NULL COMMENT '策略项编码，9 项：password_min_length、password_max_length、password_required_categories、password_expire_days、session_idle_minutes、session_absolute_hours、captcha_expire_minutes、login_fail_threshold、login_lock_minutes',
                  policy_value INT UNSIGNED NOT NULL COMMENT '策略当前值，整数，单位与合法范围由应用按 BR-AUTH-01-12 校验，默认值见 §3.2',
                  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
                  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
                  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
                  PRIMARY KEY (id),
                  UNIQUE KEY uk_auth_security_policy_policy_key (policy_key)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='安全策略参数当前值（MOD-AUTH，内部，当前值长期保留）'
                """,
                """
                CREATE TABLE user_account (
                  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
                  login_account VARCHAR(64) NOT NULL COMMENT '登录账号，创建后不可修改，未删除记录全局唯一，删除时置为空串',
                  real_name VARCHAR(64) NOT NULL COMMENT '姓名，删除时置为空串',
                  dept_id BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '归属部门标识，逻辑关联 dept_node.id，正常用户必填大于 0，删除时置为 0',
                  enable_status TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '账号状态：1 启用，2 停用',
                  is_initial_admin TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否初始超级管理员：0 否，1 是',
                  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
                  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
                  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
                  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
                  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
                  PRIMARY KEY (id),
                  UNIQUE KEY uk_user_account_login_account_delete_token (login_account, delete_token),
                  KEY idx_user_account_dept_id_create_time_id (dept_id, create_time, id),
                  KEY idx_user_account_create_time_id (create_time, id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='用户主数据与状态（MOD-USER，敏感）'
                """,
                """
                CREATE TABLE user_role (
                  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
                  user_id BIGINT UNSIGNED NOT NULL COMMENT '用户标识，逻辑关联 user_account.id，删除用户时置为 0',
                  role_id BIGINT UNSIGNED NOT NULL COMMENT '角色标识，逻辑关联 role_info.id，删除用户时置为 0',
                  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
                  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
                  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
                  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
                  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
                  PRIMARY KEY (id),
                  UNIQUE KEY uk_user_role_user_id_role_id_delete_token (user_id, role_id, delete_token),
                  KEY idx_user_role_role_id_is_deleted (role_id, is_deleted)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='用户与角色关联（MOD-USER，敏感）'
                """
        );
    }
}
