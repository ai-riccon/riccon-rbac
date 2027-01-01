package com.riccon.rbac.user.infra;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import com.riccon.rbac.user.domain.UserAccount;
import com.riccon.rbac.user.domain.UserAccountRepository;
import com.riccon.rbac.user.domain.UserEnableStatus;
import com.riccon.rbac.user.domain.UserQueryCriteria;

/**
 * 用户账号仓储实现：批量键集扫描应用层包含匹配，避免 SQL LIKE/函数，最高读取 200 行一批。
 */
@Repository
public class UserAccountRepositoryImpl implements UserAccountRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(UserAccountRepositoryImpl.class);
    private static final int CONTAINS_BATCH_SIZE = 200;
    private static final int MAX_IN_SIZE = 1000;
    private static final int CAPACITY_WARN_THRESHOLD = 10_000;

    private final UserAccountMapper mapper;

    public UserAccountRepositoryImpl(UserAccountMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public Optional<UserAccount> findActiveById(long userId) {
        if (userId <= 0L) {
            return Optional.empty();
        }
        UserAccountRecord record = mapper.selectActiveById(userId);
        return record == null ? Optional.empty() : Optional.of(toDomain(record));
    }

    @Override
    public Optional<UserAccount> findActiveByLoginAccount(String loginAccount) {
        if (loginAccount == null || loginAccount.isEmpty()) {
            return Optional.empty();
        }
        UserAccountRecord record = mapper.selectActiveByLoginAccount(loginAccount);
        return record == null ? Optional.empty() : Optional.of(toDomain(record));
    }

    @Override
    public Optional<UserAccount> findInitialAdmin() {
        UserAccountRecord record = mapper.selectInitialAdmin();
        return record == null ? Optional.empty() : Optional.of(toDomain(record));
    }

    @Override
    public long insert(UserAccount account) {
        UserAccountRecord record = new UserAccountRecord();
        record.setLoginAccount(account.loginAccount());
        record.setRealName(account.realName());
        record.setDeptId(account.deptId());
        record.setEnableStatus(account.enableStatus().code());
        record.setInitialAdmin(account.initialAdmin() ? 1 : 0);
        record.setVersion(0);
        record.setCreateTime(account.createTime());
        record.setUpdateTime(account.updateTime());
        mapper.insert(record);
        return record.getId() == null ? 0L : record.getId();
    }

    @Override
    public boolean updateInfo(
            long userId,
            int expectedVersion,
            String realName,
            long deptId,
            UserEnableStatus enableStatus,
            LocalDateTime updateTime) {
        return mapper.updateInfo(userId, expectedVersion, realName, deptId, enableStatus.code(), updateTime) == 1;
    }

    @Override
    public boolean updateStatus(
            long userId, int expectedVersion, UserEnableStatus enableStatus, LocalDateTime updateTime) {
        return mapper.updateStatus(userId, expectedVersion, enableStatus.code(), updateTime) == 1;
    }

    @Override
    public boolean incrementVersion(long userId, int expectedVersion, LocalDateTime updateTime) {
        return mapper.incrementVersion(userId, expectedVersion, updateTime) == 1;
    }

    @Override
    public boolean logicalDelete(long userId, int expectedVersion, LocalDateTime updateTime) {
        return mapper.logicalDelete(userId, expectedVersion, updateTime) == 1;
    }

    @Override
    public long countActive(UserQueryCriteria criteria) {
        if (criteria.impossible()) {
            return 0L;
        }
        Integer status = criteria.enableStatus() == null ? null : criteria.enableStatus().code();
        if (criteria.allowedDeptIds() != null && criteria.allowedDeptIds().size() > MAX_IN_SIZE) {
            return mapper.countActiveWithDeptBatches(
                    status, splitDeptBatches(criteria.allowedDeptIds()),
                    criteria.includeSelfAllowed(), criteria.operatorId());
        }
        return mapper.countActive(status, criteria.allowedDeptIds(), criteria.includeSelfAllowed(), criteria.operatorId());
    }

    @Override
    public List<UserAccount> findActivePage(UserQueryCriteria criteria) {
        if (criteria.impossible()) {
            return List.of();
        }
        Integer status = criteria.enableStatus() == null ? null : criteria.enableStatus().code();
        List<UserAccountRecord> records;
        if (criteria.allowedDeptIds() != null && criteria.allowedDeptIds().size() > MAX_IN_SIZE) {
            records = mapper.selectActivePageWithDeptBatches(
                    status, splitDeptBatches(criteria.allowedDeptIds()),
                    criteria.includeSelfAllowed(), criteria.operatorId(),
                    criteria.limit(), criteria.offset());
        } else {
            records = mapper.selectActivePage(
                    status, criteria.allowedDeptIds(), criteria.includeSelfAllowed(),
                    criteria.operatorId(), criteria.limit(), criteria.offset());
        }
        List<UserAccount> result = new ArrayList<>();
        if (records != null) {
            for (UserAccountRecord record : records) {
                result.add(toDomain(record));
            }
        }
        return result;
    }

    @Override
    public List<UserAccount> scanActiveForContains(UserQueryCriteria criteria) {
        if (criteria.impossible()) {
            return List.of();
        }
        boolean deptOverLimit = criteria.allowedDeptIds() != null
                && criteria.allowedDeptIds().size() > MAX_IN_SIZE;
        List<UserAccount> matched = new ArrayList<>();
        LocalDateTime cursorTime = null;
        Long cursorId = null;
        boolean warned = false;
        while (true) {
            List<UserAccountRecord> batch = mapper.selectContainsBatch(
                    criteria.enableStatus() == null ? null : criteria.enableStatus().code(),
                    deptOverLimit ? null : criteria.allowedDeptIds(),
                    deptOverLimit ? false : criteria.includeSelfAllowed(),
                    criteria.operatorId(),
                    cursorTime,
                    cursorId,
                    CONTAINS_BATCH_SIZE);
            if (batch == null || batch.isEmpty()) {
                break;
            }
            for (UserAccountRecord record : batch) {
                UserAccount account = toDomain(record);
                if ((!deptOverLimit || matchesDeptScope(account, criteria))
                        && matchesContains(account, criteria)) {
                    matched.add(account);
                    if (matched.size() > CAPACITY_WARN_THRESHOLD && !warned) {
                        warned = true;
                        LOGGER.warn("用户列表包含筛选匹配行超过 {}，继续按每批 200 键集读取", CAPACITY_WARN_THRESHOLD);
                    }
                }
            }
            if (batch.size() < CONTAINS_BATCH_SIZE) {
                break;
            }
            UserAccountRecord last = batch.get(batch.size() - 1);
            cursorTime = last.getCreateTime();
            cursorId = last.getId();
            if (cursorTime == null || cursorId == null) {
                break;
            }
        }
        return matched;
    }

    private List<List<Long>> splitDeptBatches(List<Long> allowedDeptIds) {
        List<List<Long>> batches = new ArrayList<>();
        for (int start = 0; start < allowedDeptIds.size(); start += MAX_IN_SIZE) {
            batches.add(allowedDeptIds.subList(start, Math.min(start + MAX_IN_SIZE, allowedDeptIds.size())));
        }
        return batches;
    }

    private boolean matchesDeptScope(UserAccount account, UserQueryCriteria criteria) {
        if (criteria.includeSelfAllowed() && account.id() == criteria.operatorId()) {
            return true;
        }
        return criteria.allowedDeptIds() != null && criteria.allowedDeptIds().contains(account.deptId());
    }

    private boolean matchesContains(UserAccount account, UserQueryCriteria criteria) {
        if (criteria.loginAccountContains() != null && !criteria.loginAccountContains().isEmpty()
                && !account.loginAccount().contains(criteria.loginAccountContains())) {
            return false;
        }
        return criteria.realNameContains() == null || criteria.realNameContains().isEmpty()
                || account.realName().contains(criteria.realNameContains());
    }

    private UserAccount toDomain(UserAccountRecord record) {
        return new UserAccount(
                record.getId() == null ? 0L : record.getId(),
                record.getLoginAccount() == null ? "" : record.getLoginAccount(),
                record.getRealName() == null ? "" : record.getRealName(),
                record.getDeptId() == null ? 0L : record.getDeptId(),
                UserEnableStatus.fromCode(record.getEnableStatus() == null ? 1 : record.getEnableStatus()),
                record.getInitialAdmin() != null && record.getInitialAdmin() == 1,
                record.getVersion() == null ? 0 : record.getVersion(),
                record.getCreateTime(),
                record.getUpdateTime());
    }
}
