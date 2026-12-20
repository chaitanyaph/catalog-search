package com.codewalnut.catalog.web;

import com.codewalnut.catalog.search.InvalidSearchException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(InvalidSearchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError badSearch(InvalidSearchException e) {
        return new ApiError(400, e.getMessage());
    }
}
