package com.example.productcatalog;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository repository;

    @InjectMocks
    private ProductService service;

    private final Product laptop = new Product(1L, "Laptop Pro", new BigDecimal("1500.99"), LocalDate.now());

    @Test
    void getAll() {
        when(repository.findAll()).thenReturn(List.of(laptop));
        assertEquals(1, service.getAll().size());
    }

    @Test
    void getAll_empty() {
        when(repository.findAll()).thenReturn(List.of());
        assertTrue(service.getAll().isEmpty());
    }

    @Test
    void getById_found() {
        when(repository.findById(1L)).thenReturn(Optional.of(laptop));
        assertEquals("Laptop Pro", service.getById(1L).get().getName());
    }

    @Test
    void getById_notFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        assertTrue(service.getById(99L).isEmpty());
    }

    @Test
    void create_setsDueDate() {
        Product mouse = new Product(null, "Wireless Mouse", new BigDecimal("49.50"), null);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Product saved = service.create(mouse);

        assertEquals(LocalDate.now().plusDays(5), saved.getDueDate());
    }

    @Test
    void create_saveFails() {
        when(repository.save(any())).thenThrow(new IllegalArgumentException());
        assertThrows(IllegalArgumentException.class,
                () -> service.create(new Product(null, null, null, null)));
    }

    @Test
    void update_found() {
        Product data = new Product(null, "Laptop Pro 2", new BigDecimal("1700.00"), null);
        when(repository.findById(1L)).thenReturn(Optional.of(laptop));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Product updated = service.update(1L, data).get();

        assertEquals("Laptop Pro 2", updated.getName());
        assertEquals(new BigDecimal("1700.00"), updated.getPrice());
    }

    @Test
    void update_notFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertTrue(service.update(99L, laptop).isEmpty());
        verify(repository, never()).save(any());
    }

    @Test
    void delete_found() {
        when(repository.existsById(1L)).thenReturn(true);

        assertTrue(service.delete(1L));
        verify(repository).deleteById(1L);
    }

    @Test
    void delete_notFound() {
        when(repository.existsById(99L)).thenReturn(false);

        assertFalse(service.delete(99L));
        verify(repository, never()).deleteById(any());
    }
}
