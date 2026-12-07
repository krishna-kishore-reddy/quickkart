package com.quickkart.web;

import com.quickkart.model.Product;
import com.quickkart.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductService service;

    public ProductController(ProductService service) { this.service = service; }

    @GetMapping
    public List<Product> list() { return service.list(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Product create(@Valid @RequestBody Dtos.CreateProductRequest req) { return service.create(req); }

    @PostMapping("/{id}/restock")
    public Product restock(@PathVariable Long id, @RequestParam int qty) { return service.restock(id, qty); }
}
