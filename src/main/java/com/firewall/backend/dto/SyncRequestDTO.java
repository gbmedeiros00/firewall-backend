package com.firewall.backend.dto;

import java.util.List;

public record SyncRequestDTO(
    Long lastSyncTimestamp, // Quando ocorreu o último sync
    List<SyncChangeDTO> changes
) {}