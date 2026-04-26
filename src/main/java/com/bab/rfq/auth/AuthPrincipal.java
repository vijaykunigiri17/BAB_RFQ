package com.bab.rfq.auth;

public record AuthPrincipal(Long userId, String email, String name, Role role) {
}
