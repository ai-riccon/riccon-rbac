package com.riccon.rbac.config.param.application;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.config.param.domain.Param;
import com.riccon.rbac.config.param.domain.ParamEnableStatus;
import com.riccon.rbac.config.param.domain.ParamError;
import com.riccon.rbac.config.param.domain.ParamRepository;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 参数查询应用服务：列表分页/详情与按编码读取参数值；全部读取直接查 MySQL 不使用缓存，
 * 状态变更与逻辑删除下一次读取即时反映。
 */
@Service
public class ParamQueryService {

    private final ParamRepository paramRepository;

    public ParamQueryService(ParamRepository paramRepository) {
        this.paramRepository = paramRepository;
    }

    /**
     * 参数列表分页查询：按名称/编码/状态精确筛选，创建时间与主键倒序稳定分页；只读事务。
     */
    @Transactional(readOnly = true)
    public ParamPageView listParams(
            String paramName, String paramCode, String enableStatusText, Integer pageNum, Integer pageSize) {
        String normalizedName = ParamRequestParser.normalizeParamName(paramName);
        String normalizedCode = ParamRequestParser.normalizeParamCode(paramCode);
        ParamEnableStatus status = ParamRequestParser.parseOptionalStatusFilter(enableStatusText);
        int[] paging = ParamRequestParser.parsePaging(pageNum, pageSize);
        long total = paramRepository.countActive(normalizedName, normalizedCode, status);
        if (total == 0L) {
            return new ParamPageView(0L, List.of());
        }
        List<ParamView> items = paramRepository
                .findActivePage(normalizedName, normalizedCode, status, paging[2], paging[1])
                .stream()
                .map(this::toView)
                .toList();
        return new ParamPageView(total, items);
    }

    /**
     * 查询参数详情，不存在或已逻辑删除时抛出 100004；只读事务。
     */
    @Transactional(readOnly = true)
    public ParamView getParamDetail(String paramIdText) {
        long paramId = ParamRequestParser.parseParamId(paramIdText);
        Param param = paramRepository.findActiveById(paramId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        return toView(param);
    }

    /**
     * 按参数编码读取参数值：启用返回参数值，停用返回 160013 且不返回值，不存在返回 100004；只读事务。
     */
    @Transactional(readOnly = true)
    public ParamValueView getParamByCode(String paramCode) {
        ParamRequestParser.validateCode(paramCode);
        Param param = paramRepository.findActiveByCode(paramCode)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        if (param.enableStatus() != ParamEnableStatus.ENABLED) {
            throw new ParamOperationException(ParamError.PARAM_DISABLED);
        }
        return new ParamValueView(param.paramCode(), param.paramName(), param.paramValue());
    }

    private ParamView toView(Param param) {
        return new ParamView(
                String.valueOf(param.id()),
                param.paramCode(),
                param.paramName(),
                param.paramValue(),
                param.enableStatus().label(),
                param.remark(),
                param.version());
    }
}
