package com.rutasur.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public record EncomiendaUpdateRequest(
        @NotBlank(message = "El estado es obligatorio")
        @Pattern(regexp = "^(En origen|En tránsito|En destino|Entregado)$",
                message = "El estado debe ser 'En origen', 'En tránsito', 'En destino' o 'Entregado'")
        String estado,

        @NotNull(message = "El costo de envío es obligatorio")
        @DecimalMin(value = "0.0", inclusive = true, message = "El costo de envío no puede ser negativo")
        BigDecimal costoEnvio,

        @Pattern(regexp = "^(Ica|Lima|Arequipa|Cusco|Trujillo|Piura)$",
                message = "La agencia de origen debe ser Ica, Lima, Arequipa, Cusco, Trujillo o Piura")
        String agenciaOrigen
) {
}
