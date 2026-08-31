package com.zest.assignment.controllers;

import com.zest.assignment.apis.request.ProductCreateRequest;
import com.zest.assignment.apis.response.ItemResponse;
import com.zest.assignment.apis.response.ProductResponse;
import com.zest.assignment.security.UserDetailsImpl;
import com.zest.assignment.services.ProductService;
import com.zest.assignment.utils.AppConstants;
import com.zest.assignment.utils.GenericResponse;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/v1/products")
@Tag(name = "Product Management", description = "REST APIs for CRUD operations on Products and nested Items.")
@SecurityRequirement(name = "Bearer Authentication")
public class ProductController {

    private static final Logger logger = LoggerFactory.getLogger(ProductController.class);

    @Autowired
    private ProductService productService;

    @Operation(summary = "Create a new Product", description = "Creates a product along with optional nested items. Requires SUPER_ADMIN or CUSTOMER_ADMIN role.")
    @PreAuthorize(AppConstants.HAS_ANY_ADMIN_ROLE)
    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody ProductCreateRequest request) {
        String username = getUsername();
        logger.info("Received request to create product by user: {}", username);
        ProductResponse response = productService.createProduct(request, username);
        logger.info("Completed request to create product. ID: {}", response.getId());
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get All Products (Paginated & Sorted)", description = "Retrieves a paginated list of products. Supports custom page size, page number, sorting field, and direction.")
    @GetMapping
    public ResponseEntity<com.zest.assignment.apis.response.PagedResponse<ProductResponse>> getAllProducts(
            @Parameter(description = "Page number (0-indexed)", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page", example = "10") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Field to sort by (e.g. id, productName, createdOn)", example = "id") @RequestParam(defaultValue = "id") String sortBy,
            @Parameter(description = "Sort direction (asc or desc)", example = "asc") @RequestParam(defaultValue = "asc") String sortDir) {
        
        logger.info("Received request to get all products");
        com.zest.assignment.apis.response.PagedResponse<ProductResponse> responses = productService.getAllProducts(page, size, sortBy, sortDir);
        return ResponseEntity.ok(responses);
    }

    @Operation(summary = "Get Product by ID", description = "Retrieves product details including its associated items by product ID.")
    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProductById(@Parameter(description = "Product ID", example = "1") @PathVariable Long id) {
        logger.info("Received request to get product by ID: {}", id);
        ProductResponse response = productService.getProductById(id);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Update Product by ID", description = "Updates product details and replaces items. Requires SUPER_ADMIN or CUSTOMER_ADMIN role.")
    @PreAuthorize(AppConstants.HAS_ANY_ADMIN_ROLE)
    @PutMapping("/{id}")
    public ResponseEntity<ProductResponse> updateProduct(
            @Parameter(description = "Product ID to update", example = "1") @PathVariable Long id, 
            @Valid @RequestBody ProductCreateRequest request) {
        
        String username = getUsername();
        logger.info("Received request to update product ID: {} by user: {}", id, username);
        ProductResponse response = productService.updateProduct(id, request, username);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Delete Product by ID", description = "Deletes a product and cascades deletion to its items. Requires SUPER_ADMIN or CUSTOMER_ADMIN role.")
    @PreAuthorize(AppConstants.HAS_ANY_ADMIN_ROLE)
    @DeleteMapping("/{id}")
    public ResponseEntity<GenericResponse> deleteProduct(@Parameter(description = "Product ID to delete", example = "1") @PathVariable Long id) {
        logger.info("Received request to delete product ID: {}", id);
        productService.deleteProduct(id);
        return ResponseEntity.ok(new GenericResponse("Product deleted successfully"));
    }

    @Operation(summary = "Get Items by Product ID", description = "Retrieves only the list of items belonging to a specific product.")
    @GetMapping("/{id}/items")
    public ResponseEntity<List<ItemResponse>> getItemsForProduct(@Parameter(description = "Product ID", example = "1") @PathVariable Long id) {
        logger.info("Received request to get items for product ID: {}", id);
        List<ItemResponse> responses = productService.getItemsByProductId(id);
        return ResponseEntity.ok(responses);
    }

    private String getUsername() {
        if (SecurityContextHolder.getContext().getAuthentication() != null && 
            SecurityContextHolder.getContext().getAuthentication().getPrincipal() instanceof org.springframework.security.core.userdetails.UserDetails) {
            org.springframework.security.core.userdetails.UserDetails userDetails = 
                (org.springframework.security.core.userdetails.UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            return userDetails.getUsername();
        }
        return "system";
    }
}
