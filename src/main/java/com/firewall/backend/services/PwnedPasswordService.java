package com.firewall.backend.services;

import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.MessageDigest;
import java.time.Duration;

@Service
public class PwnedPasswordService {

    private static final String HIBP_API_URL = "https://api.pwnedpasswords.com/range/";

    public PwnedResult checkPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.isEmpty()) return new PwnedResult(false, 0);

        try {
            // 1. Gera o hash SHA-1 da senha
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] digest = md.digest(plainPassword.getBytes("UTF-8"));
            
            StringBuilder hexString = new StringBuilder();
            for (byte b : digest) {
                hexString.append(String.format("%02X", b));
            }
            String sha1 = hexString.toString().toUpperCase();

            // 2. Aplica k-Anonymity: separa os 5 primeiros caracteres do resto
            String prefix = sha1.substring(0, 5);
            String suffix = sha1.substring(5);

            // 3. Consulta a API HIBP enviando apenas o prefixo
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(5))
                    .build();
            
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(HIBP_API_URL + prefix))
                    .header("User-Agent", "Firewall-Vault-App")
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                // 4. Busca o sufixo localmente para manter a privacidade da senha inteira
                for (String line : response.body().split("\r?\n")) {
                    if (line.startsWith(suffix)) {
                        int count = Integer.parseInt(line.split(":")[1]);
                        return new PwnedResult(true, count);
                    }
                }
            }
        } catch (Exception e) { }
        return new PwnedResult(false, 0);
    }

    public record PwnedResult(boolean isPwned, int occurrences) {}
}