package com.classdesign.exception;

/** 查询的资源不存在，接口层统一转成 404。 */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
