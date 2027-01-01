package com.riccon.rbac.role.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.role.api.DeptDataScopeReferenceApi;
import com.riccon.rbac.role.domain.DeptDataScopeReferenceRepository;

/**
 * IF-ROLE-14 部门被角色自定义数据范围引用校验实现：只读事务统计未删除 role_data_scope_dept，不按角色启用状态过滤。
 */
@Service
public class DeptDataScopeReferenceService implements DeptDataScopeReferenceApi {

    private final DeptDataScopeReferenceRepository deptDataScopeReferenceRepository;

    public DeptDataScopeReferenceService(DeptDataScopeReferenceRepository deptDataScopeReferenceRepository) {
        this.deptDataScopeReferenceRepository = deptDataScopeReferenceRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsActiveReferenceByDeptId(long deptId) {
        if (deptId <= 0L) {
            return false;
        }
        return deptDataScopeReferenceRepository.countActiveReferencesByDeptId(deptId) > 0L;
    }
}
