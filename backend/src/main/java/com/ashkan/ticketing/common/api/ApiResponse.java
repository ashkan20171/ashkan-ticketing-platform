package com.ashkan.ticketing.common.api;

public record ApiResponse<T>(T data, Meta meta, ApiError error) {
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(data, null, null);
    }

    public static <T> ApiResponse<T> success(T data, Meta meta) {
        return new ApiResponse<>(data, meta, null);
    }

    public static ApiResponse<Void> failure(String code, String message) {
        return new ApiResponse<>(null, null, new ApiError(code, message));
    }

    public record Meta(Integer page, Integer size, Long total) {}
    public record ApiError(String code, String message) {}
}
