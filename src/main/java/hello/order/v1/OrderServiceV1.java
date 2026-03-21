package hello.order.v1;

import hello.order.OrderService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
public class OrderServiceV1 implements OrderService {
    private AtomicInteger stock = new AtomicInteger(100);
    private final MeterRegistry registry;

    public OrderServiceV1(MeterRegistry registry) {
        this.registry = registry;
    }
    @Override
    public void order() {
        log.info("order");
        Counter.builder("my.order")
                .tag("class", this.getClass().getName())
                .tag("method", "order")
                .description("order")
                .register(registry).increment();
        stock.decrementAndGet();
    }

    @Override
    public void cancel() {
        log.info("cancel");
        Counter.builder("my.cancel")
                .tag("class", this.getClass().getName())
                .tag("method", "cancel")
                .description("order")
                .register(registry).increment();
        stock.incrementAndGet();
    }

    @Override
    public AtomicInteger getStock() {
        return stock;
    }
}
