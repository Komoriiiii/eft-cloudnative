package cl.duoc.cloudnative.events.config;

import cl.duoc.cloudnative.events.model.EventEntity;
import cl.duoc.cloudnative.events.repository.EventRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("dev")
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    CommandLineRunner seedEvents(EventRepository eventRepository) {
        return args -> {
            if (eventRepository.count() > 0) {
                return;
            }
            EventEntity e1 = new EventEntity();
            e1.setNombre("Cloud Native Summit Chile 2027");
            e1.setDescripcion("Conferencia anual de arquitectura de microservicios, Kubernetes, Spring Boot y AWS.");
            e1.setFechaEvento(LocalDateTime.of(2027, 3, 18, 9, 0));
            e1.setUbicacion("Centro de Eventos CasaPiedra, Santiago");
            e1.setPrecio(new BigDecimal("45000.00"));
            e1.setEntradasDisponibles(250);

            EventEntity e2 = new EventEntity();
            e2.setNombre("Festival Indie Valparaiso");
            e2.setDescripcion("Jornada musical al aire libre con bandas nacionales y food trucks locales.");
            e2.setFechaEvento(LocalDateTime.of(2027, 4, 5, 16, 0));
            e2.setUbicacion("Parque Cultural de Valparaiso");
            e2.setPrecio(new BigDecimal("25000.00"));
            e2.setEntradasDisponibles(500);

            EventEntity e3 = new EventEntity();
            e3.setNombre("Workshop Intensivo de RabbitMQ y Kafka");
            e3.setDescripcion("Taller practico de mensajeria asincrona, colas de trabajo y patrones event-driven en Java.");
            e3.setFechaEvento(LocalDateTime.of(2027, 4, 22, 10, 0));
            e3.setUbicacion("Auditorio Duoc UC Antonio Varas");
            e3.setPrecio(new BigDecimal("18000.00"));
            e3.setEntradasDisponibles(80);

            EventEntity e4 = new EventEntity();
            e4.setNombre("Noche de Stand-Up Tecnologico");
            e4.setDescripcion("Comedia en vivo enfocada en la vida diaria de desarrolladores y equipos DevOps.");
            e4.setFechaEvento(LocalDateTime.of(2027, 5, 10, 20, 30));
            e4.setUbicacion("Teatro Nescafe de las Artes");
            e4.setPrecio(new BigDecimal("15000.00"));
            e4.setEntradasDisponibles(180);

            eventRepository.saveAll(List.of(e1, e2, e3, e4));
            log.info("Datos iniciales de eventos cargados en perfil dev (4 eventos).");
        };
    }
}
