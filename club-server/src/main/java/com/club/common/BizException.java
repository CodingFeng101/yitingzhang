package com.club.common;

public class BizException extends RuntimeException {
    private final int code;

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    public static BizException bad(String message) {
        return new BizException(400, message);
    }

    public static BizException forbidden() {
        return new BizException(403, "无权操作");
    }

    public static BizException missing(String name) {
        return new BizException(404, name + "不存在");
    }
}
