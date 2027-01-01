package com.riccon.rbac.user.domain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 用户账号仓储接口：仅访问 user_account 表，SQL 由 infra 实现参数化与分批查询。
 */
public interface UserAccountRepository {

    Optional<UserAccount> findActiveById(long userId);

    Optional<UserAccount> findActiveByLoginAccount(String loginAccount);

    Optional<UserAccount> findInitialAdmin();

    long insert(UserAccount account);

    boolean updateInfo(
            long userId,
            int expectedVersion,
            String realName,
            long deptId,
            UserEnableStatus enableStatus,
            LocalDateTime updateTime);

    boolean updateStatus(
            long userId,
            int expectedVersion,
            UserEnableStatus enableStatus,
            LocalDateTime updateTime);

    boolean incrementVersion(long userId, int expectedVersion, LocalDateTime updateTime);

    boolean logicalDelete(long userId, int expectedVersion, LocalDateTime updateTime);

    long countActive(UserQueryCriteria criteria);

    List<UserAccount> findActivePage(UserQueryCriteria criteria);

    List<UserAccount> scanActiveForContains(UserQueryCriteria criteria);
}
