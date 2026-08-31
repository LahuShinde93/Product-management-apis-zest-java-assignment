package com.zest.assignment.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zest.assignment.apis.request.ItemRequest;
import com.zest.assignment.apis.request.ProductCreateRequest;
import com.zest.assignment.dao.ItemRepository;
import com.zest.assignment.dao.ProductRepository;
import com.zest.assignment.models.Item;
import com.zest.assignment.models.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ProductIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ItemRepository itemRepository;

    @BeforeEach
    void setUp() {
        itemRepository.deleteAll();
        productRepository.deleteAll();
    }

    @Test
    @DisplayName("Integration Test: Create Product with SUPER_ADMIN role")
    @WithMockUser(username = "SuperAdmin", roles = {"SUPER_ADMIN"})
    void testCreateProduct_Success() throws Exception {
        ProductCreateRequest request = new ProductCreateRequest();
        request.setProductName("Gaming Laptop");
        ItemRequest itemRequest = new ItemRequest();
        itemRequest.setQuantity(15);
        request.setItems(Collections.singletonList(itemRequest));

        mockMvc.perform(post("/api/v1/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.productName").value("Gaming Laptop"))
                .andExpect(jsonPath("$.createdBy").value("SuperAdmin"))
                .andExpect(jsonPath("$.items[0].quantity").value(15));
    }

    @Test
    @DisplayName("Integration Test: Create Product without ADMIN role returns 403")
    @WithMockUser(username = "regularUser", roles = {"USER"})
    void testCreateProduct_Forbidden() throws Exception {
        ProductCreateRequest request = new ProductCreateRequest();
        request.setProductName("Unauthorized Product");
        ItemRequest itemRequest = new ItemRequest();
        itemRequest.setQuantity(5);
        request.setItems(Collections.singletonList(itemRequest));

        mockMvc.perform(post("/api/v1/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Integration Test: Get All Products with Pagination")
    @WithMockUser(username = "anyUser", roles = {"USER"})
    void testGetAllProducts() throws Exception {
        Product product = Product.builder()
                .productName("Mechanical Keyboard")
                .createdBy("admin")
                .createdOn(LocalDateTime.now())
                .modifiedBy("admin")
                .modifiedOn(LocalDateTime.now())
                .items(new ArrayList<>())
                .build();
        productRepository.save(product);

        mockMvc.perform(get("/api/v1/products?page=0&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].productName").value("Mechanical Keyboard"));
    }

    @Test
    @DisplayName("Integration Test: Delete Product with SUPER_ADMIN role")
    @WithMockUser(username = "SuperAdmin", roles = {"SUPER_ADMIN"})
    void testDeleteProduct_Success() throws Exception {
        Product product = Product.builder()
                .productName("To be deleted")
                .createdBy("admin")
                .createdOn(LocalDateTime.now())
                .items(new ArrayList<>())
                .build();
        Product saved = productRepository.save(product);

        mockMvc.perform(delete("/api/v1/products/" + saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Product deleted successfully"));
    }
}
