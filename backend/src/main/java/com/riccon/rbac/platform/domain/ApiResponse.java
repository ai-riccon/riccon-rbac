package com.riccon.rbac.platform.domain;

/**
 * 统一响应信封：code、message、data、traceId。
 *
 * @param <T> 业务数据类型
 */
public record ApiResponse<T>(int code, String message, T data, String traceId) {

    /**
     * 构造成功响应信封，业务码固定为 0 且 data 为业务载荷。
     */
    public static <T> ApiResponse<T> success(T data, String traceId) {
        return new ApiResponse<>(ApiErrorCode.OK.getCode(), ApiErrorCode.OK.getMessage(), data, traceId);
    }

    /**
     * 构造失败响应信封，data 固定为 null。
     */
    public static <T> ApiResponse<T> error(ApiErrorCode errorCode, String message, String traceId) {
        return new ApiResponse<>(errorCode.getCode(), message, null, traceId);
    }
}
