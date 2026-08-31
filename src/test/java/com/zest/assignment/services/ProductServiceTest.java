package com.zest.assignment.services;

import com.zest.assignment.apis.request.ItemRequest;
import com.zest.assignment.apis.request.ProductCreateRequest;
import com.zest.assignment.apis.response.ItemResponse;
import com.zest.assignment.apis.response.PagedResponse;
import com.zest.assignment.apis.response.ProductResponse;
import com.zest.assignment.dao.ItemRepository;
import com.zest.assignment.dao.ProductRepository;
import com.zest.assignment.exceptions.ResourceNotFoundException;
import com.zest.assignment.models.Item;
import com.zest.assignment.models.Product;
import com.zest.assignment.services.impl.ProductServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ItemRepository itemRepository;

    @InjectMocks
    private ProductServiceImpl productService;

    private Product product;
    private ProductCreateRequest createRequest;

    @BeforeEach
    void setUp() {
        product = Product.builder()
                .id(1L)
                .productName("Sample Product")
                .createdBy("admin")
                .createdOn(LocalDateTime.now())
                .modifiedBy("admin")
                .modifiedOn(LocalDateTime.now())
                .items(new ArrayList<>())
                .build();

        Item item = Item.builder()
                .id(1L)
                .quantity(10)
                .product(product)
                .build();
        product.getItems().add(item);

        ItemRequest itemRequest = new ItemRequest();
        itemRequest.setQuantity(10);

        createRequest = new ProductCreateRequest();
        createRequest.setProductName("Sample Product");
        createRequest.setItems(Collections.singletonList(itemRequest));
    }

    @Test
    @DisplayName("createProduct - Success")
    void testCreateProduct_Success() {
        when(productRepository.save(any(Product.class))).thenReturn(product);

        ProductResponse response = productService.createProduct(createRequest, "admin");

        assertThat(response).isNotNull();
        assertThat(response.getProductName()).isEqualTo("Sample Product");
        assertThat(response.getCreatedBy()).isEqualTo("admin");
        assertThat(response.getItems()).hasSize(1);
        verify(productRepository, times(1)).save(any(Product.class));
    }

    @Test
    @DisplayName("getProductById - Success")
    void testGetProductById_Success() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        ProductResponse response = productService.getProductById(1L);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getProductName()).isEqualTo("Sample Product");
        verify(productRepository, times(1)).findById(1L);
    }

    @Test
    @DisplayName("getProductById - Not Found throws ResourceNotFoundException")
    void testGetProductById_NotFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Product not found with id: 99");

        verify(productRepository, times(1)).findById(99L);
    }

    @Test
    @DisplayName("getAllProducts - Success with Pagination")
    void testGetAllProducts_Success() {
        Page<Product> productPage = new PageImpl<>(Collections.singletonList(product));
        when(productRepository.findAll(any(Pageable.class))).thenReturn(productPage);

        PagedResponse<ProductResponse> response = productService.getAllProducts(0, 10, "id", "asc");

        assertThat(response).isNotNull();
        assertThat(response.getContent()).hasSize(1);
        assertThat(response.getTotalElements()).isEqualTo(1);
        assertThat(response.getPageNumber()).isEqualTo(0);
        verify(productRepository, times(1)).findAll(any(Pageable.class));
    }

    @Test
    @DisplayName("updateProduct - Success")
    void testUpdateProduct_Success() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenReturn(product);

        createRequest.setProductName("Updated Product Name");
        ProductResponse response = productService.updateProduct(1L, createRequest, "editor");

        assertThat(response).isNotNull();
        verify(productRepository, times(1)).findById(1L);
        verify(productRepository, times(1)).save(any(Product.class));
    }

    @Test
    @DisplayName("updateProduct - Not Found throws ResourceNotFoundException")
    void testUpdateProduct_NotFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.updateProduct(99L, createRequest, "admin"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Product not found with id: 99");

        verify(productRepository, times(1)).findById(99L);
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    @DisplayName("deleteProduct - Success")
    void testDeleteProduct_Success() {
        when(productRepository.existsById(1L)).thenReturn(true);
        doNothing().when(productRepository).deleteById(1L);

        productService.deleteProduct(1L);

        verify(productRepository, times(1)).existsById(1L);
        verify(productRepository, times(1)).deleteById(1L);
    }

    @Test
    @DisplayName("deleteProduct - Not Found throws ResourceNotFoundException")
    void testDeleteProduct_NotFound() {
        when(productRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> productService.deleteProduct(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Product not found with id: 99");

        verify(productRepository, times(1)).existsById(99L);
        verify(productRepository, never()).deleteById(anyLong());
    }

    @Test
    @DisplayName("getItemsByProductId - Success")
    void testGetItemsByProductId_Success() {
        when(productRepository.existsById(1L)).thenReturn(true);
        Item item = Item.builder().id(10L).quantity(50).build();
        when(itemRepository.findByProductId(1L)).thenReturn(Collections.singletonList(item));

        List<ItemResponse> items = productService.getItemsByProductId(1L);

        assertThat(items).hasSize(1);
        assertThat(items.get(0).getQuantity()).isEqualTo(50);
        verify(productRepository, times(1)).existsById(1L);
        verify(itemRepository, times(1)).findByProductId(1L);
    }

    @Test
    @DisplayName("getItemsByProductId - Product Not Found throws ResourceNotFoundException")
    void testGetItemsByProductId_NotFound() {
        when(productRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> productService.getItemsByProductId(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Product not found with id: 99");

        verify(productRepository, times(1)).existsById(99L);
        verify(itemRepository, never()).findByProductId(anyLong());
    }
}
