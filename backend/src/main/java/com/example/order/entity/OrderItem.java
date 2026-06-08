package com.example.order.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "order_item", indexes = {
        @Index(name = "idx_order_item_order", columnList = "order_id"),
        @Index(name = "idx_order_item_product", columnList = "product_id"),
        @Index(name = "idx_order_item_product_snapshot", columnList = "product_name_snapshot")
})
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false, foreignKey = @ForeignKey(name = "fk_order_item_order"))
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false, foreignKey = @ForeignKey(name = "fk_order_item_product"))
    private Product product;

    @Column(name = "product_no_snapshot", length = 32)
    private String productNoSnapshot;

    @Column(name = "product_name_snapshot", length = 100)
    private String productNameSnapshot;

    @Column(name = "product_spec_snapshot", length = 100)
    private String productSpecSnapshot;

    @Column(name = "product_unit_snapshot", length = 20)
    private String productUnitSnapshot;

    @Column(name = "unit_price", columnDefinition = "DECIMAL(10,2)", nullable = false)
    private BigDecimal unitPrice;

    @Column(name = "cost_price_snapshot", columnDefinition = "DECIMAL(10,2)")
    private BigDecimal costPriceSnapshot;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "discount", columnDefinition = "DECIMAL(5,2)", nullable = false)
    private BigDecimal discount = BigDecimal.ONE;

    @Column(name = "original_amount", columnDefinition = "DECIMAL(12,2)")
    private BigDecimal originalAmount;

    @Column(name = "product_discount_amount", columnDefinition = "DECIMAL(12,2)")
    private BigDecimal productDiscountAmount;

    @Column(name = "order_discount_amount", columnDefinition = "DECIMAL(12,2)")
    private BigDecimal orderDiscountAmount;

    @Column(name = "line_amount", columnDefinition = "DECIMAL(12,2)", nullable = false)
    private BigDecimal lineAmount;

    @Column(name = "shipped_quantity", nullable = false)
    private Integer shippedQuantity = 0;

    @Column(name = "returned_quantity", nullable = false)
    private Integer returnedQuantity = 0;

    @CreationTimestamp
    @Column(name = "create_time", nullable = false, updatable = false)
    private LocalDateTime createTime;

    @UpdateTimestamp
    @Column(name = "update_time", nullable = false)
    private LocalDateTime updateTime;
}
