package com.firewall.backend.dto.credential;

import com.firewall.backend.models.CredentialModel;

public record CredentialResponseDTO(
    Long id,
    String description,
    String url,
    String username
) {
    public CredentialResponseDTO(CredentialModel credential) {
        this(credential.getId(), credential.getDescription(), credential.getUrl(), credential.getUsername());
    }
}
