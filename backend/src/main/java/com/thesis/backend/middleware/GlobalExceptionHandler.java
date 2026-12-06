package com.thesis.backend.middleware;

import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.thesis.backend.shared.controller.BaseController;

@RestControllerAdvice 
public class GlobalExceptionHandler extends BaseController {
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleAllExceptions(Exception ex) {
        return handleException(ex);
    }
}
