package com.example.order.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.example.order.common.Result;
import com.example.order.entity.Product;
import com.example.order.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@SaCheckLogin
public class ProductController {

    private final ProductService productService;

    @GetMapping
    public Result<List<Product>> listProducts() {
        return productService.listProducts();
    }
}
