package cl.duoc.cloudnative.events.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventRequest(
        @NotBlank(message = "El nombre del evento es obligatorio")
        @Size(max = 150)
        String nombre,

        @Size(max = 500)
        String descripcion,

        @NotNull(message = "La fecha del evento es obligatoria")
        LocalDateTime fechaEvento,

        @NotBlank(message = "La ubicacion es obligatoria")
        @Size(max = 200)
        String ubicacion,

        @NotNull(message = "El precio es obligatorio")
        @DecimalMin(value = "0.0", inclusive = true, message = "El precio no puede ser negativo")
        BigDecimal precio,

        @NotNull(message = "La cantidad de entradas disponibles es obligatoria")
        @Min(value = 0, message = "Las entradas disponibles no pueden ser negativas")
        Integer entradasDisponibles
) {}
