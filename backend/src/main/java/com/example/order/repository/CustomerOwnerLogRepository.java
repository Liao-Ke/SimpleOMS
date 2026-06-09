package com.example.order.repository;

import com.example.order.entity.CustomerOwnerLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CustomerOwnerLogRepository extends JpaRepository<CustomerOwnerLog, Long> {

    List<CustomerOwnerLog> findByCustomerIdOrderByCreateTimeDesc(Long customerId);
}
