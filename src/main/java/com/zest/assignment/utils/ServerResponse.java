package com.zest.assignment.utils;

import com.zest.assignment.apis.response.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;

public class ServerResponse<T> {

    public static <T> ResponseEntity<T> successResponse(T entity) {
        return new ResponseEntity<>(entity, HttpStatus.OK);
    }

    public static ResponseEntity<ErrorResponse> errorResponse(String msg, int statusCode, HttpStatus status) {
        ErrorResponse error = ErrorResponse.builder()
                .statusCode(statusCode)
                .message(msg)
                .timestamp(LocalDateTime.now())
                .build();
        return new ResponseEntity<>(error, status);
    }
}
