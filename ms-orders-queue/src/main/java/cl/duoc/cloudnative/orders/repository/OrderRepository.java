package cl.duoc.cloudnative.orders.repository;

import cl.duoc.cloudnative.orders.model.OrderEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {
    List<OrderEntity> findAllByOrderByCreadoEnDesc();
}
