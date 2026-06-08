package com.firewall.backend.dto;

public record CredentialDTO(
    Long id,
    String title,
    String username,
    String password,
    String url,
    String category,
    String notes,
    String totpSecret,
    String customFields,
    String associatedUris
) {}