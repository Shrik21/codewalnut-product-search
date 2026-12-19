package com.codewalnut.searchhub.web;

import com.codewalnut.searchhub.search.SearchValidationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

  @ExceptionHandler(SearchValidationException.class)
  public ResponseEntity<ApiError> handleValidation(SearchValidationException exception) {
    ApiError body =
        new ApiError(
            HttpStatus.BAD_REQUEST.value(),
            "Bad Request",
            exception.getMessage(),
            exception.getErrors());
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
  }
}
