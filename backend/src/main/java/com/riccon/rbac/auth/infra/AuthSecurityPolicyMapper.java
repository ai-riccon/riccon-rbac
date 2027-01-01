package com.riccon.rbac.auth.infra;

import java.util.List;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * auth_security_policy 表数据访问接口：按 policy_key 读取当前行，以 version 乐观锁更新并支持首次插入。
 */
@Mapper
public interface AuthSecurityPolicyMapper {

    @Select("SELECT policy_key AS policyKey, policy_value AS policyValue, version FROM auth_security_policy")
    List<AuthSecurityPolicyRecord> selectAllRows();

    @Update("UPDATE auth_security_policy SET policy_value = #{policyValue}, version = version + 1 "
            + "WHERE policy_key = #{policyKey} AND version = #{expectedVersion}")
    int updateValue(
            @Param("policyKey") String policyKey,
            @Param("policyValue") int policyValue,
            @Param("expectedVersion") int expectedVersion);

    @Insert("INSERT INTO auth_security_policy (policy_key, policy_value, version) "
            + "VALUES (#{policyKey}, #{policyValue}, #{version})")
    int insertValue(
            @Param("policyKey") String policyKey,
            @Param("policyValue") int policyValue,
            @Param("version") int version);
}
