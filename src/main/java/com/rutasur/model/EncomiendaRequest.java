package com.rutasur.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record EncomiendaRequest(
        Integer remitenteId,

        @NotBlank(message = "El nombre del destinatario es obligatorio")
        @Size(max = 120, message = "El nombre del destinatario no debe exceder 120 caracteres")
        String destinatarioNombre,

        @NotBlank(message = "El DNI del destinatario es obligatorio")
        @Pattern(regexp = "^[0-9]{8}$", message = "El DNI del destinatario debe tener exactamente 8 dígitos numéricos")
        String destinatarioDni,

        @NotBlank(message = "La descripción del paquete es obligatoria")
        @Size(max = 255, message = "La descripción no debe exceder 255 caracteres")
        String descripcionPaquete,

        @NotBlank(message = "La ciudad de destino es obligatoria")
        @Size(max = 80, message = "La ciudad de destino no debe exceder 80 caracteres")
        String ciudadDestino,

        @DecimalMin(value = "0.0", inclusive = true, message = "El costo de envío no puede ser negativo")
        BigDecimal costoEnvio,

        @NotBlank(message = "La agencia de origen es obligatoria")
        @Pattern(regexp = "^(Ica|Lima|Arequipa|Cusco|Trujillo|Piura)$",
                message = "La agencia de origen debe ser Ica, Lima, Arequipa, Cusco, Trujillo o Piura")
        String agenciaOrigen,

        @Pattern(regexp = "^(sobre|pequeno|mediano|grande)$",
                message = "El tipo de paquete debe ser sobre, pequeno, mediano o grande")
        String tipoPaquete
) {
}
