package com.riccon.rbac.role.application.permission;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.riccon.rbac.role.api.PermissionCheckService;

/**
 * IF-ROLE-12 实时权限校验实现：复用权限实时求值服务，无权限或求值异常均默认拒绝，正常拒绝与异常默认拒绝均记录拒绝指标。
 */
@Service
public class PermissionCheckServiceImpl implements PermissionCheckService {

    private static final Logger LOGGER = LoggerFactory.getLogger(PermissionCheckServiceImpl.class);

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
        try {
            PermissionSnapshot snapshot = permissionEvaluationService.evaluate(userId);
            if (snapshot.allows(permissionCode)) {
                return true;
            }
            permissionDeniedMetrics.recordDenied();
            return false;
        } catch (RuntimeException exception) {
            LOGGER.error(
                    "权限实时求值异常，按默认拒绝处理 userId={} permissionCode={}",
                    userId,
                    permissionCode,
                    exception);
            permissionDeniedMetrics.recordDenied();
            return false;
        }
    }
}
