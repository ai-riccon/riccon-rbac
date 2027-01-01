package com.riccon.rbac.auth.infra;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/**
 * auth_security_policy 表只读 Mapper，按策略项读取当前值。
 */
@Mapper
public interface AuthSecurityPolicyMapper {

    @Select("SELECT policy_key AS policyKey, policy_value AS policyValue FROM auth_security_policy")
    List<Map<String, Object>> selectAll();
}
