package com.riccon.rbac.user.application;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.user.api.UserAccessInfo;
import com.riccon.rbac.user.api.UserLoginInfo;
import com.riccon.rbac.user.api.UserQueryApi;
import com.riccon.rbac.user.infra.UserQueryMapper;

/**
 * IF-USER-12 用户查询最小实现，供登录认证与实时权限求值使用。
 */
@Service
public class UserQueryService implements UserQueryApi {

    private final UserQueryMapper userQueryMapper;

    public UserQueryService(UserQueryMapper userQueryMapper) {
        this.userQueryMapper = userQueryMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserLoginInfo> findByLoginAccount(String loginAccount) {
        if (loginAccount == null || loginAccount.isBlank()) {
            return Optional.empty();
        }
        Map<String, Object> row = userQueryMapper.selectByLoginAccount(loginAccount);
        if (row == null || row.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(toLoginInfo(row));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAccessInfo> findAccessByUserId(long userId) {
        Map<String, Object> row = userQueryMapper.selectById(userId);
        if (row == null || row.isEmpty()) {
            return Optional.empty();
        }
        UserLoginInfo loginInfo = toLoginInfo(row);
        List<Long> roleIds = userQueryMapper.selectRoleIdsByUserId(userId);
        Set<Long> roleSet = roleIds == null ? Set.of() : new LinkedHashSet<>(roleIds);
        return Optional.of(new UserAccessInfo(
                loginInfo.userId(),
                loginInfo.loginAccount(),
                loginInfo.realName(),
                loginInfo.deptId(),
                loginInfo.enableStatus(),
                roleSet));
    }

    private UserLoginInfo toLoginInfo(Map<String, Object> row) {
        return new UserLoginInfo(
                asLong(read(row, "userId")),
                asString(read(row, "loginAccount")),
                asString(read(row, "realName")),
                asLong(read(row, "deptId")),
                asInt(read(row, "enableStatus")));
    }

    private Object read(Map<String, Object> row, String expectedKey) {
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (normalize(entry.getKey()).equals(normalize(expectedKey))) {
                return entry.getValue();
            }
        }
        return null;
    }

    private String normalize(String key) {
        return key == null ? "" : key.replace("_", "").toLowerCase();
    }

    private long asLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private int asInt(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    private String asString(Object value) {
        return value == null ? "" : String.valueOf(value);
    }
}
