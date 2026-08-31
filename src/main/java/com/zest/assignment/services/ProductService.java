package com.zest.assignment.services;

import com.zest.assignment.apis.request.ProductCreateRequest;
import com.zest.assignment.apis.response.ItemResponse;
import com.zest.assignment.apis.response.PagedResponse;
import com.zest.assignment.apis.response.ProductResponse;

import java.util.List;

public interface ProductService {
    
    ProductResponse createProduct(ProductCreateRequest request, String currentUsername);
    
    PagedResponse<ProductResponse> getAllProducts(int page, int size, String sortBy, String sortDir);
    
    ProductResponse getProductById(Long id);
    
    ProductResponse updateProduct(Long id, ProductCreateRequest request, String currentUsername);
    
    void deleteProduct(Long id);
    
    List<ItemResponse> getItemsByProductId(Long id);
}
