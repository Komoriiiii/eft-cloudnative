package cl.duoc.cloudnative.orders.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class OrderDtos {

    public record PurchaseQueueRequest(
            @NotNull(message = "El eventoId es obligatorio") Long eventoId,
            @NotNull(message = "La cantidad es obligatoria") @Min(value = 1, message = "Minimo 1 entrada") Integer cantidad,
            @Email(message = "Correo invalido") String compradorEmail
    ) {}

    public record TicketPurchaseMessage(
            String messageId,
            Long eventoId,
            Integer cantidad,
            String compradorEmail,
            LocalDateTime enqueuedAt
    ) {}

    public record ExternalEventDto(
            Long id,
            String nombre,
            String descripcion,
            LocalDateTime fechaEvento,
            String ubicacion,
            BigDecimal precio,
            Integer entradasDisponibles
    ) {}

    public record QueueProduceResponse(
            String status,
            String queue,
            String messageId,
            Long eventoId,
            Integer cantidad,
            String compradorEmail,
            LocalDateTime enqueuedAt
    ) {}

    public record OrderSummaryResponse(
            Long orderId,
            String messageId,
            Long eventoId,
            String nombreEvento,
            LocalDateTime fechaEvento,
            String compradorEmail,
            Integer cantidad,
            BigDecimal precioUnitario,
            BigDecimal total,
            String estado,
            String comprobanteUrl,
            LocalDateTime creadoEn
    ) {}
}
