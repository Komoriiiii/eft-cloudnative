package cl.duoc.cloudnative.orders.messaging;

import cl.duoc.cloudnative.orders.dto.OrderDtos.ExternalEventDto;
import cl.duoc.cloudnative.orders.dto.OrderDtos.OrderSummaryResponse;
import cl.duoc.cloudnative.orders.dto.OrderDtos.TicketPurchaseMessage;
import cl.duoc.cloudnative.orders.model.OrderEntity;
import cl.duoc.cloudnative.orders.repository.OrderRepository;
import cl.duoc.cloudnative.orders.service.ReceiptStorageService;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class TicketMessageConsumer {

    private static final Logger log = LoggerFactory.getLogger(TicketMessageConsumer.class);

    private final RabbitTemplate rabbitTemplate;
    private final OrderRepository orderRepository;
    private final ReceiptStorageService receiptStorage;
    private final RestClient restClient;

    @Value("${app.rabbitmq.queue}")
    private String queueName;

    @Value("${app.events-service.url}")
    private String eventsServiceUrl;

    @Value("${app.rabbitmq.auto-consume:false}")
    private boolean autoConsume;

    public TicketMessageConsumer(
            RabbitTemplate rabbitTemplate,
            OrderRepository orderRepository,
            ReceiptStorageService receiptStorage,
            RestClient.Builder restClientBuilder) {
        this.rabbitTemplate = rabbitTemplate;
        this.orderRepository = orderRepository;
        this.receiptStorage = receiptStorage;
        this.restClient = restClientBuilder.build();
    }

    /**
     * Listener asincrono opcional: solo procesa automaticamente cuando
     * RABBITMQ_AUTO_CONSUME=true. Por defecto es false para poder demostrar
     * en Postman/video el flujo separado: producir -> ver en cola -> consumir.
     */
    @RabbitListener(queues = "${app.rabbitmq.queue}", autoStartup = "${app.rabbitmq.auto-consume:false}")
    public void onMessageAsync(TicketPurchaseMessage message) {
        if (!autoConsume) {
            return;
        }
        processMessage(message, null);
    }

    /**
     * Consumo explicito bajo demanda desde el endpoint POST /api/v1/queue/consume.
     */
    public Optional<OrderSummaryResponse> consumeNextFromQueue(String authHeader) {
        Object raw = rabbitTemplate.receiveAndConvert(queueName, 1500L);
        if (raw == null) {
            return Optional.empty();
        }
        TicketPurchaseMessage msg = (TicketPurchaseMessage) raw;
        return Optional.of(processMessage(msg, authHeader));
    }

    public int getPendingMessageCount() {
        RabbitAdmin admin = new RabbitAdmin(rabbitTemplate.getConnectionFactory());
        Properties props = admin.getQueueProperties(queueName);
        if (props == null) {
            return 0;
        }
        Object count = props.get(RabbitAdmin.QUEUE_MESSAGE_COUNT);
        return count instanceof Integer i ? i : 0;
    }

    private OrderSummaryResponse processMessage(TicketPurchaseMessage msg, String authHeader) {
        log.info("Consumiendo mensaje de cola [messageId={}, eventoId={}, cantidad={}]",
                msg.messageId(), msg.eventoId(), msg.cantidad());

        RestClient.RequestBodySpec reqSpec = restClient.post()
                .uri(eventsServiceUrl + "/api/v1/events/{id}/reserve", msg.eventoId())
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("cantidad", msg.cantidad()));
        if (authHeader != null && !authHeader.isBlank()) {
            reqSpec = reqSpec.header("Authorization", authHeader);
        }

        ExternalEventDto evento = reqSpec.retrieve().body(ExternalEventDto.class);
        if (evento == null) {
            throw new IllegalStateException("No se pudo obtener respuesta de ms-events para evento " + msg.eventoId());
        }

        BigDecimal precioUnitario = evento.precio();
        BigDecimal total = precioUnitario.multiply(BigDecimal.valueOf(msg.cantidad()));

        OrderEntity order = new OrderEntity();
        order.setMessageId(msg.messageId());
        order.setEventoId(evento.id());
        order.setNombreEvento(evento.nombre());
        order.setFechaEvento(evento.fechaEvento());
        order.setCompradorEmail(msg.compradorEmail());
        order.setCantidad(msg.cantidad());
        order.setPrecioUnitario(precioUnitario);
        order.setTotal(total);
        order.setEstado("CONFIRMADA");

        order = orderRepository.save(order);

        OrderSummaryResponse draftSummary = toSummary(order);
        ReceiptStorageService.StoredReceipt receipt = receiptStorage.saveReceiptJson(order.getId(), draftSummary);
        order.setComprobanteKey(receipt.key());
        order.setComprobanteUrl(receipt.url());
        order = orderRepository.save(order);

        log.info("Orden CONFIRMADA id={} total={} comprobante={}", order.getId(), total, receipt.url());
        return toSummary(order);
    }

    public OrderSummaryResponse toSummary(OrderEntity o) {
        return new OrderSummaryResponse(
                o.getId(),
                o.getMessageId(),
                o.getEventoId(),
                o.getNombreEvento(),
                o.getFechaEvento(),
                o.getCompradorEmail(),
                o.getCantidad(),
                o.getPrecioUnitario(),
                o.getTotal(),
                o.getEstado(),
                o.getComprobanteUrl(),
                o.getCreadoEn()
        );
    }
}
