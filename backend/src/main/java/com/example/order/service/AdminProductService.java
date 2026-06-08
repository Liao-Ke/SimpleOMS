package com.example.order.service;

import com.example.order.common.Result;
import com.example.order.dto.*;

public interface AdminProductService {

    Result<PageResult<ProductVO>> listProducts(int page, int size, String keyword, String status);

    Result<ProductVO> getProduct(Long id);

    Result<ProductVO> createProduct(ProductCreateRequest dto);

    Result<ProductVO> updateProduct(Long id, ProductUpdateRequest dto);

    Result<?> deleteProduct(Long id);

    Result<ProductVO> updateStatus(Long id, ProductStatusRequest dto);
}
