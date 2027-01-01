package com.riccon.rbac.role.api;

import java.util.Collection;
import java.util.Map;

/**
 * IF-ROLE-16/IF-ROLE-17 角色校验、摘要查询与内置超级管理员角色初始化公开应用接口。
 */
public interface RoleAssignmentApi {

    /**
     * 按角色标识集合批量查询未删除角色摘要；调用方负责先对重复标识去重并校验返回集合完整性。
     *
     * @param roleIds 角色标识集合
     * @return 角色标识到摘要的映射（仅包含存在的未删除角色）
     */
    Map<Long, RoleAssignmentInfo> findActiveRoles(Collection<Long> roleIds);

    /**
     * 幂等确保内置超级管理员角色存在且固定属性正确；属性不符、多条或名称/编码被占用时失败关闭。
     *
     * @return 内置角色信息与本次是否新建
     */
    BuiltinRoleInfo ensureBuiltinRole();
}
