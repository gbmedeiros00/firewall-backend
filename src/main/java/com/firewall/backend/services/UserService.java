package com.firewall.backend.services;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.firewall.backend.dto.user.UserRequestDTO;
import com.firewall.backend.dto.user.UserResponseDTO;
import com.firewall.backend.dto.user.UserProfileResponseDTO;
import com.firewall.backend.models.UserModel;
import com.firewall.backend.repositories.UserRepository;

import jakarta.transaction.Transactional;

@Transactional
@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordService passwordService;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordService passwordService, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordService = passwordService;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponseDTO create(UserRequestDTO dto) {
        passwordService.validatePasswordStrength(dto.password());

        if (userRepository.findByEmail(dto.email()).isPresent()) {
            throw new RuntimeException("E-mail já cadastrado.");
        }

        UserModel user = new UserModel();
        user.setEmail(dto.email());
        
        user.setMasterpwd(passwordEncoder.encode(dto.password()));

        return new UserResponseDTO(userRepository.save(user));
    }

    public List<UserResponseDTO> findAll() {
        return userRepository.findAll().stream().map(UserResponseDTO::new).toList();
    }

    public UserResponseDTO update(Long id, UserRequestDTO dto) {
        UserModel user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado."));
        
        passwordService.validatePasswordStrength(dto.password());
        
        user.setMasterpwd(passwordEncoder.encode(dto.password()));
        
        return new UserResponseDTO(userRepository.save(user));
    }

    public void delete(Long id) {
        userRepository.deleteById(id);
    }

    public void completeOnboarding(String userEmail) {
        UserModel user = userRepository.findByEmail(userEmail)
            .orElseThrow(() -> new RuntimeException("Usuário não encontrado."));
            
        if (user.getHasCompletedOnboarding() == null || !user.getHasCompletedOnboarding()) {
            user.setHasCompletedOnboarding(true);
            userRepository.save(user);
        }
    }
    
    public UserProfileResponseDTO getUserProfile(String userEmail) {
        UserModel user = userRepository.findByEmail(userEmail)
            .orElseThrow(() -> new RuntimeException("Usuário não encontrado."));
            
        return new UserProfileResponseDTO(
            user.getId(),
            user.getEmail(),
            user.getHasCompletedOnboarding() != null ? user.getHasCompletedOnboarding() : false
        );
    }

    public void setDecoyPassword(String userEmail, String decoyPassword) {
        UserModel user = userRepository.findByEmail(userEmail)
            .orElseThrow(() -> new RuntimeException("Usuário não encontrado."));
        user.setDecoyPassword(passwordEncoder.encode(decoyPassword));
        userRepository.save(user);
    }
    
    public void removeDecoyPassword(String userEmail) {
        UserModel user = userRepository.findByEmail(userEmail)
            .orElseThrow(() -> new RuntimeException("Usuário não encontrado."));
        user.setDecoyPassword(null);
        userRepository.save(user);
    }

    public String getPublicKeyByEmail(String email) {
        UserModel user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("O usuário '" + email + "' não foi encontrado no sistema."));
                
        String key = user.getPublicKey();
        if (key == null || key.trim().isEmpty()) {
            throw new RuntimeException("O destinatário ainda não ativou o recebimento E2EE. Peça a ele para fazer login no aplicativo.");
        }
        return key;
    }

    public void savePublicKey(String email, String publicKey) {
        UserModel user = userRepository.findByEmail(email).orElseThrow();
        user.setPublicKey(publicKey);
        userRepository.save(user);
    }
}