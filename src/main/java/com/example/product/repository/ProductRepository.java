package com.example.product.repository;

import com.example.product.Product;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory product repository. Products are kept in insertion order and
 * looked up by ID. Covers four categories and includes both available and
 * unavailable products.
 */
public class ProductRepository {

    private final Map<Integer, Product> products = new LinkedHashMap<>();

    public ProductRepository() {
        add(product(101, "Wireless Headphones",
                "Over-ear Bluetooth headphones with active noise cancelling",
                2499.90, true, "Electronics", 4.6f));
        add(product(102, "Mechanical Keyboard",
                "Tenkeyless keyboard with hot-swappable switches",
                1899.00, true, "Electronics", 4.4f));
        add(product(103, "4K Monitor",
                "27-inch IPS monitor, 3840x2160, USB-C",
                8999.00, false, "Electronics", 4.7f));
        add(product(104, "Clean Architecture",
                "Robert C. Martin - a guide to software structure and design",
                749.50, true, "Books", 4.5f));
        add(product(105, "Designing Data-Intensive Applications",
                "Martin Kleppmann - reliable, scalable, maintainable systems",
                1120.00, false, "Books", 4.9f));
        add(product(106, "Ceramic Coffee Mug",
                "350 ml handmade ceramic mug, dishwasher safe",
                189.90, true, "Home", 4.2f));
        add(product(107, "LED Desk Lamp",
                "Dimmable desk lamp with adjustable colour temperature",
                649.00, true, "Home", 4.3f));
        add(product(108, "Leather Wallet",
                "Slim genuine-leather card wallet",
                399.99, true, "Accessories", 4.1f));
        add(product(109, "Laptop Sleeve",
                "15.6-inch padded neoprene laptop sleeve",
                299.00, false, "Accessories", 3.9f));
    }

    private static Product product(int id, String name, String description,
                                   double price, boolean available,
                                   String category, float rating) {
        return Product.newBuilder()
                .setProductId(id)
                .setName(name)
                .setDescription(description)
                .setPrice(price)
                .setAvailable(available)
                .setCategory(category)
                .setRating(rating)
                .build();
    }

    private void add(Product product) {
        products.put(product.getProductId(), product);
    }

    public Optional<Product> findById(int productId) {
        return Optional.ofNullable(products.get(productId));
    }

    public List<Product> findAll() {
        return List.copyOf(products.values());
    }

    public List<Product> findAvailable() {
        return products.values().stream()
                .filter(Product::getAvailable)
                .toList();
    }
}
