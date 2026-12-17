package cl.duoc.cloudnative.orders.controller;

import cl.duoc.cloudnative.orders.dto.OrderDtos.OrderSummaryResponse;
import cl.duoc.cloudnative.orders.dto.OrderDtos.PurchaseQueueRequest;
import cl.duoc.cloudnative.orders.dto.OrderDtos.QueueProduceResponse;
import cl.duoc.cloudnative.orders.messaging.TicketMessageConsumer;
import cl.duoc.cloudnative.orders.messaging.TicketMessageProducer;
import cl.duoc.cloudnative.orders.model.OrderEntity;
import cl.duoc.cloudnative.orders.repository.OrderRepository;
import cl.duoc.cloudnative.orders.service.ReceiptStorageService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class QueueOrdersController {

    private final TicketMessageProducer producer;
    private final TicketMessageConsumer consumer;
    private final OrderRepository orderRepository;
    private final ReceiptStorageService receiptStorage;

    @Value("${app.rabbitmq.queue}")
    private String queueName;

    public QueueOrdersController(
            TicketMessageProducer producer,
            TicketMessageConsumer consumer,
            OrderRepository orderRepository,
            ReceiptStorageService receiptStorage) {
        this.producer = producer;
        this.consumer = consumer;
        this.orderRepository = orderRepository;
        this.receiptStorage = receiptStorage;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("service", "ms-orders-queue", "status", "UP");
    }

    @GetMapping("/queue/status")
    public Map<String, Object> queueStatus() {
        return Map.of(
                "queue", queueName,
                "pendingMessages", consumer.getPendingMessageCount(),
                "status", "CONNECTED"
        );
    }

    @PostMapping("/queue/produce")
    public ResponseEntity<QueueProduceResponse> produce(@Valid @RequestBody PurchaseQueueRequest req) {
        QueueProduceResponse response = producer.enqueuePurchase(req);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @PostMapping("/queue/consume")
    public ResponseEntity<?> consume(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Optional<OrderSummaryResponse> summary = consumer.consumeNextFromQueue(authHeader);
        if (summary.isEmpty()) {
            return ResponseEntity.ok(Map.of(
                    "status", "EMPTY",
                    "queue", queueName,
                    "message", "No hay mensajes pendientes en la cola"
            ));
        }
        return ResponseEntity.ok(summary.get());
    }

    @GetMapping("/orders")
    public List<OrderSummaryResponse> listOrders() {
        return orderRepository.findAllByOrderByCreadoEnDesc().stream()
                .map(consumer::toSummary)
                .toList();
    }

    @GetMapping("/orders/{id}")
    public ResponseEntity<OrderSummaryResponse> getOrder(@PathVariable Long id) {
        return orderRepository.findById(id)
                .map(o -> ResponseEntity.ok(consumer.toSummary(o)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping(value = "/orders/{id}/receipt", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> getReceipt(@PathVariable Long id) {
        Optional<OrderEntity> opt = orderRepository.findById(id);
        if (opt.isEmpty() || opt.get().getComprobanteKey() == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(receiptStorage.readReceiptJson(opt.get().getComprobanteKey()));
    }
}
