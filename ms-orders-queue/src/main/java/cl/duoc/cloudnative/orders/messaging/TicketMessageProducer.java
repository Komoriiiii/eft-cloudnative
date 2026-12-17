package cl.duoc.cloudnative.orders.messaging;

import cl.duoc.cloudnative.orders.dto.OrderDtos.PurchaseQueueRequest;
import cl.duoc.cloudnative.orders.dto.OrderDtos.QueueProduceResponse;
import cl.duoc.cloudnative.orders.dto.OrderDtos.TicketPurchaseMessage;
import java.time.LocalDateTime;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class TicketMessageProducer {

    private static final Logger log = LoggerFactory.getLogger(TicketMessageProducer.class);

    private final RabbitTemplate rabbitTemplate;

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.routing-key}")
    private String routingKey;

    @Value("${app.rabbitmq.queue}")
    private String queueName;

    public TicketMessageProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public QueueProduceResponse enqueuePurchase(PurchaseQueueRequest req) {
        String messageId = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();
        String email = (req.compradorEmail() == null || req.compradorEmail().isBlank())
                ? "cliente@duocuc.cl" : req.compradorEmail();

        TicketPurchaseMessage payload = new TicketPurchaseMessage(
                messageId, req.eventoId(), req.cantidad(), email, now);

        rabbitTemplate.convertAndSend(exchange, routingKey, payload);
        log.info("Mensaje ENCOLADO en {} [messageId={}, eventoId={}, cantidad={}]",
                queueName, messageId, req.eventoId(), req.cantidad());

        return new QueueProduceResponse("ENQUEUED", queueName, messageId,
                req.eventoId(), req.cantidad(), email, now);
    }
}
