package com.example.order.repository;

import com.example.order.entity.RefundRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface RefundRecordRepository extends JpaRepository<RefundRecord, Long> {

    List<RefundRecord> findByOrderIdOrderByCreateTimeDesc(Long orderId);

    boolean existsByRefundNo(String refundNo);

    boolean existsByOrderId(Long orderId);

    @Query("select sum(r.amount) from RefundRecord r where r.order.id = :orderId")
    BigDecimal sumAmountByOrderId(@Param("orderId") Long orderId);
}
