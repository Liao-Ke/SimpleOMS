package com.example.order.service;

import com.example.order.common.Result;
import com.example.order.entity.Product;

import java.util.List;

public interface ProductService {

    Result<List<Product>> listProducts();
}
