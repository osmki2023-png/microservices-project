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

@WebMvcTest(ProductController.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private ProductService service;

    private final Product laptop =
            new Product(1L, "Laptop Pro", new BigDecimal("1500.99"), LocalDate.of(2026, 12, 5));

    @Test
    void getAll() throws Exception {
        when(service.getAll()).thenReturn(List.of(laptop));

        mvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Laptop Pro"))
                .andExpect(jsonPath("$[0].dueDate").value("2026-12-05"));
    }

    @Test
    void getAll_empty() throws Exception {
        when(service.getAll()).thenReturn(List.of());

        mvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void getById_found() throws Exception {
        when(service.getById(1L)).thenReturn(Optional.of(laptop));

        mvc.perform(get("/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(1500.99));
    }

    @Test
    void getById_notFound() throws Exception {
        when(service.getById(99L)).thenReturn(Optional.empty());

        mvc.perform(get("/products/99")).andExpect(status().isNotFound());
    }

    @Test
    void create() throws Exception {
        when(service.create(any())).thenReturn(laptop);

        mvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Laptop Pro\",\"price\":1500.99}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void create_badJson() throws Exception {
        mvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void update_found() throws Exception {
        when(service.update(eq(1L), any())).thenReturn(Optional.of(laptop));

        mvc.perform(put("/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Laptop Pro\",\"price\":1500.99}"))
                .andExpect(status().isOk());
    }

    @Test
    void update_notFound() throws Exception {
        when(service.update(eq(99L), any())).thenReturn(Optional.empty());

        mvc.perform(put("/products/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"price\":1.00}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void delete_found() throws Exception {
        when(service.delete(1L)).thenReturn(true);

        mvc.perform(delete("/products/1")).andExpect(status().isNoContent());
    }

    @Test
    void delete_notFound() throws Exception {
        when(service.delete(99L)).thenReturn(false);

        mvc.perform(delete("/products/99")).andExpect(status().isNotFound());
    }
}
