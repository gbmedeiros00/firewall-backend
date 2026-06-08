package com.firewall.backend.dto;

import java.time.LocalDateTime;

public record ShareResponseDTO(
    Long id, 
    String senderEmail, 
    String encryptedPayload, 
    LocalDateTime sharedAt
) {}