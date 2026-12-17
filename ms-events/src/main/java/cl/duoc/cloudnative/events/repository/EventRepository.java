package cl.duoc.cloudnative.events.repository;

import cl.duoc.cloudnative.events.model.EventEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EventRepository extends JpaRepository<EventEntity, Long> {

    List<EventEntity> findByActivoOrderByFechaEventoAsc(Integer activo);

    Optional<EventEntity> findByIdAndActivo(Long id, Integer activo);
}
