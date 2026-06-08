package com.firewall.backend.services;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.firewall.backend.dto.CredentialDTO;
import com.firewall.backend.dto.SyncChangeDTO;
import com.firewall.backend.dto.SyncConflictDTO;
import com.firewall.backend.dto.SyncRequestDTO;
import com.firewall.backend.dto.SyncResponseDTO;
import com.firewall.backend.exception.SyncConflictException;
import com.firewall.backend.models.Credential;
import com.firewall.backend.repositories.CredentialRepository;

@Service
public class VaultSyncService {

    @Autowired 
    private CredentialRepository repository;
    
    @Autowired 
    private EncryptionService encryptionService;

    @Autowired 
    private HttpServletRequest request;

    @Autowired 
    private TokenService tokenService;

    private boolean isDecoySession() {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.replace("Bearer ", "");
            return "ROLE_DECOY".equals(tokenService.getRoleFromToken(token));
        }
        return false;
    }

    @Transactional
    public SyncResponseDTO sync(SyncRequestDTO req, String userEmail) {
        if (isDecoySession()) {
            return new SyncResponseDTO(List.of()); // Aborta sync e retorna cofre vazio silenciosamente
        }

        List<SyncConflictDTO> conflicts = new ArrayList<>();

        // 1. Processa as alterações locais enviadas pela fila do aplicativo offline
        if (req.changes() != null && !req.changes().isEmpty()) {
            for (SyncChangeDTO change : req.changes()) {
                processChange(change, userEmail, conflicts);
            }
        }

        // Se houver conflitos paralelos, interrompe o Sync e devolve as opções para o App decidir (Gera o Erro 409)
        if (!conflicts.isEmpty()) {
            throw new SyncConflictException(conflicts);
        }

        // 2. Busca todas as credenciais para encontrar novidades de outros dispositivos
        List<Credential> allCredentials = repository.findByUserEmail(userEmail);
        List<Credential> updatedCredentials = allCredentials;
        
        // Se não for a primeira sincronização, filtra apenas as que mudaram depois do último sync
        if (req.lastSyncTimestamp() != null && req.lastSyncTimestamp() > 0) {
            long lastSync = req.lastSyncTimestamp();
            updatedCredentials = allCredentials.stream()
                .filter(c -> c.getUpdatedAt() != null &&
                             c.getUpdatedAt().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() > lastSync)
                .collect(Collectors.toList());
        }

        // 3. Converte para DTO (descriptografando na memória) e devolve para o celular atualizar seu banco local
        List<CredentialDTO> serverUpdates = updatedCredentials.stream()
            .map(this::mapToDTO)
            .collect(Collectors.toList());

        return new SyncResponseDTO(serverUpdates);
    }

    private void processChange(SyncChangeDTO change, String userEmail, List<SyncConflictDTO> conflicts) {
        if (change.action() == null) return;
        
        switch(change.action().toUpperCase()) {
            case "CREATE":
                Credential c = new Credential();
                updateEntityFromDTO(c, change.payload(), userEmail);
                repository.save(c);
                break;
                
            case "UPDATE":
                if (change.entityId() == null) break;
                repository.findById(change.entityId()).ifPresent(existing -> {
                    if (!existing.getUserEmail().equals(userEmail)) return;
                    
                    long existingTime = existing.getUpdatedAt() != null ? 
                        existing.getUpdatedAt().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() : 0;
                    
                    // RESOLUÇÃO DE CONFLITO: Last-Write-Wins (LWW)
                    // Permite a atualização APENAS se o celular modificou em um momento posterior ao que consta no banco de dados.
                    if (change.timestamp() != null && change.timestamp() >= existingTime) {
                        updateEntityFromDTO(existing, change.payload(), userEmail);
                        repository.save(existing);
                    } else if (change.timestamp() != null && change.timestamp() < existingTime) {
                        // Identifica colisão e adiciona na fila de conflitos (409) em vez de ignorar
                        conflicts.add(new SyncConflictDTO(existing.getId(), mapToDTO(existing), change.payload(), "Edição simultânea detectada. Escolha a versão correta."));
                    }
                });
                break;
                
            case "DELETE":
                if (change.entityId() == null) break;
                repository.findById(change.entityId()).ifPresent(existing -> {
                    if (!existing.getUserEmail().equals(userEmail)) return;
                    long existingTime = existing.getUpdatedAt() != null ? 
                        existing.getUpdatedAt().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() : 0;
                    
                    // Aplica LWW também para exclusão
                    if (change.timestamp() != null && change.timestamp() >= existingTime) {
                        repository.delete(existing);
                    }
                });
                break;
        }
    }

    private void updateEntityFromDTO(Credential c, CredentialDTO dto, String userEmail) {
        if (dto == null) return;
        c.setTitle(dto.title());
        c.setUsername(dto.username());
        if (dto.password() != null) c.setPassword(encryptionService.encrypt(dto.password()));
        c.setUrl(dto.url());
        c.setCategory(dto.category());
        c.setUserEmail(userEmail);
        c.setNotes(dto.notes() != null && !dto.notes().isEmpty() ? encryptionService.encrypt(dto.notes()) : null);
        c.setTotpSecret(dto.totpSecret() != null && !dto.totpSecret().isEmpty() ? encryptionService.encrypt(dto.totpSecret()) : null);
        c.setCustomFields(dto.customFields() != null && !dto.customFields().isEmpty() ? encryptionService.encrypt(dto.customFields()) : null);
        c.setAssociatedUris(dto.associatedUris() != null && !dto.associatedUris().isEmpty() ? encryptionService.encrypt(dto.associatedUris()) : null);
    }

    private CredentialDTO mapToDTO(Credential c) {
        return new CredentialDTO(c.getId(), c.getTitle(), c.getUsername(), c.getPassword() != null ? encryptionService.decrypt(c.getPassword()) : null, c.getUrl(), c.getCategory(), c.getNotes() != null ? encryptionService.decrypt(c.getNotes()) : null, c.getTotpSecret() != null ? encryptionService.decrypt(c.getTotpSecret()) : null, c.getCustomFields() != null ? encryptionService.decrypt(c.getCustomFields()) : null, c.getAssociatedUris() != null ? encryptionService.decrypt(c.getAssociatedUris()) : null);
    }
}