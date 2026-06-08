package com.firewall.backend.services;

import java.util.List;
import java.util.stream.Collectors;
import java.time.format.DateTimeFormatter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import com.firewall.backend.dto.CredentialAuditDTO;
import com.firewall.backend.dto.CredentialDTO;
import com.firewall.backend.models.Credential;
import com.firewall.backend.repositories.CredentialRepository;

@Service
public class CredentialService {

    @Autowired
    private CredentialRepository repository;

    @Autowired
    private EncryptionService encryptionService;

    @Autowired
    private PwnedPasswordService pwnedPasswordService;

    @Autowired
    private HttpServletRequest request;

    @Autowired
    private TokenService tokenService;

    // Formata e sanitiza o Array JSON de URIs enviado pelo frontend
    private String formatAssociatedUris(String urisJson) {
        if (urisJson == null || urisJson.trim().isEmpty()) return null;
        try {
            ObjectMapper mapper = new ObjectMapper();
            List<String> uris = mapper.readValue(urisJson, new TypeReference<List<String>>(){});
            List<String> formatted = uris.stream()
                .map(String::trim)
                .map(String::toLowerCase)
                .map(uri -> uri.endsWith("/") ? uri.substring(0, uri.length() - 1) : uri)
                .collect(Collectors.toList());
            return mapper.writeValueAsString(formatted);
        } catch (Exception e) {
            return urisJson; // Em caso de falha no parse, mantém o original para não perder os dados
        }
    }

    // Resgata o email que está contido no JWT atualmente em uso
    private String getLoggedUserEmail() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private boolean isDecoySession() {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.replace("Bearer ", "");
            return "ROLE_DECOY".equals(tokenService.getRoleFromToken(token));
        }
        return false;
    }

    private void ensureNotDecoy() {
        if (isDecoySession()) {
            throw new RuntimeException("Acesso negado: Modo de emergência ativo. Não é possível alterar o cofre.");
        }
    }

    public List<CredentialDTO> findAllLoggedUserCredentials() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName();

        if (isDecoySession()) {
            return List.of(); // Retorna um cofre completamente vazio para enganar o agressor
        }

        List<Credential> credentials = repository.findByUserEmail(email);

        return credentials.stream().map(c -> new CredentialDTO(
                c.getId(),
                c.getTitle(),
                c.getUsername(),
                encryptionService.decrypt(c.getPassword()), // Descriptografa a senha para o dono
                c.getUrl(),
                c.getCategory(),
                c.getNotes() != null && !c.getNotes().isEmpty() ? encryptionService.decrypt(c.getNotes()) : null,
                c.getTotpSecret() != null && !c.getTotpSecret().isEmpty() ? encryptionService.decrypt(c.getTotpSecret()) : null,
                c.getCustomFields() != null && !c.getCustomFields().isEmpty() ? encryptionService.decrypt(c.getCustomFields()) : null,
                c.getAssociatedUris() != null && !c.getAssociatedUris().isEmpty() ? encryptionService.decrypt(c.getAssociatedUris()) : null
        )).collect(Collectors.toList());
    }

    public CredentialDTO saveCredential(CredentialDTO dto) {
        ensureNotDecoy();

        Credential credential = new Credential();
        credential.setTitle(dto.title());
        credential.setUsername(dto.username());
        credential.setPassword(encryptionService.encrypt(dto.password())); // Criptografa para o banco
        credential.setUrl(dto.url());
        credential.setCategory(dto.category());
        
        if (dto.notes() != null && !dto.notes().isEmpty()) {
            credential.setNotes(encryptionService.encrypt(dto.notes()));
        }

        if (dto.totpSecret() != null && !dto.totpSecret().isEmpty()) {
            credential.setTotpSecret(encryptionService.encrypt(dto.totpSecret()));
        }

        if (dto.customFields() != null && !dto.customFields().isEmpty()) {
            credential.setCustomFields(encryptionService.encrypt(dto.customFields()));
        }

        if (dto.associatedUris() != null && !dto.associatedUris().isEmpty()) {
            String formattedUris = formatAssociatedUris(dto.associatedUris());
            credential.setAssociatedUris(encryptionService.encrypt(formattedUris));
        }
        
        credential.setUserEmail(getLoggedUserEmail()); // Associa permanentemente ao dono do JWT
        
        Credential saved = repository.save(credential);
        
        // Retorna o DTO atualizado com o ID gerado pelo banco de dados
        return new CredentialDTO(
            saved.getId(),
            dto.title(),
            dto.username(),
            dto.password(),
            dto.url(),
            dto.category(),
            dto.notes(),
            dto.totpSecret(),
            dto.customFields(),
            dto.associatedUris()
        );
    }

    public CredentialDTO updateCredential(Long id, CredentialDTO dto) {
        ensureNotDecoy();

        String email = getLoggedUserEmail();
        Credential credential = repository.findById(id)
            .orElseThrow(() -> new RuntimeException("Credencial não encontrada"));
        
        if (!credential.getUserEmail().equals(email)) {
            throw new RuntimeException("Acesso negado");
        }
        
        credential.setTitle(dto.title());
        credential.setUsername(dto.username());
        credential.setPassword(encryptionService.encrypt(dto.password()));
        credential.setUrl(dto.url());
        credential.setCategory(dto.category());
        
        if (dto.notes() != null && !dto.notes().isEmpty()) {
            credential.setNotes(encryptionService.encrypt(dto.notes()));
        } else {
            credential.setNotes(null);
        }
        
        if (dto.totpSecret() != null && !dto.totpSecret().isEmpty()) {
            credential.setTotpSecret(encryptionService.encrypt(dto.totpSecret()));
        } else {
            credential.setTotpSecret(null);
        }

        if (dto.customFields() != null && !dto.customFields().isEmpty()) {
            credential.setCustomFields(encryptionService.encrypt(dto.customFields()));
        } else {
            credential.setCustomFields(null);
        }

        if (dto.associatedUris() != null && !dto.associatedUris().isEmpty()) {
            String formattedUris = formatAssociatedUris(dto.associatedUris());
            credential.setAssociatedUris(encryptionService.encrypt(formattedUris));
        } else {
            credential.setAssociatedUris(null);
        }
        
        repository.save(credential);
        return dto;
    }

    public void deleteCredential(Long id) {
        ensureNotDecoy();

        String email = getLoggedUserEmail();
        Credential credential = repository.findById(id)
            .orElseThrow(() -> new RuntimeException("Credencial não encontrada"));
        
        if (!credential.getUserEmail().equals(email)) {
            throw new RuntimeException("Acesso negado");
        }
        
        repository.delete(credential);
    }

    public CredentialAuditDTO auditCredential(Long id) {
        String email = getLoggedUserEmail();
        Credential credential = repository.findById(id)
            .orElseThrow(() -> new RuntimeException("Credencial não encontrada"));
        
        if (!credential.getUserEmail().equals(email)) {
            throw new RuntimeException("Acesso negado");
        }
        
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");
        String createdAt = credential.getCreatedAt() != null ? credential.getCreatedAt().format(formatter) : "Desconhecida";
        String updatedAt = credential.getUpdatedAt() != null ? credential.getUpdatedAt().format(formatter) : "Desconhecida";
        
        return new CredentialAuditDTO(createdAt, updatedAt);
    }
}