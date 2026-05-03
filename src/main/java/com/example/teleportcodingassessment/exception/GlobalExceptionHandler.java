package com.example.teleportcodingassessment.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationExceptions(
            MethodArgumentNotValidException ex) {
        Map<String, Object> response = new HashMap<>();
        Map<String, String> errors = new HashMap<>();

        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            // Convert field name to snake_case for consistency
            String snakeCaseFieldName = toSnakeCase(fieldName);
            errors.put(snakeCaseFieldName, errorMessage);
        });

        response.put("error", "Validation failed");
        response.put("details", errors);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex) {
        Map<String, Object> response = new HashMap<>();

        String message = "Invalid request body";

        if (ex.getMessage() != null) {
            String fullMessage = ex.getMessage();

            // Handle null values for primitive types
            if (fullMessage.contains("Cannot map `null` into type") ||
                fullMessage.contains("FAIL_ON_NULL_FOR_PRIMITIVES")) {

                // Try to extract field name from the path
                String fieldName = extractFieldNameFromPath(fullMessage);
                if (fieldName != null) {
                    message = String.format("Field '%s' cannot be null", toSnakeCase(fieldName));
                } else {
                    message = "One or more required fields cannot be null";
                }
            }
            // Handle type mismatch errors
            else if (fullMessage.contains("Cannot deserialize value of type")) {
                // Extract field info for better error messages
                if (fullMessage.contains("from String")) {
                    message = "Invalid data type: expected number but received text";
                } else {
                    message = fullMessage.substring(fullMessage.indexOf("JSON parse error"));
                    if (message.length() > 200) {
                        message = message.substring(0, 200) + "...";
                    }
                }
            }
            // Generic JSON parse errors
            else if (fullMessage.contains("JSON parse error")) {
                message = fullMessage.substring(fullMessage.indexOf("JSON parse error"));
                if (message.length() > 200) {
                    message = message.substring(0, 200) + "...";
                }
            }
        }

        response.put("error", "Invalid request");
        response.put("details", message);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex) {
        Map<String, Object> response = new HashMap<>();
        response.put("error", "Invalid input type");
        response.put("details", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(
            IllegalArgumentException ex) {
        Map<String, Object> response = new HashMap<>();
        response.put("error", "Invalid argument");
        response.put("details", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneralException(Exception ex) {
        Map<String, Object> response = new HashMap<>();

        // Check if it's actually a JSON parse error that wasn't caught earlier
        if (ex.getCause() instanceof HttpMessageNotReadableException) {
            return handleHttpMessageNotReadable((HttpMessageNotReadableException) ex.getCause());
        }

        response.put("error", "Internal server error");
        response.put("details", ex.getMessage());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    /**
     * Converts camelCase or nested camelCase (e.g., truck.maxWeightLbs) to snake_case (truck.max_weight_lbs)
     */
    private String toSnakeCase(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }

        // Handle nested paths by converting each part separately
        if (input.contains(".")) {
            String[] parts = input.split("\\.");
            StringBuilder result = new StringBuilder();
            for (int i = 0; i < parts.length; i++) {
                if (i > 0) {
                    result.append(".");
                }
                result.append(convertSingleWordToSnakeCase(parts[i]));
            }
            return result.toString();
        }

        return convertSingleWordToSnakeCase(input);
    }

    private String convertSingleWordToSnakeCase(String word) {
        return word.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase();
    }

    /**
     * Extracts field name from Jackson error messages
     * Example: "...through reference chain: Request[\"truck\"]->Truck[\"maxWeightLbs\"]..." -> "truck.maxWeightLbs"
     */
    private String extractFieldNameFromPath(String errorMessage) {
        if (errorMessage == null) {
            return null;
        }

        try {
            // Look for the reference chain pattern
            if (errorMessage.contains("through reference chain:")) {
                int startIdx = errorMessage.indexOf("through reference chain:");
                String chainPart = errorMessage.substring(startIdx);

                // Extract field names from ["fieldName"] patterns
                java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("\\[\"([^\"]+)\"\\]");
                java.util.regex.Matcher matcher = pattern.matcher(chainPart);

                StringBuilder fieldPath = new StringBuilder();
                while (matcher.find()) {
                    if (fieldPath.length() > 0) {
                        fieldPath.append(".");
                    }
                    fieldPath.append(matcher.group(1));
                }

                return fieldPath.length() > 0 ? fieldPath.toString() : null;
            }
        } catch (Exception e) {
            // If extraction fails, return null to fall back to generic message
        }

        return null;
    }
}
