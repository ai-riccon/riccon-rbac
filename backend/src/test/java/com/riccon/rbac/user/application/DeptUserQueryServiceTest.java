package com.riccon.rbac.user.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.riccon.rbac.user.infra.DeptUserQueryMapper;

/**
 * IF-USER-11 部门归属用户校验实现单元测试：Mockito 隔离 Mapper，覆盖存在/不存在与非法部门标识边界。
 */
@ExtendWith(MockitoExtension.class)
class DeptUserQueryServiceTest {

    @Mock
    private DeptUserQueryMapper deptUserQueryMapper;

    private DeptUserQueryService service;

    @BeforeEach
    void setUp() {
        service = new DeptUserQueryService(deptUserQueryMapper);
    }

    @Test
    @Tag("AC-DEPT-01-07")
    void existsActiveUserByDeptIdReturnsTrueWhenMapperCountPositive() {
        when(deptUserQueryMapper.countActiveUsersByDeptId(5L)).thenReturn(2L);

        boolean exists = service.existsActiveUserByDeptId(5L);

        assertThat(exists).isTrue();
        verify(deptUserQueryMapper).countActiveUsersByDeptId(5L);
    }

    @Test
    @Tag("AC-DEPT-01-07")
    void existsActiveUserByDeptIdReturnsFalseWhenMapperCountZero() {
        when(deptUserQueryMapper.countActiveUsersByDeptId(10L)).thenReturn(0L);

        boolean exists = service.existsActiveUserByDeptId(10L);

        assertThat(exists).isFalse();
        verify(deptUserQueryMapper).countActiveUsersByDeptId(10L);
    }

    @Test
    @Tag("AC-DEPT-01-07")
    void existsActiveUserByDeptIdReturnsFalseForZeroDeptIdWithoutQuery() {
        boolean exists = service.existsActiveUserByDeptId(0L);

        assertThat(exists).isFalse();
        verifyNoInteractions(deptUserQueryMapper);
    }

    @Test
    @Tag("AC-DEPT-01-07")
    void existsActiveUserByDeptIdReturnsFalseForNegativeDeptIdWithoutQuery() {
        boolean exists = service.existsActiveUserByDeptId(-1L);

        assertThat(exists).isFalse();
        verifyNoInteractions(deptUserQueryMapper);
    }
}
