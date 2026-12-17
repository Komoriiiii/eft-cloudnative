package cl.duoc.cloudnative.events.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ReserveRequest(
        @NotNull(message = "La cantidad a reservar es obligatoria")
        @Min(value = 1, message = "La cantidad minima es 1")
        Integer cantidad
) {}
