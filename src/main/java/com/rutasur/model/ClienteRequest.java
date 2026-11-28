package com.rutasur.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ClienteRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 120, message = "El nombre no debe exceder 120 caracteres")
        String nombre,

        @NotBlank(message = "La ciudad es obligatoria")
        @Size(max = 80, message = "La ciudad no debe exceder 80 caracteres")
        String ciudad,

        @NotBlank(message = "El DNI es obligatorio")
        @Pattern(regexp = "^[0-9]{8}$", message = "El DNI debe tener exactamente 8 dígitos numéricos")
        String dni,

        @NotBlank(message = "El número de celular es obligatorio")
        @Pattern(regexp = "^[0-9]{9}$", message = "El número de celular debe tener exactamente 9 dígitos numéricos")
        String telefono,

        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email no tiene un formato válido")
        @Size(max = 150, message = "El email no debe exceder 150 caracteres")
        String email,

        @Size(max = 100, message = "La contraseña no debe exceder 100 caracteres")
        String password,

        @Pattern(regexp = "^(CLIENTE|ADMIN)$", message = "El rol debe ser CLIENTE o ADMIN")
        String rol
) {
}
