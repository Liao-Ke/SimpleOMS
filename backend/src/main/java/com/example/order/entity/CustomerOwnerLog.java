package com.example.order.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@Entity
@Table(name = "customer_owner_log", indexes = {
        @Index(name = "idx_customer_owner_log_customer", columnList = "customer_id, create_time")
})
public class CustomerOwnerLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false, foreignKey = @ForeignKey(name = "fk_owner_log_customer"))
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "from_owner_user_id", foreignKey = @ForeignKey(name = "fk_owner_log_from_user"))
    private User fromOwner;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "to_owner_user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_owner_log_to_user"))
    private User toOwner;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "operator_user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_owner_log_operator_user"))
    private User operator;

    @Column(name = "action_type", length = 20, nullable = false)
    private String actionType;

    @Column(length = 255)
    private String remark;

    @CreationTimestamp
    @Column(name = "create_time", nullable = false, updatable = false)
    private LocalDateTime createTime;
}
