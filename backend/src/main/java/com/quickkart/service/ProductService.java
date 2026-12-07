package com.quickkart.service;

import com.quickkart.model.Product;
import com.quickkart.repo.ProductRepository;
import com.quickkart.web.Dtos.CreateProductRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;

@Service
public class ProductService {
    private final ProductRepository products;
    private final EventService events;

    public ProductService(ProductRepository products, EventService events) {
        this.products = products;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<Product> list() {
        return products.findAll(Sort.by("category", "name"));
    }

    @Transactional
    public Product create(CreateProductRequest r) {
        Product p = new Product();
        p.setName(r.name().trim());
        p.setCategory(r.category().trim());
        p.setEmoji(r.emoji() == null || r.emoji().isBlank() ? "📦" : r.emoji().trim());
        p.setPrice(r.price());
        p.setStock(r.stock());
        Product saved = products.save(p);
        events.publish("product-created", Map.of("id", saved.getId(), "name", saved.getName()));
        return saved;
    }

    @Transactional
    public Product restock(Long id, int qty) {
        if (qty < 1 || qty > 1000) throw ApiException.badRequest("Restock quantity must be between 1 and 1000");
        Product p = products.findForUpdate(id).orElseThrow(() -> ApiException.notFound("Product " + id + " not found"));
        p.setStock(p.getStock() + qty);
        events.publish("stock-updated", Map.of("id", p.getId(), "name", p.getName(), "stock", p.getStock()));
        return p;
    }
}
