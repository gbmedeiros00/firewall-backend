package com.firewall.backend.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.firewall.backend.services.TotpService;

import java.util.Map;

@RestController
@RequestMapping("/api/totp")
public class TotpController {
    
    @Autowired
    private TotpService totpService;
    
    @PostMapping("/generate")
    public ResponseEntity<Map<String, String>> generate(@RequestBody Map<String, String> payload) {
        String secret = payload.get("secret");
        if (secret == null || secret.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        
        try {
            String code = totpService.generateTotp(secret);
            return ResponseEntity.ok(Map.of("code", code));
        } catch (IllegalArgumentException e) {
            // Retorna Status 400 (Bad Request) se a chave for inválida matematicamente
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}