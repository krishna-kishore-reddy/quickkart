package com.quickkart.config;

import com.quickkart.model.OrderStatus;
import com.quickkart.model.Product;
import com.quickkart.repo.OrderRepository;
import com.quickkart.repo.ProductRepository;
import com.quickkart.service.OrderService;
import com.quickkart.web.Dtos.CreateOrderRequest;
import com.quickkart.web.Dtos.OrderDto;
import com.quickkart.web.Dtos.OrderItemReq;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Loads demo data on first start so the dashboard isn't empty. */
@Component
public class DataSeeder implements CommandLineRunner {
    private final ProductRepository products;
    private final OrderRepository orders;
    private final OrderService orderService;

    public DataSeeder(ProductRepository products, OrderRepository orders, OrderService orderService) {
        this.products = products;
        this.orders = orders;
        this.orderService = orderService;
    }

    @Override
    public void run(String... args) {
        if (products.count() > 0) return;

        List<Product> ps = products.saveAll(List.of(
                product("Wireless Earbuds", "Electronics", "🎧", 2499, 25),
                product("Smart Watch", "Electronics", "⌚", 4999, 15),
                product("Mechanical Keyboard", "Electronics", "⌨️", 3499, 12),
                product("Running Shoes", "Fashion", "👟", 2999, 30),
                product("Travel Backpack", "Fashion", "🎒", 1799, 40),
                product("Coffee Beans 1kg", "Grocery", "☕", 899, 50),
                product("Yoga Mat", "Fitness", "🧘", 1199, 4),
                product("Desk Lamp", "Home", "💡", 1499, 3)));

        seed("Aarav Sharma", 6, List.of(OrderStatus.PACKED, OrderStatus.SHIPPED, OrderStatus.DELIVERED), ps.get(0), 1, ps.get(3), 1);
        seed("Diya Patel", 5, List.of(OrderStatus.PACKED, OrderStatus.SHIPPED, OrderStatus.DELIVERED), ps.get(1), 1, ps.get(5), 2);
        seed("Rohan Mehta", 3, List.of(OrderStatus.PACKED, OrderStatus.SHIPPED), ps.get(2), 1, ps.get(4), 1);
        seed("Ananya Iyer", 2, List.of(OrderStatus.PACKED), ps.get(3), 2, ps.get(5), 1);
        seed("Kabir Singh", 1, List.of(OrderStatus.CANCELLED), ps.get(1), 1, ps.get(0), 1);
        seed("Meera Nair", 0, List.of(), ps.get(0), 2, ps.get(4), 2);
        seed("Vikram Rao", 0, List.of(), ps.get(2), 1, ps.get(5), 3);
    }

    private Product product(String name, String category, String emoji, int price, int stock) {
        Product p = new Product();
        p.setName(name);
        p.setCategory(category);
        p.setEmoji(emoji);
        p.setPrice(BigDecimal.valueOf(price));
        p.setStock(stock);
        return p;
    }

    private void seed(String customer, int daysAgo, List<OrderStatus> flow, Product a, int qa, Product b, int qb) {
        OrderDto dto = orderService.placeOrder(new CreateOrderRequest(customer,
                List.of(new OrderItemReq(a.getId(), qa), new OrderItemReq(b.getId(), qb))));
        for (OrderStatus s : flow) orderService.updateStatus(dto.id(), s);
        orders.findById(dto.id()).ifPresent(o -> {
            o.setCreatedAt(Instant.now().minus(daysAgo, ChronoUnit.DAYS));
            orders.save(o);
        });
    }
}
