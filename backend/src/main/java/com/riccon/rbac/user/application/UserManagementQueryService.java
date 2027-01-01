package com.riccon.rbac.user.application;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.dept.api.DeptQueryApi;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.role.api.DataScopeApi;
import com.riccon.rbac.role.api.EffectiveDataScopeInfo;
import com.riccon.rbac.role.api.PermissionCheckService;
import com.riccon.rbac.user.domain.UserAccount;
import com.riccon.rbac.user.domain.UserAccountRepository;
import com.riccon.rbac.user.domain.UserEnableStatus;
import com.riccon.rbac.user.domain.UserQueryCriteria;

/**
 * 用户查询应用服务：权限与数据范围校验、部门子树筛选、包含筛选分批扫描与默认脱敏装配。
 */
@Service
public class UserManagementQueryService {

    private static final String PERMISSION_LIST = "sys:user:list";

    private final UserAccountRepository userAccountRepository;
    private final DataScopeApi dataScopeApi;
    private final DeptQueryApi deptQueryApi;
    private final PermissionCheckService permissionCheckService;
    private final UserResponseAssembler assembler;
    private final UserAuditLogger auditLogger;

    public UserManagementQueryService(
            UserAccountRepository userAccountRepository,
            DataScopeApi dataScopeApi,
            DeptQueryApi deptQueryApi,
            PermissionCheckService permissionCheckService,
            UserResponseAssembler assembler,
            UserAuditLogger auditLogger) {
        this.userAccountRepository = userAccountRepository;
        this.dataScopeApi = dataScopeApi;
        this.deptQueryApi = deptQueryApi;
        this.permissionCheckService = permissionCheckService;
        this.assembler = assembler;
        this.auditLogger = auditLogger;
    }

    @Transactional(readOnly = true)
    public UserPageView listUsers(
            AuthContext operator,
            String sourceIp,
            String loginAccount,
            String realName,
            String deptIdText,
            String enableStatusText,
            String pageNumText,
            String pageSizeText) {
        if (!permissionCheckService.hasPermission(operator.userId(), PERMISSION_LIST)) {
            auditLogger.recordFailure(
                    operator, sourceIp, AuditConstants.OPERATION_VIEW_FULL_INFO, "", "", "无操作权限");
            throw new BusinessException(ApiErrorCode.COMMON_FORBIDDEN);
        }
        String loginFilter = UserRequestParser.normalizeFilter(loginAccount, 64);
        String realNameFilter = UserRequestParser.normalizeFilter(realName, 64);
        Long deptFilterId = UserRequestParser.parseOptionalDeptFilter(deptIdText);
        UserEnableStatus statusFilter = UserRequestParser.parseOptionalStatusFilter(enableStatusText);
        int[] paging = UserRequestParser.parsePaging(pageNumText, pageSizeText);
        List<Long> deptFilterIds = null;
        if (deptFilterId != null) {
            deptFilterIds = deptQueryApi.listSelfAndDescendantIds(deptFilterId);
            if (deptFilterIds == null || deptFilterIds.isEmpty()) {
                return new UserPageView(0L, List.of());
            }
        }
        EffectiveDataScopeInfo scope = dataScopeApi.resolveDataScope(operator.userId());
        List<Long> allowedDeptIds;
        boolean includeSelfAllowed;
        if (scope.all()) {
            allowedDeptIds = deptFilterIds == null ? null : deptFilterIds;
            includeSelfAllowed = false;
        } else {
            if (scope.deptIds().isEmpty() && !scope.includeSelf()) {
                return new UserPageView(0L, List.of());
            }
            allowedDeptIds = intersect(scope.deptIds(), deptFilterIds);
            includeSelfAllowed = scope.includeSelf()
                    && (deptFilterIds == null || deptFilterIds.contains(operator.deptId()));
        }
        UserQueryCriteria criteria = new UserQueryCriteria(
                loginFilter,
                realNameFilter,
                statusFilter,
                allowedDeptIds,
                includeSelfAllowed,
                operator.userId(),
                paging[2],
                paging[1]);
        if (criteria.impossible()) {
            return new UserPageView(0L, List.of());
        }
        long total;
        List<UserAccount> accounts;
        if (criteria.hasContainsFilter()) {
            List<UserAccount> matched = userAccountRepository.scanActiveForContains(criteria);
            total = matched.size();
            int from = Math.min(criteria.offset(), matched.size());
            int to = Math.min(from + criteria.limit(), matched.size());
            accounts = matched.subList(from, to);
        } else {
            total = userAccountRepository.countActive(criteria);
            accounts = userAccountRepository.findActivePage(criteria);
        }
        return new UserPageView(total, assembler.assembleList(accounts));
    }

    @Transactional(readOnly = true)
    public UserItemView getUserDetail(AuthContext operator, String sourceIp, String userIdText) {
        long userId = UserRequestParser.parseUserId(userIdText);
        if (!permissionCheckService.hasPermission(operator.userId(), PERMISSION_LIST)) {
            auditLogger.recordFailure(
                    operator, sourceIp, AuditConstants.OPERATION_VIEW_FULL_INFO,
                    String.valueOf(userId), "", "无操作权限");
            throw new BusinessException(ApiErrorCode.COMMON_FORBIDDEN);
        }
        UserAccount account = userAccountRepository.findActiveById(userId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        if (!dataScopeApi.allows(operator.userId(), account.deptId(), account.id())) {
            auditLogger.recordFailure(
                    operator, sourceIp, AuditConstants.OPERATION_VIEW_FULL_INFO,
                    String.valueOf(userId), auditLogger.targetName(account), "无操作权限");
            throw new BusinessException(ApiErrorCode.COMMON_FORBIDDEN);
        }
        return assembler.assembleOne(account);
    }

    private List<Long> intersect(List<Long> scopeDeptIds, List<Long> deptFilterIds) {
        if (scopeDeptIds == null) {
            return null;
        }
        if (deptFilterIds == null) {
            return scopeDeptIds;
        }
        Set<Long> filter = new LinkedHashSet<>(deptFilterIds);
        List<Long> intersection = new ArrayList<>();
        for (Long deptId : scopeDeptIds) {
            if (filter.contains(deptId)) {
                intersection.add(deptId);
            }
        }
        return intersection;
    }
}
