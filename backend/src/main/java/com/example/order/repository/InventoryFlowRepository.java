package com.example.order.repository;

import com.example.order.entity.InventoryFlow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface InventoryFlowRepository extends JpaRepository<InventoryFlow, Long>, JpaSpecificationExecutor<InventoryFlow> {

    boolean existsByFlowNo(String flowNo);
}
