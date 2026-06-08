package com.firewall.backend.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.firewall.backend.dto.SyncRequestDTO;
import com.firewall.backend.dto.SyncResponseDTO;
import com.firewall.backend.services.VaultSyncService;

@RestController
@RequestMapping("/api/vault")
public class VaultSyncController {
    
    @Autowired 
    private VaultSyncService syncService;

    @PostMapping("/sync")
    public ResponseEntity<SyncResponseDTO> sync(@RequestBody SyncRequestDTO request, Authentication authentication) {
        return ResponseEntity.ok(syncService.sync(request, authentication.getName()));
    }
}