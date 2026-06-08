package com.firewall.backend.config;

import java.io.IOException;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.firewall.backend.models.UserModel;
import com.firewall.backend.repositories.UserRepository;
import com.firewall.backend.services.TokenService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class SecurityFilter extends OncePerRequestFilter {

    @Autowired
    private TokenService tokenService;

    @Autowired
    private UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        
        var token = this.recoverToken(request);
        
        if (token != null) {
            var login = tokenService.validateToken(token); // Retorna o email (Subject) se o token não foi adulterado
            
            if (!login.isEmpty()) {
                UserModel user = userRepository.findByEmail(login).orElseThrow();
                
                // Extrai a permissão do token em vez de confiar no banco (para suportar ROLE_DECOY)
                String role = tokenService.getRoleFromToken(token);
                var authorities = List.of(new SimpleGrantedAuthority(role));

                // Trava a identidade comprovada no Contexto de Segurança da Thread atual
                var authentication = new UsernamePasswordAuthenticationToken(user, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }
        filterChain.doFilter(request, response);
    }

    private String recoverToken(HttpServletRequest request) {
        var authHeader = request.getHeader("Authorization");
        if (authHeader == null) return null;
        return authHeader.replace("Bearer ", "");
    }
}