package cl.duoc.cloudnative.events.controller;

import cl.duoc.cloudnative.events.dto.EventRequest;
import cl.duoc.cloudnative.events.dto.EventResponse;
import cl.duoc.cloudnative.events.dto.ReserveRequest;
import cl.duoc.cloudnative.events.service.EventService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
public class EventController {

    private final EventService svc;

    public EventController(EventService svc) {
        this.svc = svc;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("service", "ms-events", "status", "UP");
    }

    @GetMapping("/events")
    public List<EventResponse> listar() {
        return svc.findAllActive();
    }

    @GetMapping("/events/{id}")
    public EventResponse obtener(@PathVariable Long id) {
        return svc.findById(id);
    }

    @PostMapping("/events")
    public ResponseEntity<EventResponse> crear(@Valid @RequestBody EventRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(svc.create(req));
    }

    @PutMapping("/events/{id}")
    public EventResponse actualizar(@PathVariable Long id, @Valid @RequestBody EventRequest req) {
        return svc.update(id, req);
    }

    @DeleteMapping("/events/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        svc.deleteLogical(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/events/{id}/reserve")
    public EventResponse reservar(@PathVariable Long id, @Valid @RequestBody ReserveRequest req) {
        return svc.reserveTickets(id, req.cantidad());
    }

    @PostMapping(value = "/events/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public EventResponse subirImagen(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return svc.uploadImage(id, file);
    }

    @GetMapping("/events/{id}/image")
    public ResponseEntity<byte[]> descargarImagen(@PathVariable Long id) {
        byte[] data = svc.getEventImageBytes(id);
        String key = svc.getEventImageKey(id).toLowerCase();
        MediaType mt = key.endsWith(".png") ? MediaType.IMAGE_PNG
                : (key.endsWith(".jpg") || key.endsWith(".jpeg")) ? MediaType.IMAGE_JPEG
                : MediaType.APPLICATION_OCTET_STREAM;
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "max-age=3600")
                .contentType(mt)
                .body(data);
    }
}
