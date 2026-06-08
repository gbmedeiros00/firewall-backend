package com.firewall.backend.exception;

import java.util.List;
import com.firewall.backend.dto.SyncConflictDTO;

public class SyncConflictException extends RuntimeException {
    private final List<SyncConflictDTO> conflicts;

    public SyncConflictException(List<SyncConflictDTO> conflicts) {
        super("Conflito de Sincronização Detectado");
        this.conflicts = conflicts;
    }

    public List<SyncConflictDTO> getConflicts() {
        return conflicts;
    }
}