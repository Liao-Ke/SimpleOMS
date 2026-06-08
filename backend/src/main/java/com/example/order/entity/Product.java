package com.example.order.entity;

import com.example.order.common.ProductStatusEnum;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@Entity
@Table(name = "product", indexes = {
        @Index(name = "idx_product_no", columnList = "product_no", unique = true),
        @Index(name = "idx_product_status_category", columnList = "status, category")
})
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_no", length = 32, unique = true)
    private String productNo;

    @Column(length = 100, nullable = false)
    private String name;

    @Column(length = 50)
    private String category;

    @Column(length = 100)
    private String spec;

    @Column(length = 20)
    private String unit;

    @Column(columnDefinition = "DECIMAL(10,2)", nullable = false)
    private BigDecimal price;

    @Column(name = "cost_price", columnDefinition = "DECIMAL(10,2)")
    private BigDecimal costPrice;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private Integer stock;

    @Column(name = "warning_stock")
    private Integer warningStock;

    @Column(name = "discount_allowed")
    private Boolean discountAllowed = true;

    @Column(name = "default_discount", columnDefinition = "DECIMAL(5,2)")
    private BigDecimal defaultDiscount;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ProductStatusEnum status = ProductStatusEnum.ON_SALE;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createTime;

    @UpdateTimestamp
    private LocalDateTime updateTime;
}
