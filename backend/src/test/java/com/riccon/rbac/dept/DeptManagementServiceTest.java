package com.riccon.rbac.dept;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.dept.application.DeptAuditLogger;
import com.riccon.rbac.dept.application.DeptIdVersionView;
import com.riccon.rbac.dept.application.DeptManagementService;
import com.riccon.rbac.dept.application.DeptOperationException;
import com.riccon.rbac.dept.domain.DeptNode;
import com.riccon.rbac.dept.domain.DeptNodeRepository;
import com.riccon.rbac.platform.application.IdempotencyResult;
import com.riccon.rbac.platform.application.IdempotencyService;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.role.api.DeptDataScopeReferenceApi;
import com.riccon.rbac.user.api.DeptUserQueryApi;

/**
 * 部门管理应用服务编排单元测试：参数/规则失败审计、幂等执行委托、乐观锁冲突与根部门保护。
 */
@ExtendWith(MockitoExtension.class)
class DeptManagementServiceTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2027-01-01T02:00:00Z");
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final LocalDateTime BASE_TIME = LocalDateTime.ofInstant(FIXED_INSTANT, ZONE);
    private static final AuthContext OPERATOR = new AuthContext(9L, "admin", "管理员", 1L, "digest");

    @Mock
    private DeptNodeRepository deptNodeRepository;

    @Mock
    private IdempotencyService idempotencyService;

    @Mock
    private DeptAuditLogger auditLogger;

    @Mock
    private DeptUserQueryApi deptUserQueryApi;

    @Mock
    private DeptDataScopeReferenceApi deptDataScopeReferenceApi;

    private DeptManagementService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(FIXED_INSTANT, ZONE);
        service = new DeptManagementService(
                deptNodeRepository, deptUserQueryApi, deptDataScopeReferenceApi, idempotencyService, auditLogger, clock);
        stubIdempotencyExecution();
    }

    @Test
    @Tag("AC-DEPT-01-03")
    void createDeptWithMissingParentThrowsDomainErrorAndRecordsFailureAudit() {
        when(deptNodeRepository.findAllActiveForUpdate()).thenReturn(List.of(rootNode()));

        assertThatThrownBy(() -> service.createDept(
                OPERATOR, "127.0.0.1", "999", "部门X", 1, "", "IDEM-UNIT-001"))
                .isInstanceOf(DeptOperationException.class)
                .extracting(ex -> ((DeptOperationException) ex).getCode())
                .isEqualTo(150002);

        verify(deptNodeRepository, never()).insert(any());
        ArgumentCaptor<String> reason = ArgumentCaptor.forClass(String.class);
        verify(auditLogger).recordFailure(
                eq(OPERATOR), eq("127.0.0.1"), eq(AuditConstants.OPERATION_CREATE), eq(""), eq("部门X"),
                reason.capture());
        assertThat(reason.getValue()).contains("上级部门不存在");
    }

    @Test
    @Tag("AC-DEPT-01-02")
    void createDeptPersistsNodeAndRecordsSuccessAudit() {
        when(deptNodeRepository.findAllActiveForUpdate()).thenReturn(List.of(rootNode()));
        when(deptNodeRepository.insert(any(DeptNode.class))).thenReturn(42L);
        when(auditLogger.snapshot(any(DeptNode.class))).thenReturn(Map.of("deptName", "新部门"));

        IdempotencyResult<DeptIdVersionView> result = service.createDept(
                OPERATOR, "127.0.0.1", "1", "新部门", 2, "备注", "IDEM-UNIT-002");

        assertThat(result.replay()).isFalse();
        assertThat(result.data().deptId()).isEqualTo("42");
        assertThat(result.data().version()).isZero();
        ArgumentCaptor<DeptNode> captor = ArgumentCaptor.forClass(DeptNode.class);
        verify(deptNodeRepository).insert(captor.capture());
        DeptNode inserted = captor.getValue();
        assertThat(inserted.parentId()).isEqualTo(1L);
        assertThat(inserted.deptName()).isEqualTo("新部门");
        assertThat(inserted.displayOrder()).isEqualTo(2);
        assertThat(inserted.remark()).isEqualTo("备注");
        assertThat(inserted.root()).isFalse();
        assertThat(inserted.version()).isZero();
        assertThat(inserted.createTime()).isEqualTo(BASE_TIME.truncatedTo(ChronoUnit.MILLIS));
        verify(auditLogger).recordSuccess(
                eq(OPERATOR), eq("127.0.0.1"), eq(AuditConstants.OPERATION_CREATE), eq(42L),
                eq("新部门"), any(), any());
    }

    @Test
    @Tag("AC-DEPT-01-04")
    void updateDeptStaleVersionThrowsConflictAndRecordsFailureAudit() {
        DeptNode deptA = new DeptNode(5L, 1L, "部门A", 1, "", false, 0, BASE_TIME);
        when(deptNodeRepository.findAllActiveForUpdate()).thenReturn(List.of(rootNode(), deptA));
        when(deptNodeRepository.updateInfo(eq(5L), eq(1), eq(1L), eq("部门A"), eq(2), eq(""), any(LocalDateTime.class)))
                .thenReturn(false);

        assertThatThrownBy(() -> service.updateDept(
                OPERATOR, "127.0.0.1", "5", "1", "部门A", 2, "", 1, "IDEM-UNIT-003"))
                .isInstanceOf(BusinessException.class)
                .satisfies(exception -> assertThat(((BusinessException) exception).getErrorCode())
                        .isEqualTo(ApiErrorCode.COMMON_CONFLICT));

        verify(deptNodeRepository, never()).insert(any());
        verify(auditLogger, never()).recordSuccess(any(), anyString(), any(Integer.class), anyLong(), anyString(), any(), any());
        ArgumentCaptor<String> reason = ArgumentCaptor.forClass(String.class);
        verify(auditLogger).recordFailure(
                eq(OPERATOR), eq("127.0.0.1"), eq(AuditConstants.OPERATION_UPDATE), eq("5"), eq("部门A"),
                reason.capture());
        assertThat(reason.getValue()).contains("资源状态冲突");
    }

    @Test
    @Tag("AC-DEPT-01-09")
    void deleteRootDeptThrowsDomainErrorAndNeverDeletes() {
        when(deptNodeRepository.findAllActiveForUpdate()).thenReturn(List.of(rootNode()));

        assertThatThrownBy(() -> service.deleteDept(
                OPERATOR, "127.0.0.1", "1", "0", "IDEM-UNIT-004"))
                .isInstanceOf(DeptOperationException.class)
                .extracting(ex -> ((DeptOperationException) ex).getCode())
                .isEqualTo(150004);

        verify(deptNodeRepository, never()).logicalDelete(anyLong(), any(Integer.class), any());
        verify(auditLogger).recordFailure(
                eq(OPERATOR), eq("127.0.0.1"), eq(AuditConstants.OPERATION_DELETE), eq("1"), eq("根部门"),
                anyString());
    }

    @Test
    @Tag("AC-DEPT-01-07")
    void deleteDeptWithActiveUsersThrows150007AndRecordsFailureWithoutDelete() {
        DeptNode deptD = new DeptNode(5L, 1L, "部门D", 1, "", false, 0, BASE_TIME);
        when(deptNodeRepository.findAllActiveForUpdate()).thenReturn(List.of(rootNode(), deptD));
        when(deptUserQueryApi.existsActiveUserByDeptId(5L)).thenReturn(true);

        assertThatThrownBy(() -> service.deleteDept(
                OPERATOR, "127.0.0.1", "5", "0", "IDEM-UNIT-DEL-001"))
                .isInstanceOf(DeptOperationException.class)
                .extracting(ex -> ((DeptOperationException) ex).getCode())
                .isEqualTo(150007);

        verify(deptNodeRepository, never()).logicalDelete(anyLong(), any(Integer.class), any());
        verifyNoInteractions(deptDataScopeReferenceApi);
        ArgumentCaptor<String> reason = ArgumentCaptor.forClass(String.class);
        verify(auditLogger).recordFailure(
                eq(OPERATOR), eq("127.0.0.1"), eq(AuditConstants.OPERATION_DELETE), eq("5"), eq("部门D"),
                reason.capture());
        assertThat(reason.getValue()).contains("存在关联用户");
    }

    @Test
    @Tag("AC-DEPT-01-07")
    void deleteDeptReferencedByRoleDataScopeThrows150008AndRecordsFailureWithoutDelete() {
        DeptNode deptE = new DeptNode(6L, 1L, "部门E", 2, "", false, 0, BASE_TIME);
        when(deptNodeRepository.findAllActiveForUpdate()).thenReturn(List.of(rootNode(), deptE));
        when(deptUserQueryApi.existsActiveUserByDeptId(6L)).thenReturn(false);
        when(deptDataScopeReferenceApi.existsActiveReferenceByDeptId(6L)).thenReturn(true);

        assertThatThrownBy(() -> service.deleteDept(
                OPERATOR, "127.0.0.1", "6", "0", "IDEM-UNIT-DEL-002"))
                .isInstanceOf(DeptOperationException.class)
                .extracting(ex -> ((DeptOperationException) ex).getCode())
                .isEqualTo(150008);

        verify(deptNodeRepository, never()).logicalDelete(anyLong(), any(Integer.class), any());
        ArgumentCaptor<String> reason = ArgumentCaptor.forClass(String.class);
        verify(auditLogger).recordFailure(
                eq(OPERATOR), eq("127.0.0.1"), eq(AuditConstants.OPERATION_DELETE), eq("6"), eq("部门E"),
                reason.capture());
        assertThat(reason.getValue()).contains("被角色数据范围引用");
    }

    @Test
    @Tag("AC-DEPT-01-07")
    void deleteDeptWithChildrenStillThrows150006BeforeReferenceChecks() {
        DeptNode deptA = new DeptNode(7L, 1L, "部门A", 1, "", false, 0, BASE_TIME);
        DeptNode childB = new DeptNode(8L, 7L, "部门B", 1, "", false, 0, BASE_TIME);
        when(deptNodeRepository.findAllActiveForUpdate()).thenReturn(List.of(rootNode(), deptA, childB));

        assertThatThrownBy(() -> service.deleteDept(
                OPERATOR, "127.0.0.1", "7", "0", "IDEM-UNIT-DEL-003"))
                .isInstanceOf(DeptOperationException.class)
                .extracting(ex -> ((DeptOperationException) ex).getCode())
                .isEqualTo(150006);

        verifyNoInteractions(deptUserQueryApi, deptDataScopeReferenceApi);
        verify(deptNodeRepository, never()).logicalDelete(anyLong(), any(Integer.class), any());
    }

    @Test
    @Tag("AC-DEPT-01-03")
    void createDeptDuplicateKeyRaceMapsToDuplicateNameAndRecordsFailure() {
        when(deptNodeRepository.findAllActiveForUpdate()).thenReturn(List.of(rootNode()));
        when(deptNodeRepository.insert(any(DeptNode.class)))
                .thenThrow(new org.springframework.dao.DuplicateKeyException("duplicate sibling"));

        assertThatThrownBy(() -> service.createDept(
                OPERATOR, "127.0.0.1", "1", "部门A", 1, "", "IDEM-UNIT-005"))
                .isInstanceOf(DeptOperationException.class)
                .extracting(ex -> ((DeptOperationException) ex).getCode())
                .isEqualTo(150001);

        ArgumentCaptor<String> reason = ArgumentCaptor.forClass(String.class);
        verify(auditLogger).recordFailure(
                eq(OPERATOR), eq("127.0.0.1"), eq(AuditConstants.OPERATION_CREATE), eq(""), eq("部门A"),
                reason.capture());
        assertThat(reason.getValue()).contains("同级部门名称已存在");
    }

    @Test
    @Tag("AC-DEPT-01-03")
    void createDeptInvalidParametersThrowInvalidParamBeforeIdempotencyAndRecordFailure() {
        assertThatThrownBy(() -> service.createDept(
                OPERATOR, "127.0.0.1", "abc", "部门A", 1, "", "IDEM-UNIT-006"))
                .isInstanceOf(BusinessException.class)
                .satisfies(exception -> assertThat(((BusinessException) exception).getErrorCode())
                        .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM));

        verify(idempotencyService, never()).execute(anyString(), anyString(), anyLong(), any(), any(), any());
        verify(deptNodeRepository, never()).insert(any());
        verify(auditLogger).recordFailure(
                eq(OPERATOR), eq("127.0.0.1"), eq(AuditConstants.OPERATION_CREATE), eq(""), eq("部门A"),
                anyString());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void stubIdempotencyExecution() {
        lenient().when(idempotencyService.execute(anyString(), anyString(), anyLong(), any(), any(), any()))
                .thenAnswer(invocation -> {
                    Supplier<?> action = invocation.getArgument(5);
                    return new IdempotencyResult<>(action.get(), false);
                });
    }

    private DeptNode rootNode() {
        return new DeptNode(1L, 0L, "根部门", 1, "", true, 0, BASE_TIME);
    }
}
