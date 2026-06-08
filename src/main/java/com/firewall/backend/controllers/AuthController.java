package com.firewall.backend.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.firewall.backend.dto.auth.AuthenticationDTO;
import com.firewall.backend.dto.auth.LoginResponseDTO;
import com.firewall.backend.dto.user.UserRequestDTO;
import com.firewall.backend.models.UserModel;
import com.firewall.backend.repositories.UserRepository;
import com.firewall.backend.services.TokenService;
import com.firewall.backend.services.UserService;

import jakarta.validation.Valid;

@RequestMapping("/auth")
@RestController
public class AuthController {
    private final TokenService tokenService;
    private final UserService userService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(TokenService tokenService, UserService userService, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.tokenService = tokenService;
        this.userService = userService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@RequestBody @Valid AuthenticationDTO data) {
        UserModel user = userRepository.findByEmail(data.email())
                .orElseThrow(() -> new RuntimeException("E-mail não existente. Faça o cadastro."));

        String token;
        if (passwordEncoder.matches(data.password(), user.getMasterpwd())) {
            token = tokenService.generateToken(user, "ROLE_USER");
        } else if (user.getDecoyPassword() != null && passwordEncoder.matches(data.password(), user.getDecoyPassword())) {
            token = tokenService.generateToken(user, "ROLE_DECOY");
        } else {
            throw new RuntimeException("E-mail ou senha incorretos.");
        }

        return ResponseEntity.ok(new LoginResponseDTO(token));
    }

    @PostMapping("/register")
    public ResponseEntity<Void> register(@RequestBody @Valid UserRequestDTO data) {
        this.userService.create(data);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}
