package com.example.order.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.annotation.SaCheckRole;
import com.example.order.common.Result;
import com.example.order.dto.*;
import com.example.order.service.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@SaCheckLogin
public class CustomerController {

    private final CustomerService customerService;

    @GetMapping
    public Result<PageResult<CustomerVO>> listCustomers(@RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) Long ownerUserId,
                                                        @RequestParam(required = false) String level,
                                                        @RequestParam(required = false) String status,
                                                        @RequestParam(required = false) String region) {
        return customerService.listCustomers(page, size, keyword, ownerUserId, level, status, region);
    }

    @GetMapping("/{id}")
    public Result<CustomerDetailVO> getCustomer(@PathVariable Long id) {
        return customerService.getCustomer(id);
    }

    @PostMapping
    public Result<CustomerDetailVO> createCustomer(@Valid @RequestBody CustomerCreateRequest request) {
        return customerService.createCustomer(request);
    }

    @PutMapping("/{id}")
    public Result<CustomerDetailVO> updateCustomer(@PathVariable Long id,
                                                   @Valid @RequestBody CustomerUpdateRequest request) {
        return customerService.updateCustomer(id, request);
    }

    @SaCheckRole("ADMIN")
    @PatchMapping("/{id}/owner")
    public Result<CustomerVO> changeOwner(@PathVariable Long id,
                                          @Valid @RequestBody CustomerOwnerRequest request) {
        return customerService.changeOwner(id, request);
    }

    @GetMapping("/{id}/addresses")
    public Result<List<CustomerAddressVO>> listAddresses(@PathVariable Long id) {
        return customerService.listAddresses(id);
    }

    @PostMapping("/{id}/addresses")
    public Result<CustomerAddressVO> createAddress(@PathVariable Long id,
                                                   @Valid @RequestBody CustomerAddressRequest request) {
        return customerService.createAddress(id, request);
    }

    @PutMapping("/{id}/addresses/{addressId}")
    public Result<CustomerAddressVO> updateAddress(@PathVariable Long id,
                                                   @PathVariable Long addressId,
                                                   @Valid @RequestBody CustomerAddressRequest request) {
        return customerService.updateAddress(id, addressId, request);
    }

    @PatchMapping("/{id}/addresses/{addressId}/default")
    public Result<CustomerAddressVO> setDefaultAddress(@PathVariable Long id,
                                                       @PathVariable Long addressId) {
        return customerService.setDefaultAddress(id, addressId);
    }
}
