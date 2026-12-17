package cl.duoc.cloudnative.events.service;

import cl.duoc.cloudnative.events.dto.EventRequest;
import cl.duoc.cloudnative.events.dto.EventResponse;
import cl.duoc.cloudnative.events.exception.ResourceNotFoundException;
import cl.duoc.cloudnative.events.model.EventEntity;
import cl.duoc.cloudnative.events.repository.EventRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final CloudStorageService cloudStorageService;

    public EventService(EventRepository eventRepository, CloudStorageService cloudStorageService) {
        this.eventRepository = eventRepository;
        this.cloudStorageService = cloudStorageService;
    }

    @Transactional(readOnly = true)
    public List<EventResponse> findAllActive() {
        return eventRepository.findByActivoOrderByFechaEventoAsc(1)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public EventResponse findById(Long id) {
        EventEntity entity = getActiveEntity(id);
        return toResponse(entity);
    }

    @Transactional
    public EventResponse create(EventRequest request) {
        EventEntity entity = new EventEntity();
        applyRequest(entity, request);
        entity.setActivo(1);
        return toResponse(eventRepository.save(entity));
    }

    @Transactional
    public EventResponse update(Long id, EventRequest request) {
        EventEntity entity = getActiveEntity(id);
        applyRequest(entity, request);
        return toResponse(eventRepository.save(entity));
    }

    @Transactional
    public void deleteLogical(Long id) {
        EventEntity entity = getActiveEntity(id);
        entity.setActivo(0);
        eventRepository.save(entity);
    }

    @Transactional
    public EventResponse reserveTickets(Long id, int cantidad) {
        EventEntity entity = getActiveEntity(id);
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad de entradas debe ser mayor a cero");
        }
        if (entity.getEntradasDisponibles() < cantidad) {
            throw new IllegalArgumentException(
                    "Stock insuficiente para el evento '" + entity.getNombre()
                            + "'. Disponibles: " + entity.getEntradasDisponibles()
                            + ", solicitadas: " + cantidad
            );
        }
        entity.setEntradasDisponibles(entity.getEntradasDisponibles() - cantidad);
        return toResponse(eventRepository.save(entity));
    }

    @Transactional
    public EventResponse uploadImage(Long id, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("El archivo de imagen no puede estar vacio");
        }
        EventEntity entity = getActiveEntity(id);
        CloudStorageService.StoredObject stored = cloudStorageService.uploadEventImage(id, file);
        entity.setImagenStorageKey(stored.key());
        entity.setImagenUrl(stored.url());
        return toResponse(eventRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public byte[] getEventImageBytes(Long id) {
        EventEntity entity = getActiveEntity(id);
        if (entity.getImagenStorageKey() == null || entity.getImagenStorageKey().isBlank()) {
            throw new ResourceNotFoundException("El evento " + id + " no tiene imagen asociada");
        }
        return cloudStorageService.downloadObject(entity.getImagenStorageKey());
    }

    @Transactional(readOnly = true)
    public String getEventImageKey(Long id) {
        EventEntity entity = getActiveEntity(id);
        return entity.getImagenStorageKey() == null ? "" : entity.getImagenStorageKey();
    }

    private EventEntity getActiveEntity(Long id) {
        return eventRepository.findByIdAndActivo(id, 1)
                .orElseThrow(() -> new ResourceNotFoundException("Evento no encontrado con id: " + id));
    }

    private void applyRequest(EventEntity entity, EventRequest request) {
        entity.setNombre(request.nombre());
        entity.setDescripcion(request.descripcion());
        entity.setFechaEvento(request.fechaEvento());
        entity.setUbicacion(request.ubicacion());
        entity.setPrecio(request.precio());
        entity.setEntradasDisponibles(request.entradasDisponibles());
    }

    private EventResponse toResponse(EventEntity entity) {
        return new EventResponse(
                entity.getId(),
                entity.getNombre(),
                entity.getDescripcion(),
                entity.getFechaEvento(),
                entity.getUbicacion(),
                entity.getPrecio(),
                entity.getEntradasDisponibles(),
                entity.getImagenUrl(),
                entity.getImagenStorageKey(),
                Integer.valueOf(1).equals(entity.getActivo()),
                entity.getCreadoEn(),
                entity.getActualizadoEn()
        );
    }
}
