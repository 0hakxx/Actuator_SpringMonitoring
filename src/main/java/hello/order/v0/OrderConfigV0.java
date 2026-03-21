package hello.order.v0;

import hello.order.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.atomic.AtomicInteger;

@Configuration
public class OrderConfigV0 {
    @Bean
    public OrderService orderService() {
        return new OrderServiceV0();
    }
}
