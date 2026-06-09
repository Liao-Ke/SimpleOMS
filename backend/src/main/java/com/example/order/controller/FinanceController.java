package com.example.order.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.annotation.SaCheckRole;
import com.example.order.common.Result;
import com.example.order.dto.*;
import com.example.order.service.FinanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@SaCheckLogin
public class FinanceController {

    private final FinanceService financeService;

    @PostMapping("/orders/{id}/payments")
    @SaCheckRole("ADMIN")
    public Result<PaymentRecordVO> createPayment(@PathVariable Long id, @Valid @RequestBody PaymentCreateRequest request) {
        return financeService.createPayment(id, request);
    }

    @GetMapping("/orders/{id}/payments")
    public Result<List<PaymentRecordVO>> listPayments(@PathVariable Long id) {
        return financeService.listPayments(id);
    }

    @PostMapping("/orders/{id}/refunds")
    @SaCheckRole("ADMIN")
    public Result<RefundRecordVO> createRefund(@PathVariable Long id, @Valid @RequestBody RefundCreateRequest request) {
        return financeService.createRefund(id, request);
    }

    @GetMapping("/orders/{id}/refunds")
    public Result<List<RefundRecordVO>> listRefunds(@PathVariable Long id) {
        return financeService.listRefunds(id);
    }

    @GetMapping("/receivables")
    @SaCheckRole("ADMIN")
    public Result<PageResult<ReceivableVO>> listReceivables(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) String keyword) {
        return financeService.listReceivables(page, size, customerId, keyword);
    }
}
