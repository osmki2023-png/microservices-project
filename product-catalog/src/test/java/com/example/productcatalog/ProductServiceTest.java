package com.example.productcatalog;

import org.junit.jupiter.api.BeforeEach;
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

/**
 * Unit tests for the service layer. The repository (and MySQL) is mocked,
 * so the tests do not need a database and pass in GitHub Actions.
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    private Product laptop;

    @BeforeEach
    void setUp() {
        laptop = new Product(1L, "Laptop Pro", new BigDecimal("1500.99"), LocalDate.now().plusDays(5));
    }

    // ---------- GET all ----------
    @Test
    void getAllProducts_returnsList() {
        when(productRepository.findAll()).thenReturn(List.of(laptop));

        List<Product> result = productService.getAllProducts();

        assertEquals(1, result.size());
        assertEquals("Laptop Pro", result.get(0).getName());
    }

    @Test
    void getAllProducts_emptyDatabase_returnsEmptyList() {
        when(productRepository.findAll()).thenReturn(List.of());

        assertTrue(productService.getAllProducts().isEmpty());
    }

    // ---------- GET by ID ----------
    @Test
    void getProductById_existing_returnsProduct() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(laptop));

        Optional<Product> result = productService.getProductById(1L);

        assertTrue(result.isPresent());
        assertEquals(new BigDecimal("1500.99"), result.get().getPrice());
    }

    @Test
    void getProductById_notExisting_returnsEmpty() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertTrue(productService.getProductById(99L).isEmpty());
    }

    // ---------- POST ----------
    @Test
    void createProduct_withoutDueDate_setsDueDatePlus5Days() {
        Product input = new Product(null, "Wireless Mouse", new BigDecimal("49.50"));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(2L);
            return p;
        });

        Product created = productService.createProduct(input);

        assertEquals(2L, created.getId());
        assertEquals(LocalDate.now().plusDays(5), created.getDueDate());
        verify(productRepository).save(input);
    }

    @Test
    void createProduct_repositoryFails_throwsException() {
        Product input = new Product(null, null, null);
        when(productRepository.save(any(Product.class)))
                .thenThrow(new IllegalArgumentException("name must not be null"));

        assertThrows(IllegalArgumentException.class, () -> productService.createProduct(input));
    }

    // ---------- PUT ----------
    @Test
    void updateProduct_existing_updatesFields() {
        Product changes = new Product(null, "Laptop Pro 2", new BigDecimal("1700.00"));
        when(productRepository.findById(1L)).thenReturn(Optional.of(laptop));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<Product> result = productService.updateProduct(1L, changes);

        assertTrue(result.isPresent());
        assertEquals("Laptop Pro 2", result.get().getName());
        assertEquals(new BigDecimal("1700.00"), result.get().getPrice());
    }

    @Test
    void updateProduct_notExisting_returnsEmptyAndDoesNotSave() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        Optional<Product> result = productService.updateProduct(99L, laptop);

        assertTrue(result.isEmpty());
        verify(productRepository, never()).save(any());
    }

    // ---------- DELETE ----------
    @Test
    void deleteProduct_existing_returnsTrue() {
        when(productRepository.existsById(1L)).thenReturn(true);

        assertTrue(productService.deleteProduct(1L));
        verify(productRepository).deleteById(1L);
    }

    @Test
    void deleteProduct_notExisting_returnsFalse() {
        when(productRepository.existsById(99L)).thenReturn(false);

        assertFalse(productService.deleteProduct(99L));
        verify(productRepository, never()).deleteById(any());
    }
}
