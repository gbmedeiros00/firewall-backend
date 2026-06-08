package com.firewall.backend.dto;

public record CredentialIssue(Long credentialId, String title, String username, String issueType, String description) {
}