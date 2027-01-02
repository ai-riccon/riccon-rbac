package com.riccon.rbac.config.param.interfaces;

import java.util.List;

/**
 * 参数分页响应（ParamPage）。
 */
public record ParamPageResponse(long total, List<ParamItemResponse> list) {
}
