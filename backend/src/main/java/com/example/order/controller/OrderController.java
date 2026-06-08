package com.example.order.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.annotation.SaCheckRole;
import com.example.order.common.Result;
import com.example.order.dto.*;
import com.example.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@SaCheckLogin
public class OrderController {

    private final OrderService orderService;

    @GetMapping
    public Result<PageResult<OrderVO>> listOrders(OrderQueryRequest query) {
        return orderService.listOrders(query);
    }

    @GetMapping("/{id}")
    public Result<OrderVO> getOrder(@PathVariable Long id) {
        return orderService.getOrder(id);
    }

    @PostMapping
    public Result<?> createOrder(@Valid @RequestBody OrderCreateRequest request) {
        return orderService.createOrder(request);
    }

    @PutMapping("/{id}")
    public Result<?> updateOrder(@PathVariable Long id, @Valid @RequestBody OrderUpdateRequest request) {
        return orderService.updateOrder(id, request);
    }

    @DeleteMapping("/{id}")
    public Result<?> deleteOrder(@PathVariable Long id) {
        return orderService.deleteOrder(id);
    }

    @PatchMapping("/{id}/status")
    public Result<?> changeStatus(@PathVariable Long id, @Valid @RequestBody OrderStatusRequest request) {
        return orderService.changeStatus(id, request);
    }

    @PatchMapping("/{id}/approval")
    @SaCheckRole("ADMIN")
    public Result<?> approveOrder(@PathVariable Long id, @Valid @RequestBody OrderApprovalRequest request) {
        return orderService.approveOrder(id, request);
    }
}
