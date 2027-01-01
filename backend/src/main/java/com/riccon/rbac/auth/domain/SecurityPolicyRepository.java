package com.riccon.rbac.auth.domain;

import java.util.Map;

/**
 * 安全策略当前值仓储端口：查询已保存策略与版本，按 policy_key 以 version 乐观锁更新或插入。
 */
public interface SecurityPolicyRepository {

    /**
     * 读取已保存的策略项编码与整数值映射。
     */
    Map<String, Integer> loadPolicyValues();

    /**
     * 读取已保存策略项映射与策略集合版本；无记录时返回空映射与版本 0。
     */
    SavedSecurityPolicy loadSavedState();

    /**
     * 按策略项编码更新值并递增 version，仅当行版本等于期望版本时成功。
     */
    boolean updateValue(String policyKey, int policyValue, int expectedVersion);

    /**
     * 按策略项编码插入新行并写入目标版本。
     */
    boolean insertValue(String policyKey, int policyValue, int version);
}
