package com.quickkart.service;

import com.quickkart.model.Order;
import com.quickkart.model.OrderStatus;
import com.quickkart.repo.OrderRepository;
import com.quickkart.repo.ProductRepository;
import com.quickkart.web.Dtos.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

@Service
public class DashboardService {
    private final OrderRepository orders;
    private final ProductRepository products;

    public DashboardService(OrderRepository orders, ProductRepository products) {
        this.orders = orders;
        this.products = products;
    }

    @Transactional(readOnly = true)
    public DashboardDto stats() {
        List<Order> all = orders.findAll();
        List<Order> active = all.stream().filter(o -> o.getStatus() != OrderStatus.CANCELLED).toList();

        BigDecimal revenue = active.stream().map(Order::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal avg = active.isEmpty() ? BigDecimal.ZERO
                : revenue.divide(BigDecimal.valueOf(active.size()), 2, RoundingMode.HALF_UP);

        Map<OrderStatus, Long> byStatus = new EnumMap<>(OrderStatus.class);
        for (OrderStatus s : OrderStatus.values()) byStatus.put(s, 0L);
        all.forEach(o -> byStatus.merge(o.getStatus(), 1L, Long::sum));
        long open = byStatus.get(OrderStatus.PLACED) + byStatus.get(OrderStatus.PACKED) + byStatus.get(OrderStatus.SHIPPED);

        Map<String, Integer> units = new HashMap<>();
        active.forEach(o -> o.getItems().forEach(i -> units.merge(i.getProductName(), i.getQuantity(), Integer::sum)));
        List<TopProduct> top = units.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(5)
                .map(e -> new TopProduct(e.getKey(), e.getValue()))
                .toList();

        LocalDate today = LocalDate.now();
        Map<LocalDate, BigDecimal> perDay = new LinkedHashMap<>();
        for (int i = 6; i >= 0; i--) perDay.put(today.minusDays(i), BigDecimal.ZERO);
        for (Order o : active) {
            LocalDate d = o.getCreatedAt().atZone(ZoneId.systemDefault()).toLocalDate();
            if (perDay.containsKey(d)) perDay.merge(d, o.getTotal(), BigDecimal::add);
        }
        List<DayRevenue> last7 = perDay.entrySet().stream()
                .map(e -> new DayRevenue(e.getKey().toString(), e.getValue())).toList();

        return new DashboardDto(all.size(), revenue, avg, open, byStatus, top, last7,
                products.findByStockLessThanOrderByStockAsc(5));
    }
}
