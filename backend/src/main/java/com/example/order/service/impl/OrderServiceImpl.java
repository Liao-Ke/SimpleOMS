package com.example.order.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.example.order.common.ApprovalStatusEnum;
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
import com.example.order.service.FinanceService;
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
import java.math.RoundingMode;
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
    private final FinanceService financeService;

    private record OrderAddressSnapshot(Customer customer, CustomerAddress address, String addressText) {
    }

    private static final BigDecimal MONEY_ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private static final BigDecimal MAX_DISCOUNT = BigDecimal.ONE.setScale(2, RoundingMode.HALF_UP);
    private static final BigDecimal APPROVAL_CONCESSION_RATE_THRESHOLD = new BigDecimal("0.2000");

    private record OrderLineDraft(int quantity, BigDecimal discount) {
    }

    private record ResolvedOrderLine(Product product, int quantity, BigDecimal discount) {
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
        BigDecimal safeDiscount = discount != null ? discount : MAX_DISCOUNT;
        return unitPrice.multiply(BigDecimal.valueOf(quantity)).multiply(safeDiscount).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateProfit(BigDecimal amount, BigDecimal costPrice, int quantity) {
        if (amount == null || costPrice == null) {
            return null;
        }
        return amount.subtract(costPrice.multiply(BigDecimal.valueOf(quantity)));
    }

    private BigDecimal money(BigDecimal value) {
        if (value == null) {
            return MONEY_ZERO;
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private boolean isDiscountAllowed(Product product) {
        return product.getDiscountAllowed() == null || product.getDiscountAllowed();
    }

    private BigDecimal defaultDiscount(Product product) {
        if (!isDiscountAllowed(product)) {
            return MAX_DISCOUNT;
        }
        return product.getDefaultDiscount() != null ? product.getDefaultDiscount() : MAX_DISCOUNT;
    }

    private BigDecimal resolveDiscount(Product product, BigDecimal requestedDiscount) {
        BigDecimal discount = requestedDiscount != null ? requestedDiscount : defaultDiscount(product);
        if (discount == null) {
            discount = MAX_DISCOUNT;
        }
        if (discount.compareTo(BigDecimal.ZERO) < 0 || discount.compareTo(MAX_DISCOUNT) > 0) {
            throw new BusinessException(400, "商品折扣必须在0到1之间");
        }
        if (!isDiscountAllowed(product) && discount.compareTo(MAX_DISCOUNT) != 0) {
            throw new BusinessException(400, "该商品不允许优惠");
        }
        return discount.setScale(2, RoundingMode.HALF_UP);
    }

    private boolean hasOrderItems(Order order) {
        return order.getItems() != null && !order.getItems().isEmpty();
    }

    private OrderItem buildOrderItem(Order order, Product product, int quantity, BigDecimal discount) {
        BigDecimal originalAmount = money(product.getPrice().multiply(BigDecimal.valueOf(quantity)));
        BigDecimal discountedAmount = calculateLineAmount(product.getPrice(), quantity, discount);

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
        item.setDiscount(discount);
        item.setOriginalAmount(originalAmount);
        item.setProductDiscountAmount(money(originalAmount.subtract(discountedAmount)));
        item.setOrderDiscountAmount(MONEY_ZERO);
        item.setLineAmount(discountedAmount);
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
        vo.setOriginalAmount(item.getOriginalAmount());
        vo.setProductDiscountAmount(item.getProductDiscountAmount());
        vo.setOrderDiscountAmount(item.getOrderDiscountAmount());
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
        vo.setDiscount(MAX_DISCOUNT);
        vo.setOriginalAmount(order.getOriginalAmount() != null ? order.getOriginalAmount() : order.getTotalAmount());
        vo.setProductDiscountAmount(order.getProductDiscountAmount() != null ? order.getProductDiscountAmount() : MONEY_ZERO);
        vo.setOrderDiscountAmount(order.getOrderDiscountAmount() != null ? order.getOrderDiscountAmount() : MONEY_ZERO);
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
        vo.setOriginalAmount(order.getOriginalAmount() != null ? order.getOriginalAmount() : order.getTotalAmount());
        vo.setProductDiscountAmount(order.getProductDiscountAmount() != null ? order.getProductDiscountAmount() : MONEY_ZERO);
        vo.setOrderDiscountAmount(order.getOrderDiscountAmount() != null ? order.getOrderDiscountAmount() : MONEY_ZERO);
        vo.setConcessionAmount(order.getConcessionAmount() != null ? order.getConcessionAmount() : MONEY_ZERO);
        vo.setConcessionRate(order.getConcessionRate() != null ? order.getConcessionRate() : BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP));
        FinanceSummaryVO financeSummary = financeService.calculateSummary(order);
        vo.setReceivedAmount(financeSummary.getReceivedAmount());
        vo.setRefundedAmount(financeSummary.getRefundedAmount());
        vo.setNetReceivedAmount(financeSummary.getNetReceivedAmount());
        vo.setUnpaidAmount(financeSummary.getUnpaidAmount());
        vo.setPaymentStatus(financeSummary.getPaymentStatus());
        vo.setPaymentStatusText(financeSummary.getPaymentStatusText());
        ApprovalStatusEnum approvalStatus = order.getApprovalStatus() != null ? order.getApprovalStatus() : ApprovalStatusEnum.NOT_REQUIRED;
        vo.setApprovalStatus(approvalStatus.getCode());
        vo.setApprovalStatusText(approvalStatus.getText());
        vo.setApprovalReason(order.getApprovalReason());
        if (order.getApprovalOperatorUser() != null) {
            vo.setApprovalOperatorUserId(order.getApprovalOperatorUser().getId());
            vo.setApprovalOperatorUsername(order.getApprovalOperatorUser().getUsername());
        }
        vo.setApprovalRemark(order.getApprovalRemark());
        vo.setApprovalTime(order.getApprovalTime());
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

    private LinkedHashMap<Long, OrderLineDraft> parseItemRequests(List<OrderItemRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new BusinessException(400, "订单明细不能为空");
        }

        LinkedHashMap<Long, OrderLineDraft> drafts = new LinkedHashMap<>();
        for (OrderItemRequest item : requests) {
            if (item == null || item.getProductId() == null) {
                throw new BusinessException(400, "产品不能为空");
            }
            if (item.getQuantity() == null || item.getQuantity() < 1) {
                throw new BusinessException(400, "订购数量必须大于0");
            }
            if (drafts.containsKey(item.getProductId())) {
                throw new BusinessException(400, "订单明细不能重复选择商品");
            }
            drafts.put(item.getProductId(), new OrderLineDraft(item.getQuantity(), item.getDiscount()));
        }
        return drafts;
    }

    private LinkedHashMap<Long, OrderLineDraft> parseLegacyItem(Long productId, Integer quantity) {
        if (productId == null) {
            throw new BusinessException(400, "产品不能为空");
        }
        if (quantity == null || quantity < 1) {
            throw new BusinessException(400, "订购数量必须大于0");
        }
        LinkedHashMap<Long, OrderLineDraft> drafts = new LinkedHashMap<>();
        drafts.put(productId, new OrderLineDraft(quantity, MAX_DISCOUNT));
        return drafts;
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

    private List<ResolvedOrderLine> toResolvedLines(LinkedHashMap<Long, OrderLineDraft> drafts,
                                                    Map<Long, Product> products) {
        List<ResolvedOrderLine> lines = new ArrayList<>();
        drafts.forEach((productId, draft) -> {
            Product product = products.get(productId);
            lines.add(new ResolvedOrderLine(product, draft.quantity(), resolveDiscount(product, draft.discount())));
        });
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
                                                   LinkedHashMap<Long, OrderLineDraft> newDrafts,
                                                   Map<Long, Product> products) {
        newDrafts.forEach((productId, draft) -> {
            int oldQuantity = oldQuantities.getOrDefault(productId, 0);
            Product product = products.get(productId);
            if (draft.quantity() > oldQuantity && getProductStatus(product) != ProductStatusEnum.ON_SALE) {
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

    private void replaceOrderItems(Order order, List<ResolvedOrderLine> lines, BigDecimal requestedOrderDiscountAmount) {
        List<OrderItem> items = order.getItems();
        if (items == null) {
            items = new ArrayList<>();
            order.setItems(items);
        }
        items.clear();

        for (ResolvedOrderLine line : lines) {
            items.add(buildOrderItem(order, line.product(), line.quantity(), line.discount()));
        }
        syncOrderSummary(order, requestedOrderDiscountAmount);
    }

    private OrderItem buildLegacyOrderItem(Order order) {
        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setProduct(order.getProduct());
        item.setProductNoSnapshot(order.getProductNoSnapshot());
        item.setProductNameSnapshot(order.getProductNameSnapshot());
        item.setProductSpecSnapshot(order.getProductSpecSnapshot());
        item.setProductUnitSnapshot(order.getProductUnitSnapshot());
        item.setUnitPrice(order.getUnitPrice());
        item.setCostPriceSnapshot(order.getCostPriceSnapshot());
        item.setQuantity(order.getQuantity());
        item.setDiscount(MAX_DISCOUNT);
        item.setOriginalAmount(order.getOriginalAmount() != null ? order.getOriginalAmount() : order.getTotalAmount());
        item.setProductDiscountAmount(order.getProductDiscountAmount() != null ? order.getProductDiscountAmount() : MONEY_ZERO);
        item.setOrderDiscountAmount(order.getOrderDiscountAmount() != null ? order.getOrderDiscountAmount() : MONEY_ZERO);
        item.setLineAmount(order.getTotalAmount());
        item.setShippedQuantity(0);
        item.setReturnedQuantity(0);
        return item;
    }

    private void ensureItemsForSummary(Order order) {
        if (hasOrderItems(order)) {
            return;
        }
        if (order.getProduct() == null) {
            return;
        }
        List<OrderItem> items = order.getItems();
        if (items == null) {
            items = new ArrayList<>();
            order.setItems(items);
        }
        items.add(buildLegacyOrderItem(order));
    }

    private String approvalThresholdText() {
        return APPROVAL_CONCESSION_RATE_THRESHOLD.multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP)
                .toPlainString() + "%";
    }

    private boolean needsConcessionApproval(Order order) {
        return order.getConcessionRate() != null
                && order.getConcessionRate().compareTo(APPROVAL_CONCESSION_RATE_THRESHOLD) > 0;
    }

    private void clearApprovalDecision(Order order) {
        order.setApprovalOperatorUser(null);
        order.setApprovalRemark(null);
        order.setApprovalTime(null);
    }

    private void syncApprovalAfterPricing(Order order) {
        if (!needsConcessionApproval(order)) {
            order.setApprovalStatus(ApprovalStatusEnum.NOT_REQUIRED);
            order.setApprovalReason(null);
            clearApprovalDecision(order);
            return;
        }

        order.setApprovalStatus(ApprovalStatusEnum.PENDING);
        order.setApprovalReason("总让利比例超过当前基础阈值 " + approvalThresholdText());
        clearApprovalDecision(order);
    }

    private String normalizeApprovalAction(String action) {
        return action == null ? "" : action.trim().toUpperCase(Locale.ROOT);
    }

    private void ensureOrderApprovalPassed(Order order) {
        ApprovalStatusEnum approvalStatus = order.getApprovalStatus() != null
                ? order.getApprovalStatus()
                : ApprovalStatusEnum.NOT_REQUIRED;
        if (approvalStatus == ApprovalStatusEnum.PENDING) {
            throw new BusinessException(409, "订单优惠待审批，审批通过后才能完成订单");
        }
        if (approvalStatus == ApprovalStatusEnum.REJECTED) {
            throw new BusinessException(409, "订单优惠审批已拒绝，不能完成订单");
        }
    }

    private void resetItemAmountBeforeOrderDiscount(OrderItem item) {
        BigDecimal discount = item.getDiscount() != null ? item.getDiscount() : MAX_DISCOUNT;
        BigDecimal originalAmount = money(item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
        BigDecimal discountedAmount = calculateLineAmount(item.getUnitPrice(), item.getQuantity(), discount);
        item.setOriginalAmount(originalAmount);
        item.setProductDiscountAmount(money(originalAmount.subtract(discountedAmount)));
        item.setOrderDiscountAmount(MONEY_ZERO);
        item.setLineAmount(discountedAmount);
    }

    private void syncOrderSummary(Order order, BigDecimal requestedOrderDiscountAmount) {
        ensureItemsForSummary(order);
        if (!hasOrderItems(order)) {
            throw new BusinessException(400, "订单明细不能为空");
        }

        BigDecimal orderDiscountAmount = money(requestedOrderDiscountAmount);
        if (orderDiscountAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(400, "订单优惠金额不能小于0");
        }

        BigDecimal eligibleAmount = MONEY_ZERO;
        List<OrderItem> eligibleItems = new ArrayList<>();
        for (OrderItem item : order.getItems()) {
            resetItemAmountBeforeOrderDiscount(item);
            if (isDiscountAllowed(item.getProduct()) && item.getLineAmount().compareTo(BigDecimal.ZERO) > 0) {
                eligibleAmount = eligibleAmount.add(item.getLineAmount());
                eligibleItems.add(item);
            }
        }

        if (orderDiscountAmount.compareTo(BigDecimal.ZERO) > 0 && eligibleItems.isEmpty()) {
            throw new BusinessException(400, "订单中不存在可优惠商品，不能设置订单优惠");
        }
        if (orderDiscountAmount.compareTo(eligibleAmount) > 0) {
            throw new BusinessException(400, "订单优惠金额不能超过可优惠商品折扣后金额");
        }

        BigDecimal remainingDiscount = orderDiscountAmount;
        for (int i = 0; i < eligibleItems.size(); i++) {
            OrderItem item = eligibleItems.get(i);
            BigDecimal allocatedDiscount = i == eligibleItems.size() - 1
                    ? remainingDiscount
                    : orderDiscountAmount.multiply(item.getLineAmount()).divide(eligibleAmount, 2, RoundingMode.HALF_UP);
            item.setOrderDiscountAmount(money(allocatedDiscount));
            remainingDiscount = remainingDiscount.subtract(item.getOrderDiscountAmount());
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
        BigDecimal originalAmount = MONEY_ZERO;
        BigDecimal productDiscountAmount = MONEY_ZERO;
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (OrderItem item : order.getItems()) {
            BigDecimal itemOrderDiscountAmount = item.getOrderDiscountAmount() != null ? item.getOrderDiscountAmount() : MONEY_ZERO;
            item.setLineAmount(money(item.getLineAmount().subtract(itemOrderDiscountAmount)));
            totalQuantity += item.getQuantity();
            totalAmount = totalAmount.add(item.getLineAmount());
            originalAmount = originalAmount.add(item.getOriginalAmount());
            productDiscountAmount = productDiscountAmount.add(item.getProductDiscountAmount());
        }
        order.setQuantity(totalQuantity);
        order.setOriginalAmount(money(originalAmount));
        order.setProductDiscountAmount(money(productDiscountAmount));
        order.setOrderDiscountAmount(orderDiscountAmount);
        order.setTotalAmount(money(totalAmount));

        BigDecimal concessionAmount = money(order.getOriginalAmount().subtract(order.getTotalAmount()));
        order.setConcessionAmount(concessionAmount);
        order.setConcessionRate(order.getOriginalAmount().compareTo(BigDecimal.ZERO) == 0
                ? BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP)
                : concessionAmount.divide(order.getOriginalAmount(), 4, RoundingMode.HALF_UP));
        syncApprovalAfterPricing(order);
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

        LinkedHashMap<Long, OrderLineDraft> lineDrafts = request.getItems() != null
                ? parseItemRequests(request.getItems())
                : parseLegacyItem(request.getProductId(), request.getQuantity());
        Map<Long, Product> products = loadProductsForUpdate(lineDrafts.keySet());
        List<ResolvedOrderLine> lines = toResolvedLines(lineDrafts, products);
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
        replaceOrderItems(order, lines, request.getOrderDiscountAmount());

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
            LinkedHashMap<Long, OrderLineDraft> newDrafts = request.getItems() != null
                    ? parseItemRequests(request.getItems())
                    : parseLegacyItem(order.getProduct().getId(), request.getQuantity());
            Set<Long> productIds = new TreeSet<>();
            productIds.addAll(oldQuantities.keySet());
            productIds.addAll(newDrafts.keySet());
            Map<Long, Product> products = loadProductsForUpdate(productIds);
            validateUpdateProductAvailability(oldQuantities, newDrafts, products);
            List<ResolvedOrderLine> lines = toResolvedLines(newDrafts, products);
            LinkedHashMap<Long, Integer> newQuantities = new LinkedHashMap<>();
            newDrafts.forEach((productId, draft) -> newQuantities.put(productId, draft.quantity()));
            stockChanges = adjustOccupiedStock(oldQuantities, newQuantities, products);
            BigDecimal orderDiscountAmount = request.getOrderDiscountAmount() != null
                    ? request.getOrderDiscountAmount()
                    : order.getOrderDiscountAmount();
            replaceOrderItems(order, lines, orderDiscountAmount);
        } else if (request.getOrderDiscountAmount() != null) {
            syncOrderSummary(order, request.getOrderDiscountAmount());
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
    public Result<?> approveOrder(Long id, OrderApprovalRequest request) {
        Order order = orderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(404, "订单不存在"));

        if (order.getStatus() != OrderStatusEnum.PENDING) {
            throw new BusinessException(409, "仅待处理订单可审批");
        }

        ApprovalStatusEnum approvalStatus = order.getApprovalStatus() != null
                ? order.getApprovalStatus()
                : ApprovalStatusEnum.NOT_REQUIRED;
        if (approvalStatus != ApprovalStatusEnum.PENDING) {
            throw new BusinessException(409, "当前订单不处于待审批状态");
        }

        String action = normalizeApprovalAction(request.getAction());
        ApprovalStatusEnum nextStatus;
        String message;
        if ("APPROVE".equals(action)) {
            nextStatus = ApprovalStatusEnum.APPROVED;
            message = "订单审批已通过";
        } else if ("REJECT".equals(action)) {
            nextStatus = ApprovalStatusEnum.REJECTED;
            message = "订单审批已拒绝";
        } else {
            throw new BusinessException(400, "审批动作仅支持 APPROVE 或 REJECT");
        }

        User operator = userRepository.findById(getCurrentUserId()).orElseThrow();
        order.setApprovalStatus(nextStatus);
        order.setApprovalOperatorUser(operator);
        order.setApprovalRemark(limit(trimToNull(request.getRemark()), 255));
        order.setApprovalTime(LocalDateTime.now());

        orderRepository.save(order);
        return Result.ok(message, null);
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
        if (financeService.hasFinanceRecords(id)) {
            throw new BusinessException(409, "订单已有收退款记录，不能删除");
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
            ensureOrderApprovalPassed(order);
            List<InventoryService.StockChange> stockChanges = outboundStock(quantities, products);
            recordOrderFlows(stockChanges, InventoryFlowTypeEnum.OUTBOUND, order, operator, "完成订单扣减实际库存并释放占用");
        }
        order.setStatus(newStatus);

        orderRepository.save(order);

        return Result.ok("订单状态已更新为" + newStatus.getText(), null);
    }
}
