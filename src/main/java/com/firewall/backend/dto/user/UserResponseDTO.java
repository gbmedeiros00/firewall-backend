package com.firewall.backend.dto.user;

import com.firewall.backend.models.UserModel;

public record UserResponseDTO(
    Long id,
    String email
) {
    public UserResponseDTO(UserModel user) {
        this(user.getId(), user.getEmail());
    }
}
