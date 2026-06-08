package com.firewall.backend.dto.credential;

import jakarta.validation.constraints.NotBlank;

public record CredentialRequestDTO(
    @NotBlank String description,
    String url,
    @NotBlank String username,
    @NotBlank String password
) {}
