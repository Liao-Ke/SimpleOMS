package com.example.order.service;

import com.example.order.common.Result;
import com.example.order.dto.*;

import java.util.List;

public interface CustomerService {

    Result<PageResult<CustomerVO>> listCustomers(int page, int size, String keyword, Long ownerUserId,
                                                 String level, String status, String region);

    Result<CustomerDetailVO> getCustomer(Long id);

    Result<CustomerDetailVO> createCustomer(CustomerCreateRequest request);

    Result<CustomerDetailVO> updateCustomer(Long id, CustomerUpdateRequest request);

    Result<CustomerVO> changeOwner(Long id, CustomerOwnerRequest request);

    Result<List<CustomerAddressVO>> listAddresses(Long customerId);

    Result<CustomerAddressVO> createAddress(Long customerId, CustomerAddressRequest request);

    Result<CustomerAddressVO> updateAddress(Long customerId, Long addressId, CustomerAddressRequest request);

    Result<CustomerAddressVO> setDefaultAddress(Long customerId, Long addressId);
}
