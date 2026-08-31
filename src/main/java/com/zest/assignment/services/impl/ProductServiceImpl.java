package com.zest.assignment.services.impl;

import com.zest.assignment.apis.request.ProductCreateRequest;
import com.zest.assignment.apis.response.ItemResponse;
import com.zest.assignment.apis.response.ProductResponse;
import com.zest.assignment.dao.ItemRepository;
import com.zest.assignment.dao.ProductRepository;
import com.zest.assignment.exceptions.ResourceNotFoundException;
import com.zest.assignment.models.Item;
import com.zest.assignment.models.Product;
import com.zest.assignment.services.ProductService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProductServiceImpl implements ProductService {

    private static final Logger logger = LoggerFactory.getLogger(ProductServiceImpl.class);

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Override
    @Transactional
    public ProductResponse createProduct(ProductCreateRequest request, String currentUsername) {
        logger.info("Creating new product: {}", request.getProductName());

        Product product = Product.builder()
                .productName(request.getProductName())
                .createdBy(currentUsername)
                .createdOn(java.time.LocalDateTime.now())
                .modifiedBy(currentUsername)
                .modifiedOn(java.time.LocalDateTime.now())
                .build();

        // Add items to product
        if (request.getItems() != null) {
            request.getItems().forEach(itemRequest -> {
                Item item = Item.builder()
                        .quantity(itemRequest.getQuantity())
                        .build();
                product.addItem(item);
            });
        }

        Product savedProduct = productRepository.save(product);
        logger.info("Successfully created product with ID: {}", savedProduct.getId());
        return mapToResponse(savedProduct);
    }

    @Override
    public com.zest.assignment.apis.response.PagedResponse<ProductResponse> getAllProducts(int page, int size, String sortBy, String sortDir) {
        logger.info("Fetching products - page: {}, size: {}, sortBy: {}, sortDir: {}", page, size, sortBy, sortDir);
        
        Sort sort = sortDir.equalsIgnoreCase(Sort.Direction.ASC.name()) ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<Product> products = productRepository.findAll(pageable);
        
        List<ProductResponse> content = products.getContent().stream().map(this::mapToResponse).collect(Collectors.toList());
        
        return com.zest.assignment.apis.response.PagedResponse.<ProductResponse>builder()
                .content(content)
                .pageNumber(products.getNumber())
                .pageSize(products.getSize())
                .totalElements(products.getTotalElements())
                .totalPages(products.getTotalPages())
                .last(products.isLast())
                .build();
    }

    @Override
    public ProductResponse getProductById(Long id) {
        logger.info("Fetching product by ID: {}", id);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        return mapToResponse(product);
    }

    @Override
    @Transactional
    public ProductResponse updateProduct(Long id, ProductCreateRequest request, String currentUsername) {
        logger.info("Updating product with ID: {}", id);
        
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));

        product.setProductName(request.getProductName());
        product.setModifiedBy(currentUsername);
        product.setModifiedOn(java.time.LocalDateTime.now());

        // Clear existing items and add new ones
        product.getItems().clear();
        if (request.getItems() != null) {
            request.getItems().forEach(itemRequest -> {
                Item item = Item.builder()
                        .quantity(itemRequest.getQuantity())
                        .build();
                product.addItem(item);
            });
        }

        Product updatedProduct = productRepository.save(product);
        logger.info("Successfully updated product with ID: {}", id);
        return mapToResponse(updatedProduct);
    }

    @Override
    @Transactional
    public void deleteProduct(Long id) {
        logger.info("Deleting product with ID: {}", id);
        if (!productRepository.existsById(id)) {
            logger.warn("Product deletion failed - ID not found: {}", id);
            throw new ResourceNotFoundException("Product not found with id: " + id);
        }
        productRepository.deleteById(id);
        logger.info("Successfully deleted product with ID: {}", id);
    }

    @Override
    public List<ItemResponse> getItemsByProductId(Long id) {
        logger.info("Fetching items for product ID: {}", id);
        if (!productRepository.existsById(id)) {
            throw new ResourceNotFoundException("Product not found with id: " + id);
        }
        
        List<Item> items = itemRepository.findByProductId(id);
        return items.stream()
                .map(item -> ItemResponse.builder()
                        .id(item.getId())
                        .quantity(item.getQuantity())
                        .build())
                .collect(Collectors.toList());
    }

    private ProductResponse mapToResponse(Product product) {
        return ProductResponse.builder()
                .id(product.getId())
                .productName(product.getProductName())
                .createdBy(product.getCreatedBy())
                .createdOn(product.getCreatedOn())
                .modifiedBy(product.getModifiedBy())
                .modifiedOn(product.getModifiedOn())
                .items(product.getItems() != null ? product.getItems().stream()
                        .map(item -> ItemResponse.builder()
                                .id(item.getId())
                                .quantity(item.getQuantity())
                                .build())
                        .collect(Collectors.toList()) : null)
                .build();
    }
}
