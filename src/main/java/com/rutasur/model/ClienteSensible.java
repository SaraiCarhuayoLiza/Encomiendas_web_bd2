package com.rutasur.model;

public record ClienteSensible(
        Integer id,
        String dni,
        String telefono,
        String email,
        String rol
) {
}
