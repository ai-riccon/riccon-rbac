package db.migration;

import java.util.List;

/**
 * V1 基线静态表结构 DDL 分组 3，由 V1 迁移按顺序执行。
 */
final class BaselineSchemaPartThree {

    private BaselineSchemaPartThree() {
    }

    static List<String> statements() {
        return List.of(
                """
                CREATE TABLE dept_node (
                  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
                  parent_id BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '上级部门标识，0 表示根部门无上级，逻辑关联 dept_node.id',
                  dept_name VARCHAR(64) NOT NULL COMMENT '部门名称，同一上级下未删除记录唯一',
                  display_order INT UNSIGNED NOT NULL DEFAULT 1 COMMENT '同级显示顺序，正整数，同序按创建时间升序',
                  remark VARCHAR(500) NOT NULL DEFAULT '' COMMENT '部门备注',
                  is_root TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否根部门：0 否，1 是',
                  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
                  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
                  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
                  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
                  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
                  PRIMARY KEY (id),
                  UNIQUE KEY uk_dept_node_parent_id_dept_name_delete_token (parent_id, dept_name, delete_token),
                  KEY idx_dept_node_parent_id_display_order_create_time_id (parent_id, display_order, create_time, id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='部门树节点（MOD-DEPT，内部）'
                """,
                """
                CREATE TABLE config_dict_type (
                  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
                  dict_code VARCHAR(64) NOT NULL COMMENT '字典类型编码，未删除记录全局唯一，创建后不可修改',
                  dict_name VARCHAR(128) NOT NULL COMMENT '字典类型名称',
                  enable_status TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态：1 启用，2 停用',
                  remark VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
                  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
                  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
                  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
                  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
                  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
                  PRIMARY KEY (id),
                  UNIQUE KEY uk_config_dict_type_dict_code_delete_token (dict_code, delete_token),
                  KEY idx_config_dict_type_create_time_id (create_time, id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='字典类型（MOD-CONFIG，内部）'
                """,
                """
                CREATE TABLE config_dict_item (
                  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
                  dict_type_id BIGINT UNSIGNED NOT NULL COMMENT '字典类型标识，逻辑关联 config_dict_type.id',
                  item_value VARCHAR(100) NOT NULL COMMENT '字典项值，同一字典类型下未删除记录唯一',
                  item_label VARCHAR(128) NOT NULL COMMENT '字典项标签',
                  display_order INT UNSIGNED NOT NULL DEFAULT 1 COMMENT '显示顺序，正整数',
                  enable_status TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态：1 启用，2 停用',
                  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
                  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
                  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
                  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
                  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
                  PRIMARY KEY (id),
                  UNIQUE KEY uk_config_dict_item_dict_type_id_item_value_delete_token (dict_type_id, item_value, delete_token),
                  KEY idx_config_dict_item_dict_type_id_display_order_id (dict_type_id, display_order, id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='字典项（MOD-CONFIG，内部）'
                """,
                """
                CREATE TABLE config_param (
                  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
                  param_code VARCHAR(100) NOT NULL COMMENT '参数编码，未删除记录全局唯一，创建后不可修改',
                  param_name VARCHAR(128) NOT NULL COMMENT '参数名称',
                  param_value VARCHAR(2000) NOT NULL COMMENT '参数值，必填，业务按参数编码读取',
                  enable_status TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态：1 启用，2 停用',
                  remark VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
                  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
                  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
                  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
                  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
                  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
                  PRIMARY KEY (id),
                  UNIQUE KEY uk_config_param_param_code_delete_token (param_code, delete_token),
                  KEY idx_config_param_create_time_id (create_time, id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='系统参数配置（MOD-CONFIG，内部）'
                """
        );
    }
}
