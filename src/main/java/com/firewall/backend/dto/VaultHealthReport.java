package com.firewall.backend.dto;

import java.util.ArrayList;
import java.util.List;

public class VaultHealthReport {
    private int score;
    private List<CredentialIssue> issues = new ArrayList<>();

    public void addIssue(CredentialIssue issue) { this.issues.add(issue); }
    public List<CredentialIssue> getIssues() { return issues; }
    public int getScore() { return score; }

    public void calculateScore(int totalCredentials) {
        if (totalCredentials == 0) {
            this.score = 100;
            return;
        }
        
        // Punição: reduz a pontuação para contas únicas vulneráveis
        long uniqueIssuesCount = issues.stream().map(CredentialIssue::credentialId).distinct().count();
        double penaltyRatio = (double) uniqueIssuesCount / totalCredentials;
        
        this.score = (int) Math.max(0, 100 - (penaltyRatio * 100));
    }
}