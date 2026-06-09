package com.example.order.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.example.order.common.BusinessException;
import com.example.order.common.OrderStatusEnum;
import com.example.order.common.PaymentStatusEnum;
import com.example.order.common.Result;
import com.example.order.dto.*;
import com.example.order.entity.Order;
import com.example.order.entity.PaymentRecord;
import com.example.order.entity.RefundRecord;
import com.example.order.entity.User;
import com.example.order.repository.OrderRepository;
import com.example.order.repository.PaymentRecordRepository;
import com.example.order.repository.RefundRecordRepository;
import com.example.order.repository.UserRepository;
import com.example.order.service.FinanceService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FinanceServiceImpl implements FinanceService {

    private static final BigDecimal MONEY_ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final OrderRepository orderRepository;
    private final PaymentRecordRepository paymentRecordRepository;
    private final RefundRecordRepository refundRecordRepository;
    private final UserRepository userRepository;

    private BigDecimal money(BigDecimal value) {
        if (value == null) {
            return MONEY_ZERO;
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String limit(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    private void ensureCanView(Order order) {
        if (!StpUtil.hasRole("ADMIN") && !order.getUser().getId().equals(StpUtil.getLoginIdAsLong())) {
            throw new BusinessException(403, "无权访问此订单财务记录");
        }
    }

    private Order getOrderForRead(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(404, "订单不存在"));
        ensureCanView(order);
        return order;
    }

    private Order getOrderForUpdate(Long orderId) {
        return orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new BusinessException(404, "订单不存在"));
    }

    private User getCurrentOperator() {
        return userRepository.findById(StpUtil.getLoginIdAsLong()).orElseThrow();
    }

    private void ensureOrderCanRecordPayment(Order order) {
        if (order.getStatus() == OrderStatusEnum.CANCELLED) {
            throw new BusinessException(409, "已取消订单不能登记收款");
        }
    }

    private PaymentStatusEnum resolvePaymentStatus(BigDecimal receivableAmount, BigDecimal netReceivedAmount) {
        if (netReceivedAmount.compareTo(MONEY_ZERO) <= 0) {
            return PaymentStatusEnum.UNPAID;
        }
        if (netReceivedAmount.compareTo(receivableAmount) < 0) {
            return PaymentStatusEnum.PARTIAL;
        }
        if (netReceivedAmount.compareTo(receivableAmount) == 0) {
            return PaymentStatusEnum.PAID;
        }
        return PaymentStatusEnum.OVERPAID;
    }

    private PaymentRecordVO toPaymentVO(PaymentRecord record) {
        PaymentRecordVO vo = new PaymentRecordVO();
        vo.setId(record.getId());
        vo.setOrderId(record.getOrder().getId());
        vo.setOrderNoSnapshot(record.getOrderNoSnapshot());
        vo.setCustomerId(record.getCustomerId());
        vo.setCustomerNameSnapshot(record.getCustomerNameSnapshot());
        vo.setAmount(record.getAmount());
        vo.setPaymentMethod(record.getPaymentMethod());
        vo.setPaymentNo(record.getPaymentNo());
        if (record.getOperatorUser() != null) {
            vo.setOperatorUserId(record.getOperatorUser().getId());
        }
        vo.setOperatorUsernameSnapshot(record.getOperatorUsernameSnapshot());
        vo.setRemark(record.getRemark());
        vo.setCreateTime(record.getCreateTime());
        return vo;
    }

    private RefundRecordVO toRefundVO(RefundRecord record) {
        RefundRecordVO vo = new RefundRecordVO();
        vo.setId(record.getId());
        vo.setOrderId(record.getOrder().getId());
        vo.setOrderNoSnapshot(record.getOrderNoSnapshot());
        vo.setCustomerId(record.getCustomerId());
        vo.setCustomerNameSnapshot(record.getCustomerNameSnapshot());
        vo.setAmount(record.getAmount());
        vo.setRefundMethod(record.getRefundMethod());
        vo.setRefundNo(record.getRefundNo());
        vo.setReason(record.getReason());
        if (record.getOperatorUser() != null) {
            vo.setOperatorUserId(record.getOperatorUser().getId());
        }
        vo.setOperatorUsernameSnapshot(record.getOperatorUsernameSnapshot());
        vo.setRemark(record.getRemark());
        vo.setCreateTime(record.getCreateTime());
        return vo;
    }

    private ReceivableVO toReceivableVO(Order order) {
        FinanceSummaryVO summary = calculateSummary(order);
        ReceivableVO vo = new ReceivableVO();
        vo.setOrderId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUser().getId());
        vo.setUsername(order.getUser().getUsername());
        if (order.getCustomer() != null) {
            vo.setCustomerId(order.getCustomer().getId());
        }
        vo.setCustomerNameSnapshot(order.getCustomerNameSnapshot());
        vo.setOrderStatus(order.getStatus().getCode());
        vo.setOrderStatusText(order.getStatus().getText());
        vo.setReceivableAmount(money(order.getTotalAmount()));
        vo.setReceivedAmount(summary.getReceivedAmount());
        vo.setRefundedAmount(summary.getRefundedAmount());
        vo.setNetReceivedAmount(summary.getNetReceivedAmount());
        vo.setUnpaidAmount(summary.getUnpaidAmount());
        vo.setPaymentStatus(summary.getPaymentStatus());
        vo.setPaymentStatusText(summary.getPaymentStatusText());
        vo.setOrderCreateTime(order.getCreateTime());
        vo.setOrderUpdateTime(order.getUpdateTime());
        return vo;
    }

    @Override
    @Transactional(readOnly = true)
    public FinanceSummaryVO calculateSummary(Order order) {
        BigDecimal receivableAmount = money(order.getTotalAmount());
        BigDecimal receivedAmount = money(paymentRecordRepository.sumAmountByOrderId(order.getId()));
        BigDecimal refundedAmount = money(refundRecordRepository.sumAmountByOrderId(order.getId()));
        BigDecimal netReceivedAmount = money(receivedAmount.subtract(refundedAmount));
        BigDecimal unpaidAmount = money(receivableAmount.subtract(netReceivedAmount));
        if (unpaidAmount.compareTo(MONEY_ZERO) < 0) {
            unpaidAmount = MONEY_ZERO;
        }
        PaymentStatusEnum paymentStatus = resolvePaymentStatus(receivableAmount, netReceivedAmount);

        FinanceSummaryVO vo = new FinanceSummaryVO();
        vo.setReceivedAmount(receivedAmount);
        vo.setRefundedAmount(refundedAmount);
        vo.setNetReceivedAmount(netReceivedAmount);
        vo.setUnpaidAmount(unpaidAmount);
        vo.setPaymentStatus(paymentStatus.getCode());
        vo.setPaymentStatusText(paymentStatus.getText());
        return vo;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasFinanceRecords(Long orderId) {
        return paymentRecordRepository.existsByOrderId(orderId) || refundRecordRepository.existsByOrderId(orderId);
    }

    @Override
    @Transactional
    public Result<PaymentRecordVO> createPayment(Long orderId, PaymentCreateRequest request) {
        Order order = getOrderForUpdate(orderId);
        ensureOrderCanRecordPayment(order);

        String paymentNo = trimToNull(request.getPaymentNo());
        if (paymentNo != null && paymentRecordRepository.existsByPaymentNo(paymentNo)) {
            throw new BusinessException(409, "收款流水号已存在");
        }

        User operator = getCurrentOperator();
        PaymentRecord record = new PaymentRecord();
        record.setOrder(order);
        record.setOrderNoSnapshot(limit(order.getOrderNo(), 32));
        if (order.getCustomer() != null) {
            record.setCustomerId(order.getCustomer().getId());
            record.setCustomerNameSnapshot(limit(order.getCustomerNameSnapshot(), 100));
        }
        record.setAmount(money(request.getAmount()));
        record.setPaymentMethod(limit(request.getPaymentMethod().trim(), 30));
        record.setPaymentNo(paymentNo);
        record.setOperatorUser(operator);
        record.setOperatorUsernameSnapshot(limit(operator.getUsername(), 50));
        record.setRemark(limit(trimToNull(request.getRemark()), 500));
        paymentRecordRepository.save(record);

        return Result.ok("收款登记成功", toPaymentVO(record));
    }

    @Override
    @Transactional(readOnly = true)
    public Result<List<PaymentRecordVO>> listPayments(Long orderId) {
        getOrderForRead(orderId);
        List<PaymentRecordVO> records = paymentRecordRepository.findByOrderIdOrderByCreateTimeDesc(orderId).stream()
                .map(this::toPaymentVO)
                .toList();
        return Result.ok(records);
    }

    @Override
    @Transactional
    public Result<RefundRecordVO> createRefund(Long orderId, RefundCreateRequest request) {
        Order order = getOrderForUpdate(orderId);
        String refundNo = trimToNull(request.getRefundNo());
        if (refundNo != null && refundRecordRepository.existsByRefundNo(refundNo)) {
            throw new BusinessException(409, "退款流水号已存在");
        }

        BigDecimal refundAmount = money(request.getAmount());
        FinanceSummaryVO summary = calculateSummary(order);
        if (refundAmount.compareTo(summary.getNetReceivedAmount()) > 0) {
            throw new BusinessException(409, "退款金额不能超过当前净收款金额");
        }

        User operator = getCurrentOperator();
        RefundRecord record = new RefundRecord();
        record.setOrder(order);
        record.setOrderNoSnapshot(limit(order.getOrderNo(), 32));
        if (order.getCustomer() != null) {
            record.setCustomerId(order.getCustomer().getId());
            record.setCustomerNameSnapshot(limit(order.getCustomerNameSnapshot(), 100));
        }
        record.setAmount(refundAmount);
        record.setRefundMethod(limit(request.getRefundMethod().trim(), 30));
        record.setRefundNo(refundNo);
        record.setReason(limit(trimToNull(request.getReason()), 255));
        record.setOperatorUser(operator);
        record.setOperatorUsernameSnapshot(limit(operator.getUsername(), 50));
        record.setRemark(limit(trimToNull(request.getRemark()), 500));
        refundRecordRepository.save(record);

        return Result.ok("退款登记成功", toRefundVO(record));
    }

    @Override
    @Transactional(readOnly = true)
    public Result<List<RefundRecordVO>> listRefunds(Long orderId) {
        getOrderForRead(orderId);
        List<RefundRecordVO> records = refundRecordRepository.findByOrderIdOrderByCreateTimeDesc(orderId).stream()
                .map(this::toRefundVO)
                .toList();
        return Result.ok(records);
    }

    @Override
    @Transactional(readOnly = true)
    public Result<PageResult<ReceivableVO>> listReceivables(int page, int size, Long customerId, String keyword) {
        int safePage = page <= 0 ? 1 : page;
        int safeSize = size <= 0 ? 10 : size;

        Specification<Order> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (customerId != null) {
                predicates.add(cb.equal(root.get("customer").get("id"), customerId));
            }
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim() + "%";
                predicates.add(cb.or(
                        cb.like(root.get("orderNo"), pattern),
                        cb.like(root.get("customerNameSnapshot"), pattern),
                        cb.like(root.get("productNameSnapshot"), pattern),
                        cb.like(root.get("user").get("username"), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        PageRequest pageable = PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Direction.DESC, "createTime"));
        Page<Order> result = orderRepository.findAll(spec, pageable);
        List<ReceivableVO> records = result.getContent().stream()
                .map(this::toReceivableVO)
                .toList();

        return Result.ok(PageResult.of(new PageImpl<>(records, pageable, result.getTotalElements())));
    }
}
