package com.riccon.rbac.config.param.application;

import java.util.List;

/**
 * 参数分页应用视图：总数与当前页参数列表。
 */
public record ParamPageView(long total, List<ParamView> list) {
}
