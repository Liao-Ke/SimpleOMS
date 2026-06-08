package com.example.order.repository;

import com.example.order.entity.CustomerAddress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerAddressRepository extends JpaRepository<CustomerAddress, Long> {

    List<CustomerAddress> findByCustomerIdOrderByDefaultFlagDescCreateTimeDesc(Long customerId);

    Optional<CustomerAddress> findByCustomerIdAndId(Long customerId, Long id);

    long countByCustomerId(Long customerId);
}
