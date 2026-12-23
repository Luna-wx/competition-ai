package com.ithua.ai.exception;

import lombok.Getter;

/**
 * 业务异常：由业务规则校验主动抛出
 *
 * @author wx
 */
@Getter
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(String message) {
        super(message);
        this.code = 400;
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }
}
