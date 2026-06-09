package com.example.order.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.example.order.common.BusinessException;
import com.example.order.common.CustomerStatusEnum;
import com.example.order.common.Result;
import com.example.order.dto.*;
import com.example.order.entity.Customer;
import com.example.order.entity.CustomerAddress;
import com.example.order.entity.CustomerOwnerLog;
import com.example.order.entity.User;
import com.example.order.repository.CustomerAddressRepository;
import com.example.order.repository.CustomerOwnerLogRepository;
import com.example.order.repository.CustomerRepository;
import com.example.order.repository.UserRepository;
import com.example.order.service.CustomerService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerAddressRepository customerAddressRepository;
    private final CustomerOwnerLogRepository customerOwnerLogRepository;
    private final UserRepository userRepository;

    private Long getCurrentUserId() {
        return StpUtil.getLoginIdAsLong();
    }

    private boolean isAdmin() {
        return StpUtil.hasRole("ADMIN");
    }

    private String generateCustomerNo() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
        Random random = new Random();
        String customerNo;
        do {
            customerNo = "CUS" + sdf.format(new Date()) + String.format("%04d", random.nextInt(10000));
        } while (customerRepository.findByCustomerNo(customerNo).isPresent());
        return customerNo;
    }

    private CustomerStatusEnum parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return CustomerStatusEnum.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BusinessException(400, "无效的客户状态");
        }
    }

    private User getCurrentUser() {
        return userRepository.findById(getCurrentUserId())
                .orElseThrow(() -> new BusinessException(401, "当前登录用户不存在"));
    }

    private User getAvailableUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "负责人不存在"));
        if (!user.getEnabled()) {
            throw new BusinessException(409, "负责人账号已被禁用");
        }
        return user;
    }

    private User resolveOwner(Long ownerUserId) {
        if (isAdmin()) {
            return getAvailableUser(ownerUserId != null ? ownerUserId : getCurrentUserId());
        }
        if (ownerUserId != null && !ownerUserId.equals(getCurrentUserId())) {
            throw new BusinessException(403, "普通用户不能为其他人创建客户");
        }
        return getCurrentUser();
    }

    private Customer getCustomerForRead(Long id) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "客户不存在"));
        checkCustomerAccess(customer);
        return customer;
    }

    private Customer getCustomerForUpdate(Long id) {
        Customer customer = customerRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(404, "客户不存在"));
        checkCustomerAccess(customer);
        return customer;
    }

    private void checkCustomerAccess(Customer customer) {
        if (!isAdmin() && !customer.getOwner().getId().equals(getCurrentUserId())) {
            throw new BusinessException(403, "无权访问该客户");
        }
    }

    private void fillCustomer(Customer customer, CustomerCreateRequest request, User owner) {
        customer.setName(request.getName().trim());
        customer.setContactName(request.getContactName().trim());
        customer.setContactPhone(request.getContactPhone().trim());
        customer.setLevel(trimToNull(request.getLevel()));
        customer.setSource(trimToNull(request.getSource()));
        customer.setRegion(trimToNull(request.getRegion()));
        customer.setOwner(owner);
        customer.setStatus(request.getStatus() != null ? request.getStatus() : CustomerStatusEnum.ACTIVE);
        customer.setRemark(trimToNull(request.getRemark()));
    }

    private void fillCustomer(Customer customer, CustomerUpdateRequest request) {
        customer.setName(request.getName().trim());
        customer.setContactName(request.getContactName().trim());
        customer.setContactPhone(request.getContactPhone().trim());
        customer.setLevel(trimToNull(request.getLevel()));
        customer.setSource(trimToNull(request.getSource()));
        customer.setRegion(trimToNull(request.getRegion()));
        customer.setStatus(request.getStatus() != null ? request.getStatus() : CustomerStatusEnum.ACTIVE);
        customer.setRemark(trimToNull(request.getRemark()));
    }

    private void fillAddress(CustomerAddress address, CustomerAddressRequest request) {
        address.setReceiverName(request.getReceiverName().trim());
        address.setReceiverPhone(request.getReceiverPhone().trim());
        address.setProvince(trimToNull(request.getProvince()));
        address.setCity(trimToNull(request.getCity()));
        address.setDistrict(trimToNull(request.getDistrict()));
        address.setDetailAddress(request.getDetailAddress().trim());
        address.setRemark(trimToNull(request.getRemark()));
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private CustomerVO toVO(Customer customer) {
        CustomerVO vo = new CustomerVO();
        vo.setId(customer.getId());
        vo.setCustomerNo(customer.getCustomerNo());
        vo.setName(customer.getName());
        vo.setContactName(customer.getContactName());
        vo.setContactPhone(customer.getContactPhone());
        vo.setLevel(customer.getLevel());
        vo.setSource(customer.getSource());
        vo.setRegion(customer.getRegion());
        vo.setOwnerUserId(customer.getOwner().getId());
        vo.setOwnerUsername(customer.getOwner().getUsername());
        vo.setStatus(customer.getStatus().name());
        vo.setStatusText(customer.getStatus().getText());
        vo.setRemark(customer.getRemark());
        vo.setCreateTime(customer.getCreateTime());
        vo.setUpdateTime(customer.getUpdateTime());
        return vo;
    }

    private CustomerDetailVO toDetailVO(Customer customer) {
        CustomerVO base = toVO(customer);
        CustomerDetailVO detail = new CustomerDetailVO();
        detail.setId(base.getId());
        detail.setCustomerNo(base.getCustomerNo());
        detail.setName(base.getName());
        detail.setContactName(base.getContactName());
        detail.setContactPhone(base.getContactPhone());
        detail.setLevel(base.getLevel());
        detail.setSource(base.getSource());
        detail.setRegion(base.getRegion());
        detail.setOwnerUserId(base.getOwnerUserId());
        detail.setOwnerUsername(base.getOwnerUsername());
        detail.setStatus(base.getStatus());
        detail.setStatusText(base.getStatusText());
        detail.setRemark(base.getRemark());
        detail.setCreateTime(base.getCreateTime());
        detail.setUpdateTime(base.getUpdateTime());
        detail.setAddresses(customerAddressRepository.findByCustomerIdOrderByDefaultFlagDescCreateTimeDesc(customer.getId()).stream()
                .map(this::toAddressVO)
                .collect(Collectors.toList()));
        detail.setOwnerLogs(customerOwnerLogRepository.findByCustomerIdOrderByCreateTimeDesc(customer.getId()).stream()
                .map(this::toOwnerLogVO)
                .collect(Collectors.toList()));
        return detail;
    }

    private CustomerAddressVO toAddressVO(CustomerAddress address) {
        CustomerAddressVO vo = new CustomerAddressVO();
        vo.setId(address.getId());
        vo.setCustomerId(address.getCustomer().getId());
        vo.setReceiverName(address.getReceiverName());
        vo.setReceiverPhone(address.getReceiverPhone());
        vo.setProvince(address.getProvince());
        vo.setCity(address.getCity());
        vo.setDistrict(address.getDistrict());
        vo.setDetailAddress(address.getDetailAddress());
        vo.setDefaultFlag(address.getDefaultFlag());
        vo.setRemark(address.getRemark());
        vo.setCreateTime(address.getCreateTime());
        vo.setUpdateTime(address.getUpdateTime());
        return vo;
    }

    private CustomerOwnerLogVO toOwnerLogVO(CustomerOwnerLog log) {
        CustomerOwnerLogVO vo = new CustomerOwnerLogVO();
        vo.setId(log.getId());
        vo.setCustomerId(log.getCustomer().getId());
        if (log.getFromOwner() != null) {
            vo.setFromOwnerUserId(log.getFromOwner().getId());
            vo.setFromOwnerUsername(log.getFromOwner().getUsername());
        }
        vo.setToOwnerUserId(log.getToOwner().getId());
        vo.setToOwnerUsername(log.getToOwner().getUsername());
        vo.setOperatorUserId(log.getOperator().getId());
        vo.setOperatorUsername(log.getOperator().getUsername());
        vo.setActionType(log.getActionType());
        vo.setRemark(log.getRemark());
        vo.setCreateTime(log.getCreateTime());
        return vo;
    }

    private void recordOwnerLog(Customer customer, User fromOwner, User toOwner, User operator, String actionType, String remark) {
        CustomerOwnerLog log = new CustomerOwnerLog();
        log.setCustomer(customer);
        log.setFromOwner(fromOwner);
        log.setToOwner(toOwner);
        log.setOperator(operator);
        log.setActionType(actionType);
        log.setRemark(trimToNull(remark));
        customerOwnerLogRepository.save(log);
    }

    private void clearDefaultAddresses(Long customerId) {
        customerAddressRepository.findByCustomerIdOrderByDefaultFlagDescCreateTimeDesc(customerId)
                .forEach(item -> item.setDefaultFlag(false));
    }

    private void applyDefaultRule(Long customerId, CustomerAddress address, Boolean requestedDefault, boolean creating) {
        if (creating) {
            boolean firstAddress = customerAddressRepository.countByCustomerId(customerId) == 0;
            boolean shouldDefault = firstAddress || Boolean.TRUE.equals(requestedDefault);
            if (shouldDefault) {
                clearDefaultAddresses(customerId);
            }
            address.setDefaultFlag(shouldDefault);
            return;
        }
        if (Boolean.TRUE.equals(requestedDefault)) {
            clearDefaultAddresses(customerId);
            address.setDefaultFlag(true);
        } else if (Boolean.FALSE.equals(requestedDefault)) {
            address.setDefaultFlag(false);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Result<PageResult<CustomerVO>> listCustomers(int page, int size, String keyword, Long ownerUserId,
                                                        String level, String status, String region) {
        int safePage = page <= 0 ? 1 : page;
        int safeSize = size <= 0 ? 10 : Math.min(size, 100);
        CustomerStatusEnum statusFilter = parseStatus(status);
        boolean admin = isAdmin();
        Long currentUserId = getCurrentUserId();

        Specification<Customer> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (!admin) {
                predicates.add(cb.equal(root.get("owner").get("id"), currentUserId));
            } else if (ownerUserId != null) {
                predicates.add(cb.equal(root.get("owner").get("id"), ownerUserId));
            }
            if (keyword != null && !keyword.isBlank()) {
                String like = "%" + keyword.trim() + "%";
                predicates.add(cb.or(
                        cb.like(root.get("customerNo"), like),
                        cb.like(root.get("name"), like),
                        cb.like(root.get("contactName"), like),
                        cb.like(root.get("contactPhone"), like)
                ));
            }
            if (level != null && !level.isBlank()) {
                predicates.add(cb.equal(root.get("level"), level.trim()));
            }
            if (statusFilter != null) {
                predicates.add(cb.equal(root.get("status"), statusFilter));
            }
            if (region != null && !region.isBlank()) {
                predicates.add(cb.like(root.get("region"), "%" + region.trim() + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        PageRequest pageable = PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Direction.DESC, "createTime"));
        Page<Customer> result = customerRepository.findAll(spec, pageable);
        List<CustomerVO> voList = result.getContent().stream()
                .map(this::toVO)
                .collect(Collectors.toList());
        return Result.ok(PageResult.of(new PageImpl<>(voList, pageable, result.getTotalElements())));
    }

    @Override
    @Transactional(readOnly = true)
    public Result<CustomerDetailVO> getCustomer(Long id) {
        Customer customer = getCustomerForRead(id);
        return Result.ok(toDetailVO(customer));
    }

    @Override
    @Transactional
    public Result<CustomerDetailVO> createCustomer(CustomerCreateRequest request) {
        User owner = resolveOwner(request.getOwnerUserId());
        User operator = getCurrentUser();
        Customer customer = new Customer();
        customer.setCustomerNo(generateCustomerNo());
        fillCustomer(customer, request, owner);
        customerRepository.save(customer);
        recordOwnerLog(customer, null, owner, operator, "ASSIGN", "创建客户时分配负责人");
        return Result.ok("客户创建成功", toDetailVO(customer));
    }

    @Override
    @Transactional
    public Result<CustomerDetailVO> updateCustomer(Long id, CustomerUpdateRequest request) {
        Customer customer = getCustomerForUpdate(id);
        fillCustomer(customer, request);
        customerRepository.save(customer);
        return Result.ok("客户更新成功", toDetailVO(customer));
    }

    @Override
    @Transactional
    public Result<CustomerVO> changeOwner(Long id, CustomerOwnerRequest request) {
        if (!isAdmin()) {
            throw new BusinessException(403, "只有管理员可以分配或转移客户负责人");
        }
        Customer customer = customerRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(404, "客户不存在"));
        User newOwner = getAvailableUser(request.getOwnerUserId());
        User oldOwner = customer.getOwner();
        if (oldOwner.getId().equals(newOwner.getId())) {
            return Result.ok("负责人未变化", toVO(customer));
        }
        customer.setOwner(newOwner);
        customerRepository.save(customer);
        recordOwnerLog(customer, oldOwner, newOwner, getCurrentUser(), "TRANSFER", request.getRemark());
        return Result.ok("负责人已更新", toVO(customer));
    }

    @Override
    @Transactional(readOnly = true)
    public Result<List<CustomerAddressVO>> listAddresses(Long customerId) {
        Customer customer = getCustomerForRead(customerId);
        List<CustomerAddressVO> addresses = customerAddressRepository.findByCustomerIdOrderByDefaultFlagDescCreateTimeDesc(customer.getId()).stream()
                .map(this::toAddressVO)
                .collect(Collectors.toList());
        return Result.ok(addresses);
    }

    @Override
    @Transactional
    public Result<CustomerAddressVO> createAddress(Long customerId, CustomerAddressRequest request) {
        Customer customer = getCustomerForUpdate(customerId);
        CustomerAddress address = new CustomerAddress();
        address.setCustomer(customer);
        fillAddress(address, request);
        applyDefaultRule(customerId, address, request.getDefaultFlag(), true);
        customerAddressRepository.save(address);
        return Result.ok("地址创建成功", toAddressVO(address));
    }

    @Override
    @Transactional
    public Result<CustomerAddressVO> updateAddress(Long customerId, Long addressId, CustomerAddressRequest request) {
        getCustomerForUpdate(customerId);
        CustomerAddress address = customerAddressRepository.findByCustomerIdAndId(customerId, addressId)
                .orElseThrow(() -> new BusinessException(404, "客户地址不存在"));
        fillAddress(address, request);
        applyDefaultRule(customerId, address, request.getDefaultFlag(), false);
        customerAddressRepository.save(address);
        return Result.ok("地址更新成功", toAddressVO(address));
    }

    @Override
    @Transactional
    public Result<CustomerAddressVO> setDefaultAddress(Long customerId, Long addressId) {
        getCustomerForUpdate(customerId);
        CustomerAddress address = customerAddressRepository.findByCustomerIdAndId(customerId, addressId)
                .orElseThrow(() -> new BusinessException(404, "客户地址不存在"));
        clearDefaultAddresses(customerId);
        address.setDefaultFlag(true);
        customerAddressRepository.save(address);
        return Result.ok("默认地址已更新", toAddressVO(address));
    }
}
