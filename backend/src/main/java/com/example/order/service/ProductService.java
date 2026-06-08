package com.example.order.service;

import com.example.order.common.Result;
import com.example.order.dto.ProductVO;

import java.util.List;

public interface ProductService {

    Result<List<ProductVO>> listProducts();
}
