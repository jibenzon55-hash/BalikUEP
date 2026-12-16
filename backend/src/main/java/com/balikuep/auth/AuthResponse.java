package com.balikuep.auth;

public record AuthResponse(String token, UserResponse user) {
}
