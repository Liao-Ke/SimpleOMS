package com.example.order.entity;

import com.example.order.common.ApprovalStatusEnum;
import com.example.order.common.OrderStatusEnum;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@Entity
@Table(name = "order_info")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_no", length = 32, nullable = false, unique = true)
    private String orderNo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_order_user"))
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false, foreignKey = @ForeignKey(name = "fk_order_product"))
    private Product product;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<OrderItem> items = new ArrayList<>();

    @Column(name = "product_no_snapshot", length = 32)
    private String productNoSnapshot;

    @Column(name = "product_name_snapshot", length = 100)
    private String productNameSnapshot;

    @Column(name = "product_spec_snapshot", length = 100)
    private String productSpecSnapshot;

    @Column(name = "product_unit_snapshot", length = 20)
    private String productUnitSnapshot;

    @Column(name = "cost_price_snapshot", columnDefinition = "DECIMAL(10,2)")
    private BigDecimal costPriceSnapshot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", foreignKey = @ForeignKey(name = "fk_order_customer"))
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_address_id", foreignKey = @ForeignKey(name = "fk_order_customer_address"))
    private CustomerAddress customerAddress;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_user_id", foreignKey = @ForeignKey(name = "fk_order_owner_user"))
    private User ownerUser;

    @Column(name = "customer_name_snapshot", length = 100)
    private String customerNameSnapshot;

    @Column(name = "customer_contact_name_snapshot", length = 50)
    private String customerContactNameSnapshot;

    @Column(name = "customer_contact_phone_snapshot", length = 30)
    private String customerContactPhoneSnapshot;

    @Column(name = "address_snapshot", length = 500)
    private String addressSnapshot;

    @Column(name = "unit_price", columnDefinition = "DECIMAL(10,2)", nullable = false)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "total_amount", columnDefinition = "DECIMAL(12,2)", nullable = false)
    private BigDecimal totalAmount;

    @Column(name = "original_amount", columnDefinition = "DECIMAL(12,2)")
    private BigDecimal originalAmount;

    @Column(name = "product_discount_amount", columnDefinition = "DECIMAL(12,2)")
    private BigDecimal productDiscountAmount;

    @Column(name = "order_discount_amount", columnDefinition = "DECIMAL(12,2)")
    private BigDecimal orderDiscountAmount;

    @Column(name = "concession_amount", columnDefinition = "DECIMAL(12,2)")
    private BigDecimal concessionAmount;

    @Column(name = "concession_rate", columnDefinition = "DECIMAL(7,4)")
    private BigDecimal concessionRate;

    @Enumerated(EnumType.ORDINAL)
    @Column(name = "approval_status", columnDefinition = "TINYINT", nullable = false)
    private ApprovalStatusEnum approvalStatus = ApprovalStatusEnum.NOT_REQUIRED;

    @Column(name = "approval_reason", length = 255)
    private String approvalReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approval_operator_user_id", foreignKey = @ForeignKey(name = "fk_order_approval_operator_user"))
    private User approvalOperatorUser;

    @Column(name = "approval_remark", length = 255)
    private String approvalRemark;

    @Column(name = "approval_time")
    private LocalDateTime approvalTime;

    @Column(length = 255)
    private String address;

    @Enumerated(EnumType.ORDINAL)
    @Column(columnDefinition = "TINYINT", nullable = false)
    private OrderStatusEnum status;

    @CreationTimestamp
    @Column(name = "create_time", nullable = false, updatable = false)
    private LocalDateTime createTime;

    @UpdateTimestamp
    @Column(name = "update_time", nullable = false)
    private LocalDateTime updateTime;
}
