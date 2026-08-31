package com.zest.assignment.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.FORBIDDEN)
public class TokenRefreshException extends BaseException {
    public TokenRefreshException(String token, String message) {
        super(HttpStatus.FORBIDDEN, String.format("Failed for [%s]: %s", token, message));
    }
}
