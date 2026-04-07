package com.liviubiur.socialservice.infrastructure.web.dto;

public record ErrorResponse(
        int status,
        String error,
        String message,
        String path
) {}
