package com.example.productcatalog;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * REST controller tests: HTTP statuses and JSON for all CRUD operations.
 * @WebMvcTest starts only the web layer, without a database.
 */
@WebMvcTest(ProductController.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductService productService;

    private final Product laptop =
            new Product(1L, "Laptop Pro", new BigDecimal("1500.99"), LocalDate.of(2026, 12, 5));

    // ---------- GET /products ----------
    @Test
    void getAll_returns200AndList() throws Exception {
        when(productService.getAllProducts()).thenReturn(List.of(laptop));

        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Laptop Pro"))
                .andExpect(jsonPath("$[0].dueDate").value("2026-12-05"));
    }

    @Test
    void getAll_empty_returns200AndEmptyArray() throws Exception {
        when(productService.getAllProducts()).thenReturn(List.of());

        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    // ---------- GET /products/{id} ----------
    @Test
    void getById_existing_returns200() throws Exception {
        when(productService.getProductById(1L)).thenReturn(Optional.of(laptop));

        mockMvc.perform(get("/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(1500.99));
    }

    @Test
    void getById_notExisting_returns404() throws Exception {
        when(productService.getProductById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/products/99"))
                .andExpect(status().isNotFound());
    }

    // ---------- POST /products ----------
    @Test
    void create_validBody_returns201() throws Exception {
        when(productService.createProduct(any(Product.class))).thenReturn(laptop);

        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Laptop Pro\",\"price\":1500.99}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void create_invalidJson_returns400() throws Exception {
        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ not valid json"))
                .andExpect(status().isBadRequest());
    }

    // ---------- PUT /products/{id} ----------
    @Test
    void update_existing_returns200() throws Exception {
        Product updated = new Product(1L, "Laptop Pro 2", new BigDecimal("1700.00"), laptop.getDueDate());
        when(productService.updateProduct(eq(1L), any(Product.class))).thenReturn(Optional.of(updated));

        mockMvc.perform(put("/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Laptop Pro 2\",\"price\":1700.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Laptop Pro 2"));
    }

    @Test
    void update_notExisting_returns404() throws Exception {
        when(productService.updateProduct(eq(99L), any(Product.class))).thenReturn(Optional.empty());

        mockMvc.perform(put("/products/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"price\":1.00}"))
                .andExpect(status().isNotFound());
    }

    // ---------- DELETE /products/{id} ----------
    @Test
    void delete_existing_returns204() throws Exception {
        when(productService.deleteProduct(1L)).thenReturn(true);

        mockMvc.perform(delete("/products/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void delete_notExisting_returns404() throws Exception {
        when(productService.deleteProduct(99L)).thenReturn(false);

        mockMvc.perform(delete("/products/99"))
                .andExpect(status().isNotFound());
    }
}
