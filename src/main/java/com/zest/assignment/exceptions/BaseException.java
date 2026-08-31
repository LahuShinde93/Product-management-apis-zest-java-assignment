package com.zest.assignment.exceptions;

import org.springframework.http.HttpStatus;

public class BaseException extends RuntimeException {

    protected int statusCode = HttpStatus.BAD_REQUEST.value();
    protected HttpStatus httpStatus = HttpStatus.BAD_REQUEST;

    public BaseException(String message) {
        super(message);
    }

    public BaseException(HttpStatus httpStatus, String message) {
        super(message);
        this.httpStatus = httpStatus;
        this.statusCode = httpStatus.value();
    }

    public BaseException(int statusCode, HttpStatus httpStatus, String message) {
        super(message);
        this.statusCode = statusCode;
        this.httpStatus = httpStatus;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
