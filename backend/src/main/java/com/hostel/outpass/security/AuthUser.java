package com.hostel.outpass.security;

import com.hostel.outpass.entity.Role;

/** The authenticated caller, taken from the JWT. Injected with @AuthenticationPrincipal. */
public record AuthUser(Long id, String email, Role role) {
}
