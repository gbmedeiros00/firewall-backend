package com.firewall.backend.services;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.firewall.backend.dto.ShareResponseDTO;
import com.firewall.backend.models.SharedCredential;
import com.firewall.backend.models.UserModel;
import com.firewall.backend.repositories.SharedCredentialRepository;
import com.firewall.backend.repositories.UserRepository;

@Service
public class SharedCredentialService {

    private final SharedCredentialRepository sharedCredentialRepository;
    private final UserRepository userRepository;

    public SharedCredentialService(SharedCredentialRepository sharedCredentialRepository, UserRepository userRepository) {
        this.sharedCredentialRepository = sharedCredentialRepository;
        this.userRepository = userRepository;
    }

    public void shareCredential(String senderEmail, String recipientEmail, String encryptedPayload) {
        UserModel sender = userRepository.findByEmail(senderEmail).orElseThrow(() -> new RuntimeException("Remetente não encontrado."));
        UserModel receiver = userRepository.findByEmail(recipientEmail).orElseThrow(() -> new RuntimeException("Destinatário não encontrado."));

        SharedCredential share = new SharedCredential();
        share.setSender(sender);
        share.setReceiver(receiver);
        share.setEncryptedPayload(encryptedPayload); // O servidor apenas guarda o pacote cego

        sharedCredentialRepository.save(share);
    }

    public List<ShareResponseDTO> getMySharedCredentials(String receiverEmail) {
        List<SharedCredential> shares = sharedCredentialRepository.findByReceiverEmail(receiverEmail);
        return shares.stream().map(share -> new ShareResponseDTO(share.getId(), share.getSender().getEmail(), share.getEncryptedPayload(), share.getSharedAt())).collect(Collectors.toList());
    }

    public void deleteSharedCredential(Long id, String receiverEmail) {
        SharedCredential share = sharedCredentialRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Compartilhamento não encontrado."));
        if (!share.getReceiver().getEmail().equals(receiverEmail)) {
            throw new RuntimeException("Acesso negado.");
        }
        sharedCredentialRepository.delete(share);
    }
}