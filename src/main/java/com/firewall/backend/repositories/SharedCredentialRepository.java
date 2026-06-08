package com.firewall.backend.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import com.firewall.backend.models.SharedCredential;
import java.util.List;

public interface SharedCredentialRepository extends JpaRepository<SharedCredential, Long> {
    // Busca todas as credenciais onde o usuário logado é o destinatário
    List<SharedCredential> findByReceiverEmail(String receiverEmail);
}