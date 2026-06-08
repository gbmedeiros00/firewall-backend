package com.firewall.backend.services;

import org.springframework.stereotype.Service;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

@Service
public class TotpService {

    private static final int TIME_STEP_SECONDS = 30;
    private static final int NUM_DIGITS = 6;
    private static final String CRYPTO_ALGORITHM = "HmacSHA1";
    private static final String BASE32_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

    public String generateTotp(String base32Secret) {
        try {
            // 1. Sanitizar a chave: Remove espaços, hífens e converte para maiúsculo
            String cleanSecret = base32Secret.replaceAll("[\\s\\-]+", "").toUpperCase();
            
            // 2. Validar se a string resultante contém apenas caracteres válidos da Base32 (A-Z, 2-7)
            if (!cleanSecret.matches("^[A-Z2-7=]+$")) {
                throw new IllegalArgumentException("A chave inserida possui caracteres inválidos para 2FA.");
            }

            // 3. Decodificação NATIVA da Base32 (Sem depender de bibliotecas do Maven)
            byte[] keyBytes = decodeBase32(cleanSecret);
            
            if (keyBytes == null || keyBytes.length == 0) {
                throw new IllegalArgumentException("A chave 2FA está vazia ou corrompida.");
            }

            // 3. Calcular o intervalo de tempo atual (Janela de 30 segundos)
            long currentTimeSeconds = System.currentTimeMillis() / 1000;
            long timeCounter = currentTimeSeconds / TIME_STEP_SECONDS;

            // 4. Converter o contador de tempo para um array de 8 bytes (Big-Endian)
            byte[] timeBytes = ByteBuffer.allocate(8).putLong(timeCounter).array();

            // 5. Calcular o HMAC-SHA1 usando a chave decodificada e o tempo
            Mac mac = Mac.getInstance(CRYPTO_ALGORITHM);
            SecretKeySpec macKey = new SecretKeySpec(keyBytes, "RAW");
            mac.init(macKey);
            byte[] hash = mac.doFinal(timeBytes);

            // 6. Truncamento Dinâmico (Dynamic Truncation) - Pega um pedaço de 4 bytes do Hash
            int offset = hash[hash.length - 1] & 0xf;
            int binary = ((hash[offset] & 0x7f) << 24) |
                         ((hash[offset + 1] & 0xff) << 16) |
                         ((hash[offset + 2] & 0xff) << 8) |
                         (hash[offset + 3] & 0xff);

            // 7. Converter os 4 bytes para um número de 6 dígitos
            int otp = binary % (int) Math.pow(10, NUM_DIGITS);
            return String.format("%06d", otp); // Garante os zeros à esquerda (ex: 042911)
        } catch (IllegalArgumentException e) {
            throw e; // Repassa a exceção tratada para o Controller
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new RuntimeException("Falha criptográfica ao gerar TOTP", e);
        }
    }

    // Algoritmo matemático para reverter uma String Base32 de volta para bytes brutos
    private byte[] decodeBase32(String base32) {
        base32 = base32.replace("=", ""); // Remove o preenchimento, se houver
        int byteCount = base32.length() * 5 / 8;
        byte[] bytes = new byte[byteCount];
        int buffer = 0;
        int bitsLeft = 0;
        int count = 0;
        for (char c : base32.toCharArray()) {
            int val = BASE32_CHARS.indexOf(c);
            if (val < 0) continue;
            buffer <<= 5;
            buffer |= val;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                bytes[count++] = (byte) (buffer >> (bitsLeft - 8));
                bitsLeft -= 8;
            }
        }
        return bytes;
    }
}