package com.calderbridge.banking.onboarding.web;

import com.calderbridge.banking.accounts.BankingException;
import com.calderbridge.banking.onboarding.service.*;
import jakarta.validation.ConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

@RestControllerAdvice
public class BankExceptionHandler {

    @ExceptionHandler(CustomerNotFoundException.class)
    ResponseEntity<Map<String, Object>> customerNotFound(CustomerNotFoundException e) {
        return body(HttpStatus.NOT_FOUND, "CUSTOMER_NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(BranchNotFoundException.class)
    ResponseEntity<Map<String, Object>> branchNotFound(BranchNotFoundException e) {
        return body(HttpStatus.NOT_FOUND, "BRANCH_NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(BankingException.class)
    ResponseEntity<Map<String, Object>> banking(BankingException e) {
        return body(e.getStatus(), e.getCode(), e.getMessage());
    }

    @ExceptionHandler(ImportFormatException.class)
    ResponseEntity<Map<String, Object>> importFormat(ImportFormatException e) {
        return body(HttpStatus.BAD_REQUEST, "IMPORT_FORMAT_INVALID", e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, Object>> invalidBody(MethodArgumentNotValidException e) {
        Map<String, String> fields = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> fields.putIfAbsent(f.getField(),
                f.getDefaultMessage() == null ? "invalid" : f.getDefaultMessage()));
        return validation(fields);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    ResponseEntity<Map<String, Object>> invalidParams(HandlerMethodValidationException e) {
        Map<String, String> fields = new LinkedHashMap<>();
        e.getParameterValidationResults().forEach(r -> {
            String name = r.getMethodParameter().getParameterName();
            fields.putIfAbsent(name == null ? "parameter" : name,
                    r.getResolvableErrors().isEmpty() ? "invalid" : String.valueOf(r.getResolvableErrors().get(0).getDefaultMessage()));
        });
        return validation(fields);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<Map<String, Object>> constraint(ConstraintViolationException e) {
        Map<String, String> fields = new LinkedHashMap<>();
        e.getConstraintViolations().forEach(v -> fields.putIfAbsent(v.getPropertyPath().toString(), v.getMessage()));
        return validation(fields);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<Map<String, Object>> typeMismatch(MethodArgumentTypeMismatchException e) {
        return validation(Map.of(e.getName(), "invalid value"));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    ResponseEntity<Map<String, Object>> missingParam(MissingServletRequestParameterException e) {
        return validation(Map.of(e.getParameterName(), e.getParameterName() + " is required"));
    }

    /** Covers malformed JSON and invalid enum values (e.g. status "FROZEN"). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String, Object>> unreadable(HttpMessageNotReadableException e) {
        String field = "body";
        if (e.getCause() instanceof com.fasterxml.jackson.databind.exc.InvalidFormatException ife
                && !ife.getPath().isEmpty()) {
            field = ife.getPath().get(ife.getPath().size() - 1).getFieldName();
        }
        return validation(Map.of(field == null ? "body" : field, "invalid value"));
    }

    private ResponseEntity<Map<String, Object>> validation(Map<String, String> fields) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("error", "VALIDATION_FAILED");
        b.put("fields", fields);
        return ResponseEntity.badRequest().body(b);
    }

    private ResponseEntity<Map<String, Object>> body(HttpStatus s, String code, String msg) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("error", code);
        b.put("message", msg);
        return ResponseEntity.status(s).body(b);
    }
}
