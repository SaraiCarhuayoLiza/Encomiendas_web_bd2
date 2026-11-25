package com.rutasur.model;

public record AuthUserRecord(
        Integer id,
        String nombre,
        String ciudad,
        String dni,
        String telefono,
        String email,
        String passwordHash,
        String rol
) {
}
