package com.kuet.kuet_connect.exception;

import com.kuet.kuet_connect.controller.JobApplicationController;
import com.kuet.kuet_connect.controller.JobApplicationRestController;
import com.kuet.kuet_connect.controller.JobRestController;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@ControllerAdvice(assignableTypes = {
        JobRestController.class,
        JobApplicationRestController.class,
        JobApplicationController.class
})
public class JobExceptionHandler {

    @ExceptionHandler(AccessDeniedException.class)
    public Object handleAccessDenied(AccessDeniedException ex, HttpServletRequest request, Model model) {
        if (isApiRequest(request)) {
            return buildJsonError(HttpStatus.FORBIDDEN, "Forbidden", ex.getMessage());
        }
        model.addAttribute("errorMessage", ex.getMessage());
        return "error/access-denied";
    }

    @ExceptionHandler(DuplicateApplicationException.class)
    public Object handleDuplicateApplication(DuplicateApplicationException ex, HttpServletRequest request, Model model) {
        if (isApiRequest(request)) {
            return buildJsonError(HttpStatus.CONFLICT, "Conflict", ex.getMessage());
        }
        model.addAttribute("errorMessage", ex.getMessage());
        return "error/access-denied";
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Object handleMaxUploadSize(MaxUploadSizeExceededException ex, HttpServletRequest request, Model model) {
        String message = "Resume file size must not exceed 2 MB.";
        if (isApiRequest(request)) {
            return buildJsonError(HttpStatus.BAD_REQUEST, "Bad Request", message);
        }
        model.addAttribute("errorMessage", message);
        return "error/access-denied";
    }

    private boolean isApiRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri != null && uri.startsWith("/api/");
    }

    private ResponseEntity<Map<String, Object>> buildJsonError(HttpStatus status, String error, String message) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", status.value());
        body.put("error", error);
        body.put("message", message);
        return new ResponseEntity<>(body, status);
    }
}
