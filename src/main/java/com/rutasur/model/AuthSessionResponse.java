package com.rutasur.model;

public record AuthSessionResponse(
        boolean autenticado,
        String rol,
        Integer clienteId,
        String nombre,
        String ciudad,
        String email
) {
    public static AuthSessionResponse anonimo() {
        return new AuthSessionResponse(false, null, null, null, null, null);
    }
}
