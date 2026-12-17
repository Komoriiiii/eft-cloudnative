package cl.duoc.cloudnative.bff.controller;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/bff")
public class BffController {

    private final RestClient http;

    @Value("${app.services.events-url}")
    private String eventsUrl;

    @Value("${app.services.orders-url}")
    private String ordersUrl;

    public BffController(RestClient.Builder builder) {
        this.http = builder.build();
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "service", "ms-bff",
                "status", "UP",
                "eventsTarget", eventsUrl,
                "ordersTarget", ordersUrl
        );
    }

    @GetMapping("/events")
    public ResponseEntity<String> listEvents(
            @RequestHeader(value = "Authorization", required = false) String auth) {
        return getJson(eventsUrl + "/api/v1/events", auth);
    }

    @GetMapping("/events/{id}")
    public ResponseEntity<String> getEvent(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String auth) {
        return getJson(eventsUrl + "/api/v1/events/" + id, auth);
    }

    @PostMapping(value = "/events", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> createEvent(
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "Authorization", required = false) String auth) {
        return postJson(eventsUrl + "/api/v1/events", body, auth);
    }

    @PostMapping(value = "/events/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<String> uploadEventImage(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @RequestHeader(value = "Authorization", required = false) String auth) throws Exception {
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        ByteArrayResource resource = new ByteArrayResource(file.getBytes()) {
            @Override
            public String getFilename() {
                return file.getOriginalFilename() != null ? file.getOriginalFilename() : "afiche.png";
            }
        };
        form.add("file", resource);
        RestClient.RequestBodySpec spec = http.post()
                .uri(eventsUrl + "/api/v1/events/" + id + "/image")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(form);
        if (auth != null && !auth.isBlank()) {
            spec = spec.header("Authorization", auth);
        }
        return spec.retrieve().toEntity(String.class);
    }

    @GetMapping("/events/{id}/image")
    public ResponseEntity<byte[]> downloadEventImage(@PathVariable Long id) {
        return http.get()
                .uri(eventsUrl + "/api/v1/events/" + id + "/image")
                .retrieve()
                .toEntity(byte[].class);
    }

    @GetMapping("/queue/status")
    public ResponseEntity<String> queueStatus(
            @RequestHeader(value = "Authorization", required = false) String auth) {
        return getJson(ordersUrl + "/api/v1/queue/status", auth);
    }

    @PostMapping(value = "/tickets/produce", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> producePurchase(
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "Authorization", required = false) String auth) {
        return postJson(ordersUrl + "/api/v1/queue/produce", body, auth);
    }

    @PostMapping("/tickets/consume")
    public ResponseEntity<String> consumePurchase(
            @RequestHeader(value = "Authorization", required = false) String auth) {
        return postJson(ordersUrl + "/api/v1/queue/consume", Map.of(), auth);
    }

    /**
     * Orquesta el flujo completo en 1 llamada: encola la compra y consume inmediatamente
     * devolviendo el resumen final (evento, entradas, precio unitario, total, comprobante).
     */
    @PostMapping(value = "/tickets/purchase", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> purchaseNow(
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "Authorization", required = false) String auth) {
        postJson(ordersUrl + "/api/v1/queue/produce", body, auth);
        return postJson(ordersUrl + "/api/v1/queue/consume", Map.of(), auth);
    }

    @GetMapping("/orders")
    public ResponseEntity<String> listOrders(
            @RequestHeader(value = "Authorization", required = false) String auth) {
        return getJson(ordersUrl + "/api/v1/orders", auth);
    }

    @GetMapping("/orders/{id}")
    public ResponseEntity<String> getOrder(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String auth) {
        return getJson(ordersUrl + "/api/v1/orders/" + id, auth);
    }

    @GetMapping(value = "/orders/{id}/receipt", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> getReceipt(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String auth) {
        return getJson(ordersUrl + "/api/v1/orders/" + id + "/receipt", auth);
    }

    private ResponseEntity<String> getJson(String uri, String auth) {
        RestClient.RequestHeadersSpec<?> spec = http.get().uri(uri);
        if (auth != null && !auth.isBlank()) {
            spec = spec.header("Authorization", auth);
        }
        return spec.retrieve().toEntity(String.class);
    }

    private ResponseEntity<String> postJson(String uri, Object body, String auth) {
        RestClient.RequestBodySpec spec = http.post()
                .uri(uri)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body);
        if (auth != null && !auth.isBlank()) {
            spec = spec.header("Authorization", auth);
        }
        return spec.retrieve().toEntity(String.class);
    }
}
