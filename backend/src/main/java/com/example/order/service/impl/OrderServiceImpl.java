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
import com.example.order.entity.OrderItem;
import com.example.order.entity.Product;
import com.example.order.entity.User;
import com.example.order.repository.CustomerAddressRepository;
import com.example.order.repository.CustomerRepository;
import com.example.order.repository.OrderRepository;
import com.example.order.repository.ProductRepository;
import com.example.order.repository.UserRepository;
import com.example.order.service.InventoryService;
import com.example.order.service.OrderService;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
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

    private record ResolvedOrderLine(Product product, int quantity) {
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

    private BigDecimal calculateLineAmount(BigDecimal unitPrice, int quantity, BigDecimal discount) {
        BigDecimal safeDiscount = discount != null ? discount : BigDecimal.ONE;
        return unitPrice.multiply(BigDecimal.valueOf(quantity)).multiply(safeDiscount);
    }

    private BigDecimal calculateProfit(BigDecimal amount, BigDecimal costPrice, int quantity) {
        if (amount == null || costPrice == null) {
            return null;
        }
        return amount.subtract(costPrice.multiply(BigDecimal.valueOf(quantity)));
    }

    private boolean hasOrderItems(Order order) {
        return order.getItems() != null && !order.getItems().isEmpty();
    }

    private OrderItem buildOrderItem(Order order, Product product, int quantity) {
        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setProduct(product);
        item.setProductNoSnapshot(limit(product.getProductNo(), 32));
        item.setProductNameSnapshot(limit(product.getName(), 100));
        item.setProductSpecSnapshot(limit(product.getSpec(), 100));
        item.setProductUnitSnapshot(limit(product.getUnit(), 20));
        item.setUnitPrice(product.getPrice());
        item.setCostPriceSnapshot(product.getCostPrice());
        item.setQuantity(quantity);
        item.setDiscount(BigDecimal.ONE);
        item.setLineAmount(calculateLineAmount(product.getPrice(), quantity, BigDecimal.ONE));
        item.setShippedQuantity(0);
        item.setReturnedQuantity(0);
        return item;
    }

    private OrderItemVO toItemVO(OrderItem item, boolean includeCost) {
        OrderItemVO vo = new OrderItemVO();
        vo.setId(item.getId());
        vo.setProductId(item.getProduct().getId());
        vo.setProductName(item.getProduct().getName());
        vo.setProductNoSnapshot(item.getProductNoSnapshot());
        vo.setProductNameSnapshot(item.getProductNameSnapshot());
        vo.setProductSpecSnapshot(item.getProductSpecSnapshot());
        vo.setProductUnitSnapshot(item.getProductUnitSnapshot());
        vo.setUnitPrice(item.getUnitPrice());
        if (includeCost) {
            vo.setCostPriceSnapshot(item.getCostPriceSnapshot());
            vo.setProfitAmount(calculateProfit(item.getLineAmount(), item.getCostPriceSnapshot(), item.getQuantity()));
        }
        vo.setQuantity(item.getQuantity());
        vo.setDiscount(item.getDiscount());
        vo.setLineAmount(item.getLineAmount());
        vo.setShippedQuantity(item.getShippedQuantity());
        vo.setReturnedQuantity(item.getReturnedQuantity());
        vo.setCreateTime(item.getCreateTime());
        vo.setUpdateTime(item.getUpdateTime());
        return vo;
    }

    private OrderItemVO toLegacyItemVO(Order order, boolean includeCost) {
        OrderItemVO vo = new OrderItemVO();
        if (order.getProduct() != null) {
            vo.setProductId(order.getProduct().getId());
            vo.setProductName(order.getProduct().getName());
        }
        vo.setProductNoSnapshot(order.getProductNoSnapshot());
        vo.setProductNameSnapshot(order.getProductNameSnapshot());
        vo.setProductSpecSnapshot(order.getProductSpecSnapshot());
        vo.setProductUnitSnapshot(order.getProductUnitSnapshot());
        vo.setUnitPrice(order.getUnitPrice());
        if (includeCost) {
            vo.setCostPriceSnapshot(order.getCostPriceSnapshot());
            vo.setProfitAmount(calculateProfit(order.getTotalAmount(), order.getCostPriceSnapshot(), order.getQuantity()));
        }
        vo.setQuantity(order.getQuantity());
        vo.setDiscount(BigDecimal.ONE);
        vo.setLineAmount(order.getTotalAmount());
        vo.setShippedQuantity(0);
        vo.setReturnedQuantity(0);
        vo.setCreateTime(order.getCreateTime());
        vo.setUpdateTime(order.getUpdateTime());
        return vo;
    }

    private List<OrderItemVO> toItemVOs(Order order, boolean includeCost) {
        if (hasOrderItems(order)) {
            return order.getItems().stream()
                    .map(item -> toItemVO(item, includeCost))
                    .collect(Collectors.toList());
        }
        if (order.getProduct() == null) {
            return List.of();
        }
        return List.of(toLegacyItemVO(order, includeCost));
    }

    private BigDecimal calculateCostAmount(Order order) {
        if (hasOrderItems(order)) {
            BigDecimal totalCost = BigDecimal.ZERO;
            for (OrderItem item : order.getItems()) {
                if (item.getCostPriceSnapshot() == null) {
                    return null;
                }
                totalCost = totalCost.add(item.getCostPriceSnapshot().multiply(BigDecimal.valueOf(item.getQuantity())));
            }
            return totalCost;
        }
        if (order.getCostPriceSnapshot() == null) {
            return null;
        }
        return order.getCostPriceSnapshot().multiply(BigDecimal.valueOf(order.getQuantity()));
    }

    private OrderVO toVO(Order order) {
        boolean includeCost = StpUtil.hasRole("ADMIN");
        List<OrderItemVO> itemVOs = toItemVOs(order, includeCost);
        OrderVO vo = new OrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUser().getId());
        vo.setUsername(order.getUser().getUsername());
        if (order.getProduct() != null) {
            vo.setProductId(order.getProduct().getId());
            vo.setProductName(order.getProduct().getName());
        }
        vo.setProductNoSnapshot(order.getProductNoSnapshot());
        vo.setProductNameSnapshot(order.getProductNameSnapshot());
        vo.setProductSpecSnapshot(order.getProductSpecSnapshot());
        vo.setProductUnitSnapshot(order.getProductUnitSnapshot());
        if (includeCost) {
            vo.setCostPriceSnapshot(itemVOs.isEmpty() ? order.getCostPriceSnapshot() : itemVOs.get(0).getCostPriceSnapshot());
            BigDecimal costAmount = calculateCostAmount(order);
            if (costAmount != null) {
                vo.setProfitAmount(order.getTotalAmount().subtract(costAmount));
            }
        }
        vo.setItems(itemVOs);
        vo.setItemCount(itemVOs.size());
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

    private LinkedHashMap<Long, Integer> parseItemRequests(List<OrderItemRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new BusinessException(400, "订单明细不能为空");
        }

        LinkedHashMap<Long, Integer> quantityByProduct = new LinkedHashMap<>();
        for (OrderItemRequest item : requests) {
            if (item == null || item.getProductId() == null) {
                throw new BusinessException(400, "产品不能为空");
            }
            if (item.getQuantity() == null || item.getQuantity() < 1) {
                throw new BusinessException(400, "订购数量必须大于0");
            }

            int oldQuantity = quantityByProduct.getOrDefault(item.getProductId(), 0);
            long mergedQuantity = (long) oldQuantity + item.getQuantity();
            if (mergedQuantity > Integer.MAX_VALUE) {
                throw new BusinessException(400, "订购数量过大");
            }
            quantityByProduct.put(item.getProductId(), (int) mergedQuantity);
        }
        return quantityByProduct;
    }

    private LinkedHashMap<Long, Integer> parseLegacyItem(Long productId, Integer quantity) {
        if (productId == null) {
            throw new BusinessException(400, "产品不能为空");
        }
        if (quantity == null || quantity < 1) {
            throw new BusinessException(400, "订购数量必须大于0");
        }
        LinkedHashMap<Long, Integer> quantityByProduct = new LinkedHashMap<>();
        quantityByProduct.put(productId, quantity);
        return quantityByProduct;
    }

    private Map<Long, Product> loadProductsForUpdate(Collection<Long> productIds) {
        Map<Long, Product> products = new HashMap<>();
        productIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .forEach(productId -> products.put(productId, getProductForUpdate(productId)));
        return products;
    }

    private List<ResolvedOrderLine> toResolvedLines(LinkedHashMap<Long, Integer> quantityByProduct,
                                                    Map<Long, Product> products) {
        List<ResolvedOrderLine> lines = new ArrayList<>();
        quantityByProduct.forEach((productId, quantity) -> lines.add(new ResolvedOrderLine(products.get(productId), quantity)));
        return lines;
    }

    private void validateCreateProductAvailability(Collection<ResolvedOrderLine> lines) {
        for (ResolvedOrderLine line : lines) {
            if (getProductStatus(line.product()) != ProductStatusEnum.ON_SALE) {
                throw new BusinessException(409, "商品当前不可下单");
            }
        }
    }

    private void validateUpdateProductAvailability(Map<Long, Integer> oldQuantities,
                                                   LinkedHashMap<Long, Integer> newQuantities,
                                                   Map<Long, Product> products) {
        newQuantities.forEach((productId, quantity) -> {
            int oldQuantity = oldQuantities.getOrDefault(productId, 0);
            Product product = products.get(productId);
            if (quantity > oldQuantity && getProductStatus(product) != ProductStatusEnum.ON_SALE) {
                throw new BusinessException(409, "商品当前不可下单");
            }
        });
    }

    private LinkedHashMap<Long, Integer> getOrderQuantityByProduct(Order order) {
        LinkedHashMap<Long, Integer> quantities = new LinkedHashMap<>();
        if (hasOrderItems(order)) {
            for (OrderItem item : order.getItems()) {
                quantities.merge(item.getProduct().getId(), item.getQuantity(), Integer::sum);
            }
            return quantities;
        }
        if (order.getProduct() != null) {
            quantities.put(order.getProduct().getId(), order.getQuantity());
        }
        return quantities;
    }

    private void recordOrderFlows(List<InventoryService.StockChange> changes,
                                  InventoryFlowTypeEnum flowType,
                                  Order order,
                                  User operator,
                                  String remark) {
        for (InventoryService.StockChange stockChange : changes) {
            inventoryService.recordOrderFlow(stockChange, flowType, order, operator, remark);
        }
    }

    private List<InventoryService.StockChange> occupyStock(Collection<ResolvedOrderLine> lines) {
        List<InventoryService.StockChange> changes = new ArrayList<>();
        for (ResolvedOrderLine line : lines) {
            changes.add(inventoryService.occupyStock(line.product(), line.quantity()));
        }
        return changes;
    }

    private List<InventoryService.StockChange> adjustOccupiedStock(Map<Long, Integer> oldQuantities,
                                                                    Map<Long, Integer> newQuantities,
                                                                    Map<Long, Product> products) {
        List<InventoryService.StockChange> changes = new ArrayList<>();
        Set<Long> affectedProductIds = new TreeSet<>();
        affectedProductIds.addAll(oldQuantities.keySet());
        affectedProductIds.addAll(newQuantities.keySet());

        for (Long productId : affectedProductIds) {
            int oldQuantity = oldQuantities.getOrDefault(productId, 0);
            int newQuantity = newQuantities.getOrDefault(productId, 0);
            int quantityDelta = newQuantity - oldQuantity;
            if (quantityDelta != 0) {
                changes.add(inventoryService.adjustOccupiedStock(products.get(productId), quantityDelta));
            }
        }
        return changes;
    }

    private List<InventoryService.StockChange> releaseStock(Map<Long, Integer> quantities, Map<Long, Product> products) {
        List<InventoryService.StockChange> changes = new ArrayList<>();
        for (Long productId : new TreeSet<>(quantities.keySet())) {
            changes.add(inventoryService.releaseStock(products.get(productId), quantities.get(productId)));
        }
        return changes;
    }

    private List<InventoryService.StockChange> outboundStock(Map<Long, Integer> quantities, Map<Long, Product> products) {
        List<InventoryService.StockChange> changes = new ArrayList<>();
        for (Long productId : new TreeSet<>(quantities.keySet())) {
            changes.add(inventoryService.outboundStock(products.get(productId), quantities.get(productId)));
        }
        return changes;
    }

    private void replaceOrderItems(Order order, List<ResolvedOrderLine> lines) {
        List<OrderItem> items = order.getItems();
        if (items == null) {
            items = new ArrayList<>();
            order.setItems(items);
        }
        items.clear();

        for (ResolvedOrderLine line : lines) {
            items.add(buildOrderItem(order, line.product(), line.quantity()));
        }
        syncOrderSummary(order);
    }

    private void syncOrderSummary(Order order) {
        if (!hasOrderItems(order)) {
            throw new BusinessException(400, "订单明细不能为空");
        }

        OrderItem firstItem = order.getItems().get(0);
        order.setProduct(firstItem.getProduct());
        order.setProductNoSnapshot(firstItem.getProductNoSnapshot());
        order.setProductNameSnapshot(firstItem.getProductNameSnapshot());
        order.setProductSpecSnapshot(firstItem.getProductSpecSnapshot());
        order.setProductUnitSnapshot(firstItem.getProductUnitSnapshot());
        order.setCostPriceSnapshot(firstItem.getCostPriceSnapshot());
        order.setUnitPrice(firstItem.getUnitPrice());

        int totalQuantity = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (OrderItem item : order.getItems()) {
            totalQuantity += item.getQuantity();
            totalAmount = totalAmount.add(item.getLineAmount());
        }
        order.setQuantity(totalQuantity);
        order.setTotalAmount(totalAmount);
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
                cq.distinct(true);
                String pattern = "%" + query.getProductName().trim() + "%";
                Join<Order, OrderItem> itemJoin = root.join("items", JoinType.LEFT);
                Join<OrderItem, Product> itemProductJoin = itemJoin.join("product", JoinType.LEFT);
                predicates.add(cb.or(
                        cb.like(root.get("product").get("name"), pattern),
                        cb.like(root.get("productNameSnapshot"), pattern),
                        cb.like(itemProductJoin.get("name"), pattern),
                        cb.like(itemJoin.get("productNameSnapshot"), pattern)
                ));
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

        LinkedHashMap<Long, Integer> quantityByProduct = request.getItems() != null
                ? parseItemRequests(request.getItems())
                : parseLegacyItem(request.getProductId(), request.getQuantity());
        Map<Long, Product> products = loadProductsForUpdate(quantityByProduct.keySet());
        List<ResolvedOrderLine> lines = toResolvedLines(quantityByProduct, products);
        validateCreateProductAvailability(lines);
        List<InventoryService.StockChange> stockChanges = occupyStock(lines);
        OrderAddressSnapshot addressSnapshot = resolveAddressSnapshot(request.getCustomerId(), request.getCustomerAddressId());

        User user = userRepository.findById(currentUserId).orElseThrow();

        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setUser(user);
        order.setAddress(limit(trimToNull(request.getAddress()), 255));
        applyAddressSnapshot(order, addressSnapshot);
        order.setStatus(OrderStatusEnum.PENDING);
        replaceOrderItems(order, lines);

        orderRepository.save(order);
        recordOrderFlows(stockChanges, InventoryFlowTypeEnum.ORDER_OCCUPY, order, user, "订单创建占用库存");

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
        List<InventoryService.StockChange> stockChanges = List.of();

        if (request.getItems() != null || request.getQuantity() != null) {
            LinkedHashMap<Long, Integer> oldQuantities = getOrderQuantityByProduct(order);
            LinkedHashMap<Long, Integer> newQuantities = request.getItems() != null
                    ? parseItemRequests(request.getItems())
                    : parseLegacyItem(order.getProduct().getId(), request.getQuantity());
            Set<Long> productIds = new TreeSet<>();
            productIds.addAll(oldQuantities.keySet());
            productIds.addAll(newQuantities.keySet());
            Map<Long, Product> products = loadProductsForUpdate(productIds);
            validateUpdateProductAvailability(oldQuantities, newQuantities, products);
            List<ResolvedOrderLine> lines = toResolvedLines(newQuantities, products);
            stockChanges = adjustOccupiedStock(oldQuantities, newQuantities, products);
            replaceOrderItems(order, lines);
        }

        if (request.getAddress() != null) {
            order.setAddress(limit(trimToNull(request.getAddress()), 255));
        }
        OrderAddressSnapshot addressSnapshot = resolveAddressSnapshot(request.getCustomerId(), request.getCustomerAddressId());
        applyAddressSnapshot(order, addressSnapshot);

        orderRepository.save(order);
        recordOrderFlows(stockChanges, InventoryFlowTypeEnum.ORDER_OCCUPY_ADJUST, order, operator, "订单修改调整占用库存");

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
            LinkedHashMap<Long, Integer> quantities = getOrderQuantityByProduct(order);
            Map<Long, Product> products = loadProductsForUpdate(quantities.keySet());
            List<InventoryService.StockChange> stockChanges = releaseStock(quantities, products);
            recordOrderFlows(stockChanges, InventoryFlowTypeEnum.ORDER_RELEASE, order, operator, "删除待处理订单释放库存");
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
        LinkedHashMap<Long, Integer> quantities = getOrderQuantityByProduct(order);
        Map<Long, Product> products = loadProductsForUpdate(quantities.keySet());
        if (newStatus == OrderStatusEnum.CANCELLED) {
            List<InventoryService.StockChange> stockChanges = releaseStock(quantities, products);
            recordOrderFlows(stockChanges, InventoryFlowTypeEnum.ORDER_RELEASE, order, operator, "取消待处理订单释放库存");
        } else if (newStatus == OrderStatusEnum.DONE) {
            List<InventoryService.StockChange> stockChanges = outboundStock(quantities, products);
            recordOrderFlows(stockChanges, InventoryFlowTypeEnum.OUTBOUND, order, operator, "完成订单扣减实际库存并释放占用");
        }
        order.setStatus(newStatus);

        orderRepository.save(order);

        return Result.ok("订单状态已更新为" + newStatus.getText(), null);
    }
}
