package com.example.productcatalog;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class ProductService {

    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    public List<Product> getAll() {
        return repository.findAll();
    }

    public Optional<Product> getById(Long id) {
        return repository.findById(id);
    }

    public Product create(Product product) {
        product.setId(null);
        if (product.getDueDate() == null) {
            product.setDueDate(LocalDate.now().plusDays(5));
        }
        return repository.save(product);
    }

    public Optional<Product> update(Long id, Product data) {
        return repository.findById(id).map(product -> {
            product.setName(data.getName());
            product.setPrice(data.getPrice());
            if (data.getDueDate() != null) {
                product.setDueDate(data.getDueDate());
            }
            return repository.save(product);
        });
    }

    public boolean delete(Long id) {
        if (!repository.existsById(id)) {
            return false;
        }
        repository.deleteById(id);
        return true;
    }
}
