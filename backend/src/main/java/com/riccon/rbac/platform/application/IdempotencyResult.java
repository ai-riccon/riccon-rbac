package com.riccon.rbac.platform.application;

/**
 * 幂等执行结果。
 *
 * @param data 业务响应数据
 * @param replay 是否为重放首次响应
 * @param <T> 响应数据类型
 */
public record IdempotencyResult<T>(T data, boolean replay) {
}
