package com.example.order.entity;

import com.example.order.common.CustomerStatusEnum;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@Entity
@Table(name = "customer", indexes = {
        @Index(name = "idx_customer_no", columnList = "customer_no", unique = true),
        @Index(name = "idx_customer_owner_status", columnList = "owner_user_id, status")
})
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_no", length = 32, nullable = false, unique = true)
    private String customerNo;

    @Column(length = 100, nullable = false)
    private String name;

    @Column(name = "contact_name", length = 50, nullable = false)
    private String contactName;

    @Column(name = "contact_phone", length = 30, nullable = false)
    private String contactPhone;

    @Column(length = 20)
    private String level;

    @Column(length = 50)
    private String source;

    @Column(length = 100)
    private String region;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_customer_owner_user"))
    private User owner;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    private CustomerStatusEnum status = CustomerStatusEnum.ACTIVE;

    @Column(length = 500)
    private String remark;

    @CreationTimestamp
    @Column(name = "create_time", nullable = false, updatable = false)
    private LocalDateTime createTime;

    @UpdateTimestamp
    @Column(name = "update_time", nullable = false)
    private LocalDateTime updateTime;
}
