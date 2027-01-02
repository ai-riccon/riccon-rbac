package com.riccon.rbac.dept.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.riccon.rbac.dept.api.DeptRootApi;
import com.riccon.rbac.dept.api.DeptRootInfo;
import com.riccon.rbac.dept.domain.DeptNode;
import com.riccon.rbac.dept.domain.DeptNodeRepository;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * IF-DEPT-06 根部门初始化确保实现：存在未删除根部门时校验并返回，不存在时创建唯一根部门。
 * 并发初始化可能触发唯一键冲突或 MySQL 死锁；每次尝试使用独立 REQUIRES_NEW 短事务，
 * 使死锁回滚后可在新事务读取已提交竞争结果，并对瞬态并发异常按上限与递增退避重试。
 */
@Service
public class DeptRootService implements DeptRootApi {

    /** 默认根部门名称。 */
    private static final String DEFAULT_ROOT_NAME = "根部门";
    /** 根部门名称最大长度。 */
    private static final int MAX_DEPT_NAME_LENGTH = 64;
    /** 单次 ensureRootDepartment 最大尝试次数（首次 + 最多 4 次重试）。 */
    private static final int ROOT_ENSURE_MAX_ATTEMPTS = 5;
    /** 重试退避基数（毫秒）：第 n 次重试等待 base * 2^(n-1)，4 次退避合计 300ms。 */
    private static final long RETRY_BACKOFF_BASE_MILLIS = 20L;

    private final DeptNodeRepository deptNodeRepository;
    private final Clock clock;
    private final TransactionTemplate transactionTemplate;

    public DeptRootService(
            DeptNodeRepository deptNodeRepository,
            Clock clock,
            PlatformTransactionManager transactionManager) {
        this.deptNodeRepository = deptNodeRepository;
        this.clock = clock;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        // 每次尝试使用独立 REQUIRES_NEW 事务：死锁/唯一键冲突回滚后可在新事务读取已提交的竞争结果。
        this.transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /**
     * 确保根部门存在；并发唯一键冲突按当前读幂等返回，死锁等瞬态并发异常在独立事务中有限重试。
     *
     * @param rootDeptName 根部门名称，空值使用默认名称「根部门」
     * @return 根部门信息，created 表示本次调用是否创建
     */
    @Override
    public DeptRootInfo ensureRootDepartment(String rootDeptName) {
        String name = resolveRootName(rootDeptName);
        for (int attempt = 1; ; attempt++) {
            try {
                return transactionTemplate.execute(status -> ensureRootInTransaction(name));
            } catch (DuplicateKeyException | PessimisticLockingFailureException exception) {
                if (attempt >= ROOT_ENSURE_MAX_ATTEMPTS) {
                    throw exception;
                }
                sleepBeforeRetry(attempt, exception);
            }
        }
    }

    private DeptRootInfo ensureRootInTransaction(String name) {
        Optional<DeptNode> existing = deptNodeRepository.findRoot();
        if (existing.isPresent()) {
            DeptNode root = existing.get();
            validateRootInvariant(root);
            return new DeptRootInfo(root.id(), root.deptName(), root.version(), false);
        }
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
        DeptNode draft = new DeptNode(0L, 0L, name, 1, "", true, 0, now);
        try {
            long deptId = deptNodeRepository.insert(draft);
            return new DeptRootInfo(deptId, name, 0, true);
        } catch (DuplicateKeyException exception) {
            // 并发初始化竞争失败后按当前读重新获取既有根部门并幂等返回，不向调用方抛出唯一键冲突。
            DeptNode raced = deptNodeRepository.lockRootForUpdate().orElseThrow(() -> exception);
            validateRootInvariant(raced);
            return new DeptRootInfo(raced.id(), raced.deptName(), raced.version(), false);
        }
    }

    private void sleepBeforeRetry(int attempt, RuntimeException original) {
        try {
            // 重试前递增退避（20/40/80/160ms，累计 300ms），避免并发事务持续碰撞。
            Thread.sleep(RETRY_BACKOFF_BASE_MILLIS * (1L << (attempt - 1)));
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw original;
        }
    }

    private void validateRootInvariant(DeptNode root) {
        if (!root.root() || root.parentId() != 0L) {
            throw new IllegalStateException("根部门数据不满足 is_root=1 且 parent_id=0 不变量");
        }
    }

    private String resolveRootName(String rootDeptName) {
        if (rootDeptName == null || rootDeptName.isBlank()) {
            return DEFAULT_ROOT_NAME;
        }
        if (rootDeptName.length() > MAX_DEPT_NAME_LENGTH) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return rootDeptName;
    }
}
