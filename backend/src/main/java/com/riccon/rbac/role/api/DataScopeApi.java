package com.riccon.rbac.role.api;

/**
 * IF-ROLE-10/IF-ROLE-11 实时数据范围计算与判定公开应用接口，供 MOD-USER 使用。
 */
public interface DataScopeApi {

    /**
     * 按用户启用角色实时计算并集数据范围；用户不存在、停用或无启用角色时返回空范围。
     *
     * @param userId 用户标识
     * @return 数据范围公开值对象
     */
    EffectiveDataScopeInfo resolveDataScope(long userId);

    /**
     * 判定目标归属部门与归属用户是否在当前用户数据范围内；双 0 或空归属默认拒绝。
     *
     * @param userId 当前用户标识
     * @param ownerDeptId 目标归属部门标识（0 表示无归属）
     * @param ownerUserId 目标归属用户标识（0 表示无归属）
     * @return 允许访问返回 true
     */
    boolean allows(long userId, long ownerDeptId, long ownerUserId);
}
