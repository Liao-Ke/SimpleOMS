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
@Table(name = "payment_record", indexes = {
        @Index(name = "idx_payment_order_time", columnList = "order_id, create_time"),
        @Index(name = "idx_payment_no", columnList = "payment_no", unique = true),
        @Index(name = "idx_payment_customer", columnList = "customer_id")
})
public class PaymentRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false, foreignKey = @ForeignKey(name = "fk_payment_order"))
    private Order order;

    @Column(name = "order_no_snapshot", length = 32, nullable = false)
    private String orderNoSnapshot;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "customer_name_snapshot", length = 100)
    private String customerNameSnapshot;

    @Column(name = "amount", columnDefinition = "DECIMAL(12,2)", nullable = false)
    private BigDecimal amount;

    @Column(name = "payment_method", length = 30, nullable = false)
    private String paymentMethod;

    @Column(name = "payment_no", length = 64, unique = true)
    private String paymentNo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "operator_user_id", foreignKey = @ForeignKey(name = "fk_payment_operator_user"))
    private User operatorUser;

    @Column(name = "operator_username_snapshot", length = 50)
    private String operatorUsernameSnapshot;

    @Column(length = 500)
    private String remark;

    @CreationTimestamp
    @Column(name = "create_time", nullable = false, updatable = false)
    private LocalDateTime createTime;
}
