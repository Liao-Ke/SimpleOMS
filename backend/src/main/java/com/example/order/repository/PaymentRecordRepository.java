package com.example.order.repository;

import com.example.order.entity.PaymentRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface PaymentRecordRepository extends JpaRepository<PaymentRecord, Long> {

    List<PaymentRecord> findByOrderIdOrderByCreateTimeDesc(Long orderId);

    boolean existsByPaymentNo(String paymentNo);

    boolean existsByOrderId(Long orderId);

    @Query("select sum(p.amount) from PaymentRecord p where p.order.id = :orderId")
    BigDecimal sumAmountByOrderId(@Param("orderId") Long orderId);
}
