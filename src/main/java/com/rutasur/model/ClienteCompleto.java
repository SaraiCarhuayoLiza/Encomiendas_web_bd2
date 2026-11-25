package com.rutasur.model;

public record ClienteCompleto(
        Integer id,
        String nombre,
        String ciudad,
        String dni,
        String telefono,
        String email,
        String rol
) {
}
