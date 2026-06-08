package com.firewall.backend.dto;

public record SyncChangeDTO(
    String localId,
    Long entityId,
    String action, // "CREATE", "UPDATE", "DELETE"
    CredentialDTO payload,
    Long timestamp // updated_at gerado localmente pelo frontend (Epoch Milliseconds)
) {}