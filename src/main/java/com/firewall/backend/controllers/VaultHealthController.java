package com.firewall.backend.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

import com.firewall.backend.dto.VaultHealthReport;
import com.firewall.backend.dto.CredentialDTO;
import com.firewall.backend.dto.CredentialIssue;
import com.firewall.backend.services.CredentialService;
import com.firewall.backend.services.VaultHealthService;

@RestController
@RequestMapping("/api/vault")
public class VaultHealthController {

    @Autowired
    private VaultHealthService healthService;
    
    @Autowired
    private CredentialService credentialService;

    @GetMapping("/health")
    public ResponseEntity<VaultHealthReport> getHealthReport() {
        List<CredentialDTO> userCredentials = credentialService.findAllLoggedUserCredentials();
        VaultHealthReport report = healthService.analyzeVault(userCredentials);
        return ResponseEntity.ok(report);
    }

    @GetMapping("/health/pwned")
    public ResponseEntity<List<CredentialIssue>> getPwnedCredentials() {
        VaultHealthReport report = healthService.analyzeVault(credentialService.findAllLoggedUserCredentials());
        List<CredentialIssue> pwned = report.getIssues().stream().filter(i -> i.issueType().equals("PWNED")).collect(Collectors.toList());
        return ResponseEntity.ok(pwned);
    }

    @GetMapping("/health/weak")
    public ResponseEntity<List<CredentialIssue>> getWeakCredentials() {
        VaultHealthReport report = healthService.analyzeVault(credentialService.findAllLoggedUserCredentials());
        List<CredentialIssue> weak = report.getIssues().stream().filter(i -> i.issueType().equals("WEAK")).collect(Collectors.toList());
        return ResponseEntity.ok(weak);
    }

    @GetMapping("/health/reused")
    public ResponseEntity<List<CredentialIssue>> getReusedCredentials() {
        VaultHealthReport report = healthService.analyzeVault(credentialService.findAllLoggedUserCredentials());
        List<CredentialIssue> reused = report.getIssues().stream().filter(i -> i.issueType().equals("REUSED")).collect(Collectors.toList());
        return ResponseEntity.ok(reused);
    }
}