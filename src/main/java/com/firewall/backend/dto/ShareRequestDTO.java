package com.firewall.backend.dto;

public record ShareRequestDTO(
    String recipientEmail, 
    String encryptedPayload
) {}