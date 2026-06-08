package com.firewall.backend.services;

import org.springframework.stereotype.Service;

import java.util.*;

import com.firewall.backend.dto.CredentialIssue;
import com.firewall.backend.dto.VaultHealthReport;
import com.firewall.backend.dto.CredentialDTO;

@Service
public class VaultHealthService {

    private final PwnedPasswordService pwnedPasswordService;

    public VaultHealthService(PwnedPasswordService pwnedPasswordService) {
        this.pwnedPasswordService = pwnedPasswordService;
    }

    public VaultHealthReport analyzeVault(List<CredentialDTO> credentials) {
        VaultHealthReport report = new VaultHealthReport();
        Map<String, List<CredentialDTO>> passwordMap = new HashMap<>();

        for (CredentialDTO cred : credentials) {
            String plainPassword = cred.password();
            if (plainPassword == null) continue;

            if (isWeakPassword(plainPassword)) {
                report.addIssue(new CredentialIssue(cred.id(), cred.title(), cred.username(), "WEAK", "A senha não atende aos requisitos mínimos de força."));
            }

            var pwnedResult = pwnedPasswordService.checkPassword(plainPassword);
            if (pwnedResult.isPwned()) {
                report.addIssue(new CredentialIssue(cred.id(), cred.title(), cred.username(), "PWNED", "Senha exposta em " + pwnedResult.occurrences() + " vazamentos de terceiros."));
            }

            String hash = Integer.toHexString(plainPassword.hashCode());
            passwordMap.computeIfAbsent(hash, k -> new ArrayList<>()).add(cred);
        }

        for (List<CredentialDTO> reusedGroup : passwordMap.values()) {
            if (reusedGroup.size() > 1) {
                for (CredentialDTO cred : reusedGroup) {
                    report.addIssue(new CredentialIssue(cred.id(), cred.title(), cred.username(), "REUSED", "Esta senha está sendo reutilizada em " + reusedGroup.size() + " contas."));
                }
            }
        }

        report.calculateScore(credentials.size());
        return report;
    }

    private boolean isWeakPassword(String password) {
        return password.length() < 8 || !password.matches(".*\\d.*") || !password.matches(".*[a-zA-Z].*");
    }
}