package com.firewall.backend.controllers;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.firewall.backend.dto.user.UserProfileResponseDTO;
import com.firewall.backend.dto.user.UserRequestDTO;
import com.firewall.backend.dto.user.UserResponseDTO;
import com.firewall.backend.services.UserService;

import jakarta.validation.Valid;

@RequestMapping("/api/users")
@RestController
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ResponseEntity<List<UserResponseDTO>> listAll() {
        return ResponseEntity.ok(userService.findAll());
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserResponseDTO> update(
            @PathVariable Long id, 
            @RequestBody @Valid UserRequestDTO dto) {
    
        UserResponseDTO updatedUser = userService.update(id, dto);
        return ResponseEntity.ok(updatedUser);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/me/onboarding")
    public ResponseEntity<Void> completeOnboarding(Authentication authentication) {
        String userEmail = authentication.getName(); 
        
        userService.completeOnboarding(userEmail);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponseDTO> getUserProfile(Authentication authentication) {
        String userEmail = authentication.getName();
        UserProfileResponseDTO profile = userService.getUserProfile(userEmail);
        return ResponseEntity.ok(profile);
    }

    @PostMapping("/me/decoy")
    public ResponseEntity<Void> setDecoyPassword(@RequestBody Map<String, String> body, Authentication authentication) {
        String decoyPassword = body.get("decoyPassword");
        if (decoyPassword == null || decoyPassword.length() < 6) {
            return ResponseEntity.badRequest().build();
        }
        userService.setDecoyPassword(authentication.getName(), decoyPassword);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/me/decoy")
    public ResponseEntity<Void> removeDecoyPassword(Authentication authentication) {
        userService.removeDecoyPassword(authentication.getName());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{email:.+}/public-key")
    public ResponseEntity<Map<String, String>> getPublicKey(@PathVariable String email) {
        String publicKey = userService.getPublicKeyByEmail(email);
        if (publicKey == null || publicKey.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(Map.of("publicKey", publicKey));
    }

    @PostMapping("/me/public-key")
    public ResponseEntity<Void> savePublicKey(@RequestBody Map<String, String> body, Authentication authentication) {
        userService.savePublicKey(authentication.getName(), body.get("publicKey"));
        return ResponseEntity.ok().build();
    }
}
