package db.migration;

import java.util.List;

/**
 * V1 基线静态表结构 DDL 分组 2，由 V1 迁移按顺序执行。
 */
final class BaselineSchemaPartTwo {

    private BaselineSchemaPartTwo() {
    }

    static List<String> statements() {
        return List.of(
                """
                CREATE TABLE user_init_marker (
                  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
                  marker_code VARCHAR(64) NOT NULL COMMENT '初始化标记编码，固定唯一标识系统初始化批次',
                  initialized_time DATETIME(3) NOT NULL COMMENT '初始化完成时间（UTC+8）',
                  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
                  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
                  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
                  PRIMARY KEY (id),
                  UNIQUE KEY uk_user_init_marker_marker_code (marker_code)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='系统初始化一次性标记（MOD-USER，内部，单记录长期保留）'
                """,
                """
                CREATE TABLE role_info (
                  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
                  role_name VARCHAR(64) NOT NULL COMMENT '角色名称，未删除记录全局唯一',
                  role_code VARCHAR(64) NOT NULL COMMENT '角色编码，未删除记录全局唯一，创建后不可修改',
                  enable_status TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '角色状态：1 启用，2 停用',
                  data_scope_type TINYINT UNSIGNED NOT NULL DEFAULT 4 COMMENT '数据范围类型：1 全部，2 本部门及子部门，3 本部门，4 仅本人，5 自定义部门',
                  remark VARCHAR(500) NOT NULL DEFAULT '' COMMENT '角色说明或备注',
                  is_builtin TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否内置超级管理员角色：0 否，1 是',
                  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
                  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
                  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
                  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
                  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
                  PRIMARY KEY (id),
                  UNIQUE KEY uk_role_info_role_name_delete_token (role_name, delete_token),
                  UNIQUE KEY uk_role_info_role_code_delete_token (role_code, delete_token),
                  KEY idx_role_info_create_time_id (create_time, id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='角色主数据与数据范围类型（MOD-ROLE，内部）'
                """,
                """
                CREATE TABLE role_menu (
                  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
                  role_id BIGINT UNSIGNED NOT NULL COMMENT '角色标识，逻辑关联 role_info.id',
                  menu_id BIGINT UNSIGNED NOT NULL COMMENT '菜单或按钮节点标识，逻辑关联 menu_node.id',
                  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
                  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
                  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
                  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
                  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
                  PRIMARY KEY (id),
                  UNIQUE KEY uk_role_menu_role_id_menu_id_delete_token (role_id, menu_id, delete_token),
                  KEY idx_role_menu_menu_id_is_deleted (menu_id, is_deleted)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='角色与菜单按钮权限项关联（MOD-ROLE，内部）'
                """,
                """
                CREATE TABLE role_data_scope_dept (
                  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
                  role_id BIGINT UNSIGNED NOT NULL COMMENT '角色标识，逻辑关联 role_info.id',
                  dept_id BIGINT UNSIGNED NOT NULL COMMENT '自定义数据范围部门标识，逻辑关联 dept_node.id',
                  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
                  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
                  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
                  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
                  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
                  PRIMARY KEY (id),
                  UNIQUE KEY uk_role_data_scope_dept_role_id_dept_id_delete_token (role_id, dept_id, delete_token),
                  KEY idx_role_data_scope_dept_dept_id_is_deleted (dept_id, is_deleted)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='角色自定义数据范围部门集合（MOD-ROLE，内部）'
                """,
                """
                CREATE TABLE menu_node (
                  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
                  parent_id BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '上级节点标识，0 表示根级，逻辑关联 menu_node.id',
                  menu_name VARCHAR(64) NOT NULL COMMENT '节点名称，同一上级下未删除记录唯一',
                  menu_type TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '节点类型：1 目录，2 菜单，3 按钮（应用必须显式写入，默认 1 仅兜底）',
                  permission_code VARCHAR(100) NULL DEFAULT NULL COMMENT '权限标识，格式 模块:资源:操作；菜单与按钮必填且在未删除记录全局唯一，目录为 NULL',
                  display_order INT UNSIGNED NOT NULL DEFAULT 1 COMMENT '同级显示顺序，正整数，同序按创建时间升序',
                  enable_status TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '节点状态：1 启用，2 停用',
                  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
                  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
                  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
                  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
                  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
                  PRIMARY KEY (id),
                  UNIQUE KEY uk_menu_node_permission_code_delete_token (permission_code, delete_token),
                  UNIQUE KEY uk_menu_node_parent_id_menu_name_delete_token (parent_id, menu_name, delete_token),
                  KEY idx_menu_node_parent_id_display_order_create_time_id (parent_id, display_order, create_time, id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='菜单目录与按钮权限项树节点（MOD-MENU，内部）'
                """
        );
    }
}
