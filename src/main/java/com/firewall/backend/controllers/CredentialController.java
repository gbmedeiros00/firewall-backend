package com.firewall.backend.controllers;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.firewall.backend.dto.CredentialAuditDTO;
import com.firewall.backend.dto.CredentialDTO;
import com.firewall.backend.dto.ExportRequestDTO;
import com.firewall.backend.dto.ExportResponseDTO;
import com.firewall.backend.dto.ShareRequestDTO;
import com.firewall.backend.dto.ShareResponseDTO;
import com.firewall.backend.services.CredentialService;
import com.firewall.backend.services.SharedCredentialService;
import com.firewall.backend.services.VaultExportService;

@RestController
@RequestMapping("/api/vault")
public class CredentialController {

    @Autowired
    private CredentialService credentialService;

    @Autowired
    private VaultExportService exportService;

    @Autowired
    private SharedCredentialService sharedCredentialService;

    @GetMapping
    public ResponseEntity<List<CredentialDTO>> listAll(Authentication authentication) {
        // O isolamento absoluto acontece aqui! A função de busca usa estritamente o email extraído do Token JWT autenticado.
        List<CredentialDTO> vaultEntries = credentialService.findAllLoggedUserCredentials();
        return ResponseEntity.ok(vaultEntries);
    }

    @GetMapping("/{id}/audit")
    public ResponseEntity<CredentialAuditDTO> getAudit(@PathVariable Long id) {
        return ResponseEntity.ok(credentialService.auditCredential(id));
    }

    @PostMapping("/export")
    public ResponseEntity<ExportResponseDTO> exportVault(@RequestBody ExportRequestDTO request) {
        try {
            String encryptedData = exportService.exportVault(request.password());
            return ResponseEntity.ok(new ExportResponseDTO(encryptedData));
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @PostMapping("/share")
    public ResponseEntity<Void> shareCredential(@RequestBody ShareRequestDTO request, Authentication authentication) {
        sharedCredentialService.shareCredential(authentication.getName(), request.recipientEmail(), request.encryptedPayload());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/shares/me")
    public ResponseEntity<List<ShareResponseDTO>> getMyShares(Authentication authentication) {
        return ResponseEntity.ok(sharedCredentialService.getMySharedCredentials(authentication.getName()));
    }

    @DeleteMapping("/shares/{id}")
    public ResponseEntity<Void> deleteShare(@PathVariable Long id, Authentication authentication) {
        sharedCredentialService.deleteSharedCredential(id, authentication.getName());
        return ResponseEntity.ok().build();
    }
}