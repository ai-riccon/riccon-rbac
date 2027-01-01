package com.riccon.rbac.auth.domain;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * 凭证聚合仓储接口，由基础设施层基于 auth_credential 表实现。
 */
public interface CredentialRepository {

    /**
     * 按用户标识查询凭证记录。
     *
     * @param userId 用户标识
     * @return 存在时返回凭证领域对象
     */
    Optional<Credential> findByUserId(long userId);

    /**
     * 以乐观锁条件更新连续失败次数，返回是否更新成功。
     */
    boolean updateFailedCount(long id, int version, int failedAttemptCount);

    /**
     * 以乐观锁条件更新失败次数并清除已过期的锁定时间，返回是否更新成功。
     */
    boolean updateFailedCountAndClearLock(long id, int version, int failedAttemptCount);

    /**
     * 以乐观锁条件更新失败次数并写入锁定截止时间，返回是否更新成功。
     */
    boolean updateFailedCountAndLock(
            long id, int version, int failedAttemptCount, LocalDateTime lockUntilTime);

    /**
     * 以乐观锁条件清空失败次数与锁定时间，返回是否更新成功。
     */
    boolean resetFailureState(long id, int version);
}
