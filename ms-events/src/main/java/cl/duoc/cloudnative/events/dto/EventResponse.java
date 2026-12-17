package cl.duoc.cloudnative.events.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventResponse(
        Long id,
        String nombre,
        String descripcion,
        LocalDateTime fechaEvento,
        String ubicacion,
        BigDecimal precio,
        Integer entradasDisponibles,
        String imagenUrl,
        String imagenStorageKey,
        boolean activo,
        LocalDateTime creadoEn,
        LocalDateTime actualizadoEn
) {}
