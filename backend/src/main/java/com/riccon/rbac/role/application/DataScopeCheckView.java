package com.riccon.rbac.role.application;

/**
 * 数据范围判定结果出参视图。
 *
 * @param allowed 允许返回 true，拒绝返回 false
 */
public record DataScopeCheckView(boolean allowed) {
}
