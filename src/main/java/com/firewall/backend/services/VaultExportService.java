package com.firewall.backend.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.firewall.backend.dto.CredentialDTO;
import com.firewall.backend.models.UserModel;
import com.firewall.backend.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.Base64;
import java.util.List;

@Service
public class VaultExportService {

    @Autowired
    private CredentialService credentialService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public String exportVault(String rawPassword) throws Exception {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        UserModel user = userRepository.findByEmail(email)
            .orElseThrow(() -> new RuntimeException("Utilizador não encontrado."));

        // 1. Validação de Segurança: O utilizador precisa provar que é o dono para extrair o cofre.
        if (!passwordEncoder.matches(rawPassword, user.getMasterpwd())) {
            if (user.getDecoyPassword() == null || !passwordEncoder.matches(rawPassword, user.getDecoyPassword())) {
                throw new RuntimeException("Palavra-passe inválida para exportação.");
            }
        }

        // 2. Extrai e serializa todo o cofre para JSON
        // Nota de Eficiência: O CredentialService já retorna isto numa lista rápida na RAM. 
        List<CredentialDTO> credentials = credentialService.findAllLoggedUserCredentials();
        ObjectMapper mapper = new ObjectMapper();
        byte[] plainText = mapper.writeValueAsBytes(credentials);

        // 3. Gerar Salt (16 bytes) e IV/Nonce (12 bytes para o GCM)
        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[16];
        byte[] iv = new byte[12];
        random.nextBytes(salt);
        random.nextBytes(iv);

        // 4. Derivar a chave de Encriptação (PBKDF2 com 65536 iterações para resistir a Força Bruta)
        SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        KeySpec spec = new PBEKeySpec(rawPassword.toCharArray(), salt, 65536, 256);
        SecretKey tmp = factory.generateSecret(spec);
        SecretKeySpec secretKey = new SecretKeySpec(tmp.getEncoded(), "AES");

        // 5. Encriptar o Payload JSON com AES-256-GCM
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(128, iv));
        byte[] cipherText = cipher.doFinal(plainText);

        // 6. Concatenar: Salt + IV + CipherText (O formato standard que o cliente usará para reverter)
        ByteBuffer byteBuffer = ByteBuffer.allocate(salt.length + iv.length + cipherText.length);
        byteBuffer.put(salt).put(iv).put(cipherText);

        return Base64.getEncoder().encodeToString(byteBuffer.array());
    }
}