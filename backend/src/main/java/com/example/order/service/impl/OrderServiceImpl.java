package com.example.order.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.example.order.common.BusinessException;
import com.example.order.common.InventoryFlowTypeEnum;
import com.example.order.common.OrderStatusEnum;
import com.example.order.common.ProductStatusEnum;
import com.example.order.common.Result;
import com.example.order.dto.*;
import com.example.order.entity.Customer;
import com.example.order.entity.CustomerAddress;
import com.example.order.entity.Order;
import com.example.order.entity.Product;
import com.example.order.entity.User;
import com.example.order.repository.CustomerAddressRepository;
import com.example.order.repository.CustomerRepository;
import com.example.order.repository.OrderRepository;
import com.example.order.repository.ProductRepository;
import com.example.order.repository.UserRepository;
import com.example.order.service.InventoryService;
import com.example.order.service.OrderService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final CustomerAddressRepository customerAddressRepository;
    private final InventoryService inventoryService;

    private record OrderAddressSnapshot(Customer customer, CustomerAddress address, String addressText) {
    }

    private Long getCurrentUserId() {
        return StpUtil.getLoginIdAsLong();
    }

    private String generateOrderNo() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
        Random random = new Random();
        String orderNo;
        do {
            orderNo = "ORD" + sdf.format(new Date()) + String.format("%04d", random.nextInt(10000));
        } while (orderRepository.findByOrderNo(orderNo).isPresent());
        return orderNo;
    }

    private OrderVO toVO(Order order) {
        boolean includeCost = StpUtil.hasRole("ADMIN");
        OrderVO vo = new OrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUser().getId());
        vo.setUsername(order.getUser().getUsername());
        vo.setProductId(order.getProduct().getId());
        vo.setProductName(order.getProduct().getName());
        vo.setProductNoSnapshot(order.getProductNoSnapshot());
        vo.setProductNameSnapshot(order.getProductNameSnapshot());
        vo.setProductSpecSnapshot(order.getProductSpecSnapshot());
        vo.setProductUnitSnapshot(order.getProductUnitSnapshot());
        if (includeCost && order.getCostPriceSnapshot() != null) {
            vo.setCostPriceSnapshot(order.getCostPriceSnapshot());
            vo.setProfitAmount(order.getTotalAmount().subtract(order.getCostPriceSnapshot().multiply(BigDecimal.valueOf(order.getQuantity()))));
        }
        if (order.getCustomer() != null) {
            vo.setCustomerId(order.getCustomer().getId());
            vo.setCustomerName(order.getCustomer().getName());
        }
        if (order.getCustomerAddress() != null) {
            vo.setCustomerAddressId(order.getCustomerAddress().getId());
        }
        if (order.getOwnerUser() != null) {
            vo.setOwnerUserId(order.getOwnerUser().getId());
            vo.setOwnerUsername(order.getOwnerUser().getUsername());
        }
        vo.setCustomerNameSnapshot(order.getCustomerNameSnapshot());
        vo.setCustomerContactNameSnapshot(order.getCustomerContactNameSnapshot());
        vo.setCustomerContactPhoneSnapshot(order.getCustomerContactPhoneSnapshot());
        vo.setAddressSnapshot(order.getAddressSnapshot());
        vo.setUnitPrice(order.getUnitPrice());
        vo.setQuantity(order.getQuantity());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setAddress(order.getAddress());
        vo.setStatus(order.getStatus().getCode());
        vo.setStatusText(order.getStatus().getText());
        vo.setCreateTime(order.getCreateTime());
        vo.setUpdateTime(order.getUpdateTime());
        return vo;
    }

    private Product getProductForUpdate(Long productId) {
        return productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new BusinessException(404, "产品不存在"));
    }

    private ProductStatusEnum getProductStatus(Product product) {
        return product.getStatus() != null ? product.getStatus() : ProductStatusEnum.ON_SALE;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String limit(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    private boolean hasCustomerAddress(Long customerId, Long customerAddressId) {
        return customerId != null || customerAddressId != null;
    }

    private OrderAddressSnapshot resolveAddressSnapshot(Long customerId, Long customerAddressId) {
        if (!hasCustomerAddress(customerId, customerAddressId)) {
            return null;
        }
        if (customerId == null || customerAddressId == null) {
            throw new BusinessException(400, "创建客户订单时必须同时选择客户和地址");
        }

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new BusinessException(404, "客户不存在"));
        if (!StpUtil.hasRole("ADMIN") && !customer.getOwner().getId().equals(getCurrentUserId())) {
            throw new BusinessException(403, "无权使用该客户创建订单");
        }

        CustomerAddress address = customerAddressRepository.findByCustomerIdAndId(customerId, customerAddressId)
                .orElseThrow(() -> new BusinessException(404, "客户地址不存在"));
        String addressText = Stream.of(address.getProvince(), address.getCity(), address.getDistrict(), address.getDetailAddress())
                .filter(Objects::nonNull)
                .filter(item -> !item.isBlank())
                .collect(Collectors.joining(" "));
        String snapshotText = "%s，收货人：%s，电话：%s".formatted(addressText, address.getReceiverName(), address.getReceiverPhone());
        return new OrderAddressSnapshot(customer, address, snapshotText);
    }

    private void applyAddressSnapshot(Order order, OrderAddressSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        Customer customer = snapshot.customer();
        order.setCustomer(customer);
        order.setCustomerAddress(snapshot.address());
        order.setOwnerUser(customer.getOwner());
        order.setCustomerNameSnapshot(limit(customer.getName(), 100));
        order.setCustomerContactNameSnapshot(limit(customer.getContactName(), 50));
        order.setCustomerContactPhoneSnapshot(limit(customer.getContactPhone(), 30));
        order.setAddressSnapshot(limit(snapshot.addressText(), 500));
        order.setAddress(limit(snapshot.addressText(), 255));
    }

    private void applyProductSnapshot(Order order, Product product) {
        order.setProductNoSnapshot(limit(product.getProductNo(), 32));
        order.setProductNameSnapshot(limit(product.getName(), 100));
        order.setProductSpecSnapshot(limit(product.getSpec(), 100));
        order.setProductUnitSnapshot(limit(product.getUnit(), 20));
        order.setCostPriceSnapshot(product.getCostPrice());
    }

    @Override
    @Transactional(readOnly = true)
    public Result<PageResult<OrderVO>> listOrders(OrderQueryRequest query) {
        Long currentUserId = getCurrentUserId();
        boolean isAdmin = StpUtil.hasRole("ADMIN");
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        Specification<Order> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (!isAdmin) {
                predicates.add(cb.equal(root.get("user").get("id"), currentUserId));
            }

            if (query.getProductName() != null && !query.getProductName().isBlank()) {
                predicates.add(cb.like(root.get("product").get("name"), "%" + query.getProductName() + "%"));
            }

            if (query.getStatus() != null) {
                predicates.add(cb.equal(root.get("status"), OrderStatusEnum.getByCode(query.getStatus())));
            }

            if (isAdmin) {
                if (query.getUserId() != null) {
                    predicates.add(cb.equal(root.get("user").get("id"), query.getUserId()));
                }
                if (query.getUsername() != null && !query.getUsername().isBlank()) {
                    predicates.add(cb.like(root.get("user").get("username"), "%" + query.getUsername() + "%"));
                }
            }

            try {
                if (query.getStartTime() != null && !query.getStartTime().isBlank()) {
                    LocalDateTime start = LocalDateTime.parse(query.getStartTime(), formatter);
                    predicates.add(cb.greaterThanOrEqualTo(root.get("createTime"), start));
                }
                if (query.getEndTime() != null && !query.getEndTime().isBlank()) {
                    LocalDateTime end = LocalDateTime.parse(query.getEndTime(), formatter);
                    predicates.add(cb.lessThanOrEqualTo(root.get("createTime"), end));
                }
            } catch (Exception e) {
                throw new BusinessException(400, "时间格式错误");
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        PageRequest pageable = PageRequest.of(
                query.getPage() - 1,
                query.getSize(),
                Sort.by(Sort.Direction.DESC, "createTime")
        );

        Page<Order> page = orderRepository.findAll(spec, pageable);
        List<OrderVO> voList = page.getContent().stream()
                .map(this::toVO)
                .collect(Collectors.toList());

        Page<OrderVO> result = new PageImpl<>(voList, pageable, page.getTotalElements());
        return Result.ok(PageResult.of(result));
    }

    @Override
    @Transactional(readOnly = true)
    public Result<OrderVO> getOrder(Long id) {
        Long currentUserId = getCurrentUserId();
        boolean isAdmin = StpUtil.hasRole("ADMIN");
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "订单不存在"));

        if (!isAdmin && !order.getUser().getId().equals(currentUserId)) {
            throw new BusinessException(403, "无权访问此订单");
        }

        return Result.ok(toVO(order));
    }

    @Override
    @Transactional
    public Result<?> createOrder(OrderCreateRequest request) {
        Long currentUserId = getCurrentUserId();

        Product product = getProductForUpdate(request.getProductId());
        if (getProductStatus(product) != ProductStatusEnum.ON_SALE) {
            throw new BusinessException(409, "商品当前不可下单");
        }
        InventoryService.StockChange stockChange = inventoryService.occupyStock(product, request.getQuantity());
        OrderAddressSnapshot addressSnapshot = resolveAddressSnapshot(request.getCustomerId(), request.getCustomerAddressId());

        User user = userRepository.findById(currentUserId).orElseThrow();

        BigDecimal totalAmount = product.getPrice().multiply(BigDecimal.valueOf(request.getQuantity()));

        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setUser(user);
        order.setProduct(product);
        applyProductSnapshot(order, product);
        order.setUnitPrice(product.getPrice());
        order.setQuantity(request.getQuantity());
        order.setTotalAmount(totalAmount);
        order.setAddress(limit(trimToNull(request.getAddress()), 255));
        applyAddressSnapshot(order, addressSnapshot);
        order.setStatus(OrderStatusEnum.PENDING);

        orderRepository.save(order);
        inventoryService.recordOrderFlow(stockChange, InventoryFlowTypeEnum.ORDER_OCCUPY, order, user, "订单创建占用库存");

        return Result.ok("订单创建成功", Map.of("id", order.getId(), "orderNo", order.getOrderNo()));
    }

    @Override
    @Transactional
    public Result<?> updateOrder(Long id, OrderUpdateRequest request) {
        Long currentUserId = getCurrentUserId();

        Order order = orderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(404, "订单不存在"));

        if (!order.getUser().getId().equals(currentUserId)) {
            throw new BusinessException(403, "无权操作此订单");
        }

        if (order.getStatus() != OrderStatusEnum.PENDING) {
            throw new BusinessException(409, "仅待处理状态的订单可修改");
        }

        User operator = userRepository.findById(currentUserId).orElseThrow();
        Product product = getProductForUpdate(order.getProduct().getId());
        int quantityDelta = request.getQuantity() - order.getQuantity();
        InventoryService.StockChange stockChange = quantityDelta == 0
                ? null
                : inventoryService.adjustOccupiedStock(product, quantityDelta);

        order.setQuantity(request.getQuantity());
        order.setAddress(limit(trimToNull(request.getAddress()), 255));
        OrderAddressSnapshot addressSnapshot = resolveAddressSnapshot(request.getCustomerId(), request.getCustomerAddressId());
        applyAddressSnapshot(order, addressSnapshot);

        BigDecimal totalAmount = order.getUnitPrice().multiply(BigDecimal.valueOf(request.getQuantity()));
        order.setTotalAmount(totalAmount);

        orderRepository.save(order);
        if (stockChange != null) {
            inventoryService.recordOrderFlow(stockChange, InventoryFlowTypeEnum.ORDER_OCCUPY_ADJUST, order, operator, "订单修改调整占用库存");
        }

        return Result.ok("订单修改成功", null);
    }

    @Override
    @Transactional
    public Result<?> deleteOrder(Long id) {
        Long currentUserId = getCurrentUserId();
        boolean isAdmin = StpUtil.hasRole("ADMIN");

        Order order = orderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(404, "订单不存在"));

        if (!isAdmin && !order.getUser().getId().equals(currentUserId)) {
            throw new BusinessException(403, "无权操作此订单");
        }

        if (order.getStatus() == OrderStatusEnum.DONE) {
            throw new BusinessException(409, "已完成订单不可删除");
        }

        User operator = userRepository.findById(currentUserId).orElseThrow();
        if (order.getStatus() == OrderStatusEnum.PENDING) {
            Product product = getProductForUpdate(order.getProduct().getId());
            InventoryService.StockChange stockChange = inventoryService.releaseStock(product, order.getQuantity());
            inventoryService.recordOrderFlow(stockChange, InventoryFlowTypeEnum.ORDER_RELEASE, order, operator, "删除待处理订单释放库存");
        }

        orderRepository.delete(order);

        return Result.ok("订单删除成功", null);
    }

    @Override
    @Transactional
    public Result<?> changeStatus(Long id, OrderStatusRequest request) {
        Long currentUserId = getCurrentUserId();
        boolean isAdmin = StpUtil.hasRole("ADMIN");

        Order order = orderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(404, "订单不存在"));

        if (!isAdmin && !order.getUser().getId().equals(currentUserId)) {
            throw new BusinessException(403, "无权操作此订单");
        }

        if (order.getStatus() != OrderStatusEnum.PENDING) {
            throw new BusinessException(409, "当前订单状态不可变更，仅待处理订单可操作");
        }

        int targetStatus = request.getStatus();
        if (targetStatus != 1 && targetStatus != 2) {
            throw new BusinessException(400, "无效的状态值，仅支持1(已完成)和2(已取消)");
        }

        User operator = userRepository.findById(currentUserId).orElseThrow();
        OrderStatusEnum newStatus = OrderStatusEnum.getByCode(targetStatus);
        if (newStatus == OrderStatusEnum.CANCELLED) {
            Product product = getProductForUpdate(order.getProduct().getId());
            InventoryService.StockChange stockChange = inventoryService.releaseStock(product, order.getQuantity());
            inventoryService.recordOrderFlow(stockChange, InventoryFlowTypeEnum.ORDER_RELEASE, order, operator, "取消待处理订单释放库存");
        } else if (newStatus == OrderStatusEnum.DONE) {
            Product product = getProductForUpdate(order.getProduct().getId());
            InventoryService.StockChange stockChange = inventoryService.outboundStock(product, order.getQuantity());
            inventoryService.recordOrderFlow(stockChange, InventoryFlowTypeEnum.OUTBOUND, order, operator, "完成订单扣减实际库存并释放占用");
        }
        order.setStatus(newStatus);

        orderRepository.save(order);

        return Result.ok("订单状态已更新为" + newStatus.getText(), null);
    }
}
