package com.example.order.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.example.order.common.Result;
import com.example.order.dto.*;
import com.example.order.service.AdminProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/products")
@RequiredArgsConstructor
@SaCheckRole("ADMIN")
public class AdminProductController {

    private final AdminProductService adminProductService;

    @GetMapping
    public Result<PageResult<ProductVO>> listProducts(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return adminProductService.listProducts(page, size, keyword, status);
    }

    @GetMapping("/{id}")
    public Result<ProductVO> getProduct(@PathVariable Long id) {
        return adminProductService.getProduct(id);
    }

    @PostMapping
    public Result<ProductVO> createProduct(@Valid @RequestBody ProductCreateRequest request) {
        return adminProductService.createProduct(request);
    }

    @PutMapping("/{id}")
    public Result<ProductVO> updateProduct(@PathVariable Long id, @Valid @RequestBody ProductUpdateRequest request) {
        return adminProductService.updateProduct(id, request);
    }

    @DeleteMapping("/{id}")
    public Result<?> deleteProduct(@PathVariable Long id) {
        return adminProductService.deleteProduct(id);
    }

    @PatchMapping("/{id}/status")
    public Result<ProductVO> updateStatus(@PathVariable Long id, @Valid @RequestBody ProductStatusRequest request) {
        return adminProductService.updateStatus(id, request);
    }
}
