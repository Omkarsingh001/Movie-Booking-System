package com.moviebooking.movie_booking_backend.exception;

import jakarta.websocket.OnClose;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

@RestController
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(ResourceNotFoundException ex){
        Map<String ,Object> body=new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status",404);
        body.put("error",ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex){
        Map<String , String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> fieldErrors.put(error.getField(), error.getDefaultMessage()));

                Map<String ,Object> body = new HashMap<>();
                body.put("timestamp",LocalDateTime.now());
                body.put("status",400);
                body.put("errors",fieldErrors);
                return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Map<String,Object>> handleConflict(ConflictException ex){
        return buildResponse(HttpStatus.CONFLICT,ex.getMessage());
    }
    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<Map<String,Object>> handleBadRequest(BadRequestException ex){
        return buildResponse(HttpStatus.BAD_REQUEST,ex.getMessage());
    }

    private ResponseEntity<Map<String,Object>> buildResponse(HttpStatus status,String message){
        Map<String, Object> body =new HashMap<>();
        body.put("timestamp",LocalDateTime.now());
        body.put("status",status.value());
        body.put("error",message);
        return ResponseEntity.status(status).body(body);
    }
}
