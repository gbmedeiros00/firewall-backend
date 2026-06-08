package com.firewall.backend.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ValidationErrorDTO(
    LocalDateTime timestamp,
    Integer status,
    String error,
    List<FieldErrorDTO> messages,
    String path
) {
    public record FieldErrorDTO(String field, String message) {}
}
