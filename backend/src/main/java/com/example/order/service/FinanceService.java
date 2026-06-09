package com.example.order.service;

import com.example.order.common.Result;
import com.example.order.dto.*;
import com.example.order.entity.Order;

import java.util.List;

public interface FinanceService {

    FinanceSummaryVO calculateSummary(Order order);

    boolean hasFinanceRecords(Long orderId);

    Result<PaymentRecordVO> createPayment(Long orderId, PaymentCreateRequest request);

    Result<List<PaymentRecordVO>> listPayments(Long orderId);

    Result<RefundRecordVO> createRefund(Long orderId, RefundCreateRequest request);

    Result<List<RefundRecordVO>> listRefunds(Long orderId);

    Result<PageResult<ReceivableVO>> listReceivables(int page, int size, Long customerId, String keyword);
}
