package com.riccon.rbac.role.application.permission;

import org.springframework.stereotype.Service;

import com.riccon.rbac.role.api.PermissionCheckService;

/**
 * IF-ROLE-12 实时权限校验实现：复用权限实时求值服务，无权限或求值异常均默认拒绝，正常拒绝记录拒绝指标。
 */
@Service
public class PermissionCheckServiceImpl implements PermissionCheckService {

    private final PermissionEvaluationService permissionEvaluationService;
    private final PermissionDeniedMetrics permissionDeniedMetrics;

    public PermissionCheckServiceImpl(
            PermissionEvaluationService permissionEvaluationService,
            PermissionDeniedMetrics permissionDeniedMetrics) {
        this.permissionEvaluationService = permissionEvaluationService;
        this.permissionDeniedMetrics = permissionDeniedMetrics;
    }

    @Override
    public boolean hasPermission(long userId, String permissionCode) {
        if (permissionCode == null || permissionCode.isBlank()) {
            permissionDeniedMetrics.recordDenied();
            return false;
        }
        PermissionSnapshot snapshot = permissionEvaluationService.evaluate(userId);
        if (snapshot.allows(permissionCode)) {
            return true;
        }
        permissionDeniedMetrics.recordDenied();
        return false;
    }
}
