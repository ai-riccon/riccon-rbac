package com.riccon.rbac.dept.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.dept.api.DeptRootApi;
import com.riccon.rbac.dept.api.DeptRootInfo;
import com.riccon.rbac.dept.domain.DeptNode;
import com.riccon.rbac.dept.domain.DeptNodeRepository;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * IF-DEPT-06 根部门初始化确保实现：存在未删除根部门时校验并返回，不存在时创建唯一根部门。
 */
@Service
public class DeptRootService implements DeptRootApi {

    private static final String DEFAULT_ROOT_NAME = "根部门";
    private static final int MAX_DEPT_NAME_LENGTH = 64;

    private final DeptNodeRepository deptNodeRepository;
    private final Clock clock;

    public DeptRootService(DeptNodeRepository deptNodeRepository, Clock clock) {
        this.deptNodeRepository = deptNodeRepository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public DeptRootInfo ensureRootDepartment(String rootDeptName) {
        String name = resolveRootName(rootDeptName);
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
