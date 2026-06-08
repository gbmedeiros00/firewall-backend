package com.firewall.backend.dto.user;

public class UserProfileResponseDTO {
    
    private Long id;
    private String email;
    private Boolean hasCompletedOnboarding;

    public UserProfileResponseDTO() {}

    public UserProfileResponseDTO(Long id, String email, Boolean hasCompletedOnboarding) {
        this.id = id;
        this.email = email;
        this.hasCompletedOnboarding = hasCompletedOnboarding;
    }
    
    public Boolean getHasCompletedOnboarding() { return hasCompletedOnboarding; }
    public void setHasCompletedOnboarding(Boolean hasCompletedOnboarding) { this.hasCompletedOnboarding = hasCompletedOnboarding; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}