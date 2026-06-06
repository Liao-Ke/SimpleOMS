package com.example.order.service.impl;

import com.example.order.common.Result;
import com.example.order.entity.Product;
import com.example.order.repository.ProductRepository;
import com.example.order.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;

    @Override
    public Result<List<Product>> listProducts() {
        List<Product> products = productRepository.findAll();
        return Result.ok(products);
    }
}
