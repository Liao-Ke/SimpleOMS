package com.example.order.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@Entity
@Table(name = "refund_record", indexes = {
        @Index(name = "idx_refund_order_time", columnList = "order_id, create_time"),
        @Index(name = "idx_refund_no", columnList = "refund_no", unique = true),
        @Index(name = "idx_refund_customer", columnList = "customer_id")
})
public class RefundRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false, foreignKey = @ForeignKey(name = "fk_refund_order"))
    private Order order;

    @Column(name = "order_no_snapshot", length = 32, nullable = false)
    private String orderNoSnapshot;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "customer_name_snapshot", length = 100)
    private String customerNameSnapshot;

    @Column(name = "amount", columnDefinition = "DECIMAL(12,2)", nullable = false)
    private BigDecimal amount;

    @Column(name = "refund_method", length = 30, nullable = false)
    private String refundMethod;

    @Column(name = "refund_no", length = 64, unique = true)
    private String refundNo;

    @Column(length = 255)
    private String reason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "operator_user_id", foreignKey = @ForeignKey(name = "fk_refund_operator_user"))
    private User operatorUser;

    @Column(name = "operator_username_snapshot", length = 50)
    private String operatorUsernameSnapshot;

    @Column(length = 500)
    private String remark;

    @CreationTimestamp
    @Column(name = "create_time", nullable = false, updatable = false)
    private LocalDateTime createTime;
}
