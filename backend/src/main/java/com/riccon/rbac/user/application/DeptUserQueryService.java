package com.riccon.rbac.user.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.user.api.DeptUserQueryApi;
import com.riccon.rbac.user.infra.DeptUserQueryMapper;

/**
 * IF-USER-11 部门归属用户校验实现：只读事务统计 user_account 未删除归属用户，停用未删除用户仍计归属。
 */
@Service
public class DeptUserQueryService implements DeptUserQueryApi {

    private final DeptUserQueryMapper deptUserQueryMapper;

    public DeptUserQueryService(DeptUserQueryMapper deptUserQueryMapper) {
        this.deptUserQueryMapper = deptUserQueryMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsActiveUserByDeptId(long deptId) {
        if (deptId <= 0L) {
            return false;
        }
        return deptUserQueryMapper.countActiveUsersByDeptId(deptId) > 0L;
    }
}
