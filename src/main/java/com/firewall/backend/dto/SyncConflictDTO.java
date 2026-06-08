package com.firewall.backend.dto;

public record SyncConflictDTO(
    Long entityId,
    CredentialDTO serverVersion,
    CredentialDTO localVersion,
    String message
) {}