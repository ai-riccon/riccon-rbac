package com.riccon.rbac.user.infra;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * MOD-USER 最小只读 Mapper，仅访问本模块独占的 user_account 与 user_role 表。
 */
@Mapper
public interface UserQueryMapper {

    @Select("SELECT id AS userId, login_account AS loginAccount, real_name AS realName, "
            + "dept_id AS deptId, enable_status AS enableStatus "
            + "FROM user_account WHERE login_account = #{loginAccount} AND is_deleted = 0 LIMIT 1")
    Map<String, Object> selectByLoginAccount(@Param("loginAccount") String loginAccount);

    @Select("SELECT id AS userId, login_account AS loginAccount, real_name AS realName, "
            + "dept_id AS deptId, enable_status AS enableStatus "
            + "FROM user_account WHERE id = #{userId} AND is_deleted = 0 LIMIT 1")
    Map<String, Object> selectById(@Param("userId") long userId);

    @Select("SELECT role_id FROM user_role WHERE user_id = #{userId} AND is_deleted = 0")
    List<Long> selectRoleIdsByUserId(@Param("userId") long userId);
}
