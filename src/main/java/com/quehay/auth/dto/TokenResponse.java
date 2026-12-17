package com.quehay.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "JWT para mandar en el header 'Authorization: Bearer <token>' a los endpoints /admin")
public record TokenResponse(String token) {
}
