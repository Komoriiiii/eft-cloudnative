package cl.duoc.cloudnative.orders;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class OrdersQueueApplication {
    public static void main(String[] args) {
        SpringApplication.run(OrdersQueueApplication.class, args);
    }
}
