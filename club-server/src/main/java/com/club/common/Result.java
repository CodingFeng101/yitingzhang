package com.club.common;

public record Result<T>(int code, String msg, T data) {
    public static <T> Result<T> ok(T data) {
        return new Result<>(200, "success", data);
    }

    public static Result<Void> error(int code, String msg) {
        return new Result<>(code, msg, null);
    }
}
