package com.example.order.entity;

import com.example.order.common.InventoryFlowTypeEnum;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@Entity
@Table(name = "inventory_flow", indexes = {
        @Index(name = "idx_inventory_flow_no", columnList = "flow_no", unique = true),
        @Index(name = "idx_inventory_flow_product_time", columnList = "product_id, create_time"),
        @Index(name = "idx_inventory_flow_order", columnList = "order_id"),
        @Index(name = "idx_inventory_flow_customer", columnList = "customer_id")
})
public class InventoryFlow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "flow_no", length = 32, nullable = false, unique = true)
    private String flowNo;

    @Enumerated(EnumType.STRING)
    @Column(name = "flow_type", length = 30, nullable = false)
    private InventoryFlowTypeEnum flowType;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "product_no_snapshot", length = 32)
    private String productNoSnapshot;

    @Column(name = "product_name_snapshot", length = 100)
    private String productNameSnapshot;

    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "order_no_snapshot", length = 32)
    private String orderNoSnapshot;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "customer_name_snapshot", length = 100)
    private String customerNameSnapshot;

    @Column(name = "operator_user_id")
    private Long operatorUserId;

    @Column(name = "operator_username_snapshot", length = 50)
    private String operatorUsernameSnapshot;

    @Column(name = "before_actual_stock", nullable = false)
    private Integer beforeActualStock;

    @Column(name = "change_actual_stock", nullable = false)
    private Integer changeActualStock;

    @Column(name = "after_actual_stock", nullable = false)
    private Integer afterActualStock;

    @Column(name = "before_occupied_stock", nullable = false)
    private Integer beforeOccupiedStock;

    @Column(name = "change_occupied_stock", nullable = false)
    private Integer changeOccupiedStock;

    @Column(name = "after_occupied_stock", nullable = false)
    private Integer afterOccupiedStock;

    @Column(name = "before_available_stock", nullable = false)
    private Integer beforeAvailableStock;

    @Column(name = "change_available_stock", nullable = false)
    private Integer changeAvailableStock;

    @Column(name = "after_available_stock", nullable = false)
    private Integer afterAvailableStock;

    @Column(length = 500)
    private String remark;

    @CreationTimestamp
    @Column(name = "create_time", nullable = false, updatable = false)
    private LocalDateTime createTime;
}
