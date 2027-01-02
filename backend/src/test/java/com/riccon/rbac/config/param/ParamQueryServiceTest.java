package com.riccon.rbac.config.param;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.riccon.rbac.config.param.application.ParamOperationException;
import com.riccon.rbac.config.param.application.ParamPageView;
import com.riccon.rbac.config.param.application.ParamQueryService;
import com.riccon.rbac.config.param.application.ParamValueView;
import com.riccon.rbac.config.param.application.ParamView;
import com.riccon.rbac.config.param.domain.Param;
import com.riccon.rbac.config.param.domain.ParamEnableStatus;
import com.riccon.rbac.config.param.domain.ParamError;
import com.riccon.rbac.config.param.domain.ParamRepository;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 参数查询应用服务单元测试：列表精确筛选与分页、详情未找到、按编码读取启用/停用/不存在结果。
 */
@ExtendWith(MockitoExtension.class)
class ParamQueryServiceTest {

    private static final LocalDateTime BASE_TIME = LocalDateTime.of(2027, 1, 2, 10, 0);

    @Mock
    private ParamRepository paramRepository;

    private ParamQueryService service;

    @BeforeEach
    void setUp() {
        service = new ParamQueryService(paramRepository);
    }

    @Test
    @Tag("AC-CONFIG-02-01")
    void listParamsAppliesExactFiltersPagingAndReturnsFields() {
        when(paramRepository.countActive("上传限制", "sys.upload.limit", ParamEnableStatus.ENABLED)).thenReturn(1L);
        when(paramRepository.findActivePage("上传限制", "sys.upload.limit", ParamEnableStatus.ENABLED, 0, 20))
                .thenReturn(List.of(param(12L, "sys.upload.limit", "上传限制", "10",
                        ParamEnableStatus.ENABLED, "备注", 0)));

        ParamPageView page = service.listParams("上传限制", "sys.upload.limit", "ENABLED", 1, 20);

        assertThat(page.total()).isEqualTo(1);
        assertThat(page.list()).singleElement().satisfies(item -> {
            assertThat(item.paramId()).isEqualTo("12");
            assertThat(item.paramCode()).isEqualTo("sys.upload.limit");
            assertThat(item.paramName()).isEqualTo("上传限制");
            assertThat(item.paramValue()).isEqualTo("10");
            assertThat(item.enableStatus()).isEqualTo("ENABLED");
            assertThat(item.remark()).isEqualTo("备注");
            assertThat(item.version()).isZero();
        });
        verify(paramRepository).findActivePage("上传限制", "sys.upload.limit", ParamEnableStatus.ENABLED, 0, 20);
    }

    @Test
    @Tag("AC-CONFIG-02-10")
    void listParamsReturnsEmptyPageWithoutQueryWhenTotalZero() {
        when(paramRepository.countActive(null, "not_exist_param", null)).thenReturn(0L);

        ParamPageView page = service.listParams(null, "not_exist_param", null, 1, 20);

        assertThat(page.total()).isZero();
        assertThat(page.list()).isEmpty();
        verify(paramRepository, never()).findActivePage(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyInt());
    }

    @Test
    @Tag("AC-CONFIG-02-10")
    void getParamDetailReturnsFieldsAndRejectsMissingWith100004() {
        when(paramRepository.findActiveById(12L)).thenReturn(Optional.of(
                param(12L, "sys.upload.limit", "上传限制", "10", ParamEnableStatus.ENABLED, "备注", 2)));

        ParamView view = service.getParamDetail("12");

        assertThat(view.paramId()).isEqualTo("12");
        assertThat(view.paramCode()).isEqualTo("sys.upload.limit");
        assertThat(view.paramValue()).isEqualTo("10");
        assertThat(view.version()).isEqualTo(2);
        when(paramRepository.findActiveById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getParamDetail("99"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_NOT_FOUND);
    }

    @Test
    @Tag("AC-CONFIG-02-06")
    void getParamByCodeReturnsValueWhenEnabled() {
        when(paramRepository.findActiveByCode("sys.upload.limit")).thenReturn(Optional.of(
                param(12L, "sys.upload.limit", "上传限制", "10", ParamEnableStatus.ENABLED, "", 0)));

        ParamValueView view = service.getParamByCode("sys.upload.limit");

        assertThat(view.paramCode()).isEqualTo("sys.upload.limit");
        assertThat(view.paramName()).isEqualTo("上传限制");
        assertThat(view.paramValue()).isEqualTo("10");
    }

    @Test
    @Tag("AC-CONFIG-02-05")
    void getParamByCodeReturns160013WhenDisabledWithoutValue() {
        when(paramRepository.findActiveByCode("sys.upload.limit")).thenReturn(Optional.of(
                param(12L, "sys.upload.limit", "上传限制", "secret-10", ParamEnableStatus.DISABLED, "", 1)));

        assertThatThrownBy(() -> service.getParamByCode("sys.upload.limit"))
                .isInstanceOf(ParamOperationException.class)
                .satisfies(ex -> {
                    ParamOperationException operation = (ParamOperationException) ex;
                    assertThat(operation.getError()).isEqualTo(ParamError.PARAM_DISABLED);
                    assertThat(operation.getCode()).isEqualTo(160013);
                    assertThat(operation.getHttpStatus()).isEqualTo(409);
                    assertThat(operation.getMessage()).isEqualTo("参数已停用");
                    assertThat(operation.getMessage()).doesNotContain("secret-10");
                });
    }

    @Test
    @Tag("AC-CONFIG-02-07")
    void getParamByCodeReturns100004WhenMissing() {
        when(paramRepository.findActiveByCode("sys.unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getParamByCode("sys.unknown"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_NOT_FOUND);
    }

    @Test
    @Tag("AC-CONFIG-02-01")
    void listParamsRejectsInvalidPaging() {
        assertThatThrownBy(() -> service.listParams(null, null, null, 1, 201))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
    }

    private Param param(long id, String code, String name, String value,
            ParamEnableStatus status, String remark, int version) {
        return new Param(id, code, name, value, status, remark, version, BASE_TIME);
    }
}
