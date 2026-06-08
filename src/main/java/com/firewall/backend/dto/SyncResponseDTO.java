package com.firewall.backend.dto;

import java.util.List;

public record SyncResponseDTO(
    List<CredentialDTO> serverUpdates // Atualizações que ocorreram em outros dispositivos e o celular atual não tem
) {}