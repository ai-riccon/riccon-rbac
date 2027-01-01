package com.riccon.rbac.menu.infra;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/**
 * MOD-MENU 最小只读 Mapper，仅读取本模块独占的 menu_node 表。
 */
@Mapper
public interface MenuEffectiveQueryMapper {

    @Select("SELECT id, parent_id AS parentId, permission_code AS permissionCode, "
            + "enable_status AS enableStatus "
            + "FROM menu_node WHERE is_deleted = 0 ORDER BY parent_id, display_order, create_time, id")
    List<Map<String, Object>> selectAllNodes();
}
