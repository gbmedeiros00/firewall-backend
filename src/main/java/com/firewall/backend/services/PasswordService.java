package com.firewall.backend.services;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.nulabinc.zxcvbn.Strength;
import com.nulabinc.zxcvbn.Zxcvbn;

@Service
public class PasswordService {
    private final PasswordEncoder passwordEncoder;
    private final Zxcvbn zxcvbn;

    public PasswordService(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
        this.zxcvbn = new Zxcvbn();
    }

    public String encode(String rawPassword) {
        return passwordEncoder.encode(rawPassword);
    }

    public boolean matches(String rawPassword, String encodedPassword) {
        return passwordEncoder.matches(rawPassword, encodedPassword);
    }

    public void validatePasswordStrength(String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("A senha não pode estar em branco.");
        }

        Strength strength = zxcvbn.measure(password);
        
        if (strength.getScore() < 3) {
            String warning = strength.getFeedback().getWarning();
            
            if (warning == null || warning.isEmpty()) {
                warning = "A senha é muito previsível ou comum. Tente adicionar palavras não relacionadas ou números.";
            }
            
            throw new IllegalArgumentException("Senha fraca: " + warning);
        }
    }
}