package com.example.order.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.example.order.common.BusinessException;
import com.example.order.common.InventoryFlowTypeEnum;
import com.example.order.common.ProductStatusEnum;
import com.example.order.common.Result;
import com.example.order.dto.InventoryAdjustmentRequest;
import com.example.order.dto.InventoryFlowVO;
import com.example.order.dto.InventoryInboundRequest;
import com.example.order.dto.InventoryVO;
import com.example.order.dto.PageResult;
import com.example.order.entity.Inventory;
import com.example.order.entity.InventoryFlow;
import com.example.order.entity.Order;
import com.example.order.entity.Product;
import com.example.order.entity.User;
import com.example.order.repository.InventoryFlowRepository;
import com.example.order.repository.InventoryRepository;
import com.example.order.repository.ProductRepository;
import com.example.order.repository.UserRepository;
import com.example.order.service.InventoryService;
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

import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

    private final InventoryRepository inventoryRepository;
    private final InventoryFlowRepository inventoryFlowRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    private ProductStatusEnum getProductStatus(Product product) {
        return product.getStatus() != null ? product.getStatus() : ProductStatusEnum.ON_SALE;
    }

    private int safeStock(Integer stock) {
        return stock == null ? 0 : stock;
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

    private String generateFlowNo() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
        Random random = new Random();
        String flowNo;
        do {
            flowNo = "INV" + sdf.format(new Date()) + String.format("%04d", random.nextInt(10000));
        } while (inventoryFlowRepository.existsByFlowNo(flowNo));
        return flowNo;
    }

    private InventoryFlowTypeEnum parseFlowType(String flowType) {
        if (flowType == null || flowType.isBlank()) {
            return null;
        }
        try {
            return InventoryFlowTypeEnum.valueOf(flowType.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BusinessException(400, "无效的库存流水类型");
        }
    }

    private User getCurrentOperator() {
        if (!StpUtil.isLogin()) {
            return null;
        }
        return userRepository.findById(StpUtil.getLoginIdAsLong()).orElse(null);
    }

    private Inventory createNewInventory(Product product) {
        Inventory inventory = new Inventory();
        inventory.setProduct(product);
        inventory.setActualStock(safeStock(product.getStock()));
        inventory.setOccupiedStock(0);
        inventory.setAvailableStock(safeStock(product.getStock()));
        return inventoryRepository.save(inventory);
    }

    private Inventory ensureInventoryForUpdate(Product product) {
        return inventoryRepository.findByProductIdForUpdate(product.getId())
                .orElseGet(() -> createNewInventory(product));
    }

    private StockChange applyChange(Product product, int actualDelta, int occupiedDelta, int availableDelta) {
        Inventory inventory = ensureInventoryForUpdate(product);
        int beforeActual = safeStock(inventory.getActualStock());
        int beforeOccupied = safeStock(inventory.getOccupiedStock());
        int beforeAvailable = safeStock(inventory.getAvailableStock());
        int afterActual = beforeActual + actualDelta;
        int afterOccupied = beforeOccupied + occupiedDelta;
        int afterAvailable = beforeAvailable + availableDelta;

        if (afterActual < 0) {
            throw new BusinessException(409, "实际库存不足");
        }
        if (afterOccupied < 0) {
            throw new BusinessException(409, "占用库存不足");
        }
        if (afterAvailable < 0) {
            throw new BusinessException(409, "产品库存不足");
        }
        if (afterActual < afterOccupied || afterAvailable != afterActual - afterOccupied) {
            throw new BusinessException(409, "库存口径不一致");
        }

        inventory.setActualStock(afterActual);
        inventory.setOccupiedStock(afterOccupied);
        inventory.setAvailableStock(afterAvailable);
        product.setStock(afterAvailable);

        return new StockChange(
                product.getId(),
                product.getProductNo(),
                product.getName(),
                beforeActual,
                actualDelta,
                afterActual,
                beforeOccupied,
                occupiedDelta,
                afterOccupied,
                beforeAvailable,
                availableDelta,
                afterAvailable
        );
    }

    private InventoryVO toVO(Inventory inventory) {
        Product product = inventory.getProduct();
        ProductStatusEnum status = getProductStatus(product);
        InventoryVO vo = new InventoryVO();
        vo.setId(inventory.getId());
        vo.setProductId(product.getId());
        vo.setProductNo(product.getProductNo());
        vo.setProductName(product.getName());
        vo.setCategory(product.getCategory());
        vo.setSpec(product.getSpec());
        vo.setUnit(product.getUnit());
        vo.setWarningStock(product.getWarningStock());
        vo.setProductStatus(status.name());
        vo.setProductStatusText(status.getText());
        vo.setActualStock(inventory.getActualStock());
        vo.setOccupiedStock(inventory.getOccupiedStock());
        vo.setAvailableStock(inventory.getAvailableStock());
        vo.setWarning(product.getWarningStock() != null && inventory.getAvailableStock() <= product.getWarningStock());
        vo.setCreateTime(inventory.getCreateTime());
        vo.setUpdateTime(inventory.getUpdateTime());
        return vo;
    }

    private InventoryFlowVO toFlowVO(InventoryFlow flow) {
        InventoryFlowVO vo = new InventoryFlowVO();
        vo.setId(flow.getId());
        vo.setFlowNo(flow.getFlowNo());
        vo.setFlowType(flow.getFlowType().name());
        vo.setFlowTypeText(flow.getFlowType().getText());
        vo.setProductId(flow.getProductId());
        vo.setProductNoSnapshot(flow.getProductNoSnapshot());
        vo.setProductNameSnapshot(flow.getProductNameSnapshot());
        vo.setOrderId(flow.getOrderId());
        vo.setOrderNoSnapshot(flow.getOrderNoSnapshot());
        vo.setCustomerId(flow.getCustomerId());
        vo.setCustomerNameSnapshot(flow.getCustomerNameSnapshot());
        vo.setOperatorUserId(flow.getOperatorUserId());
        vo.setOperatorUsernameSnapshot(flow.getOperatorUsernameSnapshot());
        vo.setBeforeActualStock(flow.getBeforeActualStock());
        vo.setChangeActualStock(flow.getChangeActualStock());
        vo.setAfterActualStock(flow.getAfterActualStock());
        vo.setBeforeOccupiedStock(flow.getBeforeOccupiedStock());
        vo.setChangeOccupiedStock(flow.getChangeOccupiedStock());
        vo.setAfterOccupiedStock(flow.getAfterOccupiedStock());
        vo.setBeforeAvailableStock(flow.getBeforeAvailableStock());
        vo.setChangeAvailableStock(flow.getChangeAvailableStock());
        vo.setAfterAvailableStock(flow.getAfterAvailableStock());
        vo.setRemark(flow.getRemark());
        vo.setCreateTime(flow.getCreateTime());
        return vo;
    }

    private void saveFlow(StockChange change, InventoryFlowTypeEnum flowType, Order order, User operator, String remark) {
        InventoryFlow flow = new InventoryFlow();
        flow.setFlowNo(generateFlowNo());
        flow.setFlowType(flowType);
        flow.setProductId(change.productId());
        flow.setProductNoSnapshot(limit(change.productNo(), 32));
        flow.setProductNameSnapshot(limit(change.productName(), 100));
        if (order != null) {
            flow.setOrderId(order.getId());
            flow.setOrderNoSnapshot(limit(order.getOrderNo(), 32));
            if (order.getCustomer() != null) {
                flow.setCustomerId(order.getCustomer().getId());
                flow.setCustomerNameSnapshot(limit(order.getCustomerNameSnapshot(), 100));
            }
        }
        if (operator != null) {
            flow.setOperatorUserId(operator.getId());
            flow.setOperatorUsernameSnapshot(limit(operator.getUsername(), 50));
        }
        flow.setBeforeActualStock(change.beforeActualStock());
        flow.setChangeActualStock(change.changeActualStock());
        flow.setAfterActualStock(change.afterActualStock());
        flow.setBeforeOccupiedStock(change.beforeOccupiedStock());
        flow.setChangeOccupiedStock(change.changeOccupiedStock());
        flow.setAfterOccupiedStock(change.afterOccupiedStock());
        flow.setBeforeAvailableStock(change.beforeAvailableStock());
        flow.setChangeAvailableStock(change.changeAvailableStock());
        flow.setAfterAvailableStock(change.afterAvailableStock());
        flow.setRemark(limit(trimToNull(remark), 500));
        inventoryFlowRepository.save(flow);
    }

    @Override
    @Transactional
    public Result<PageResult<InventoryVO>> listInventories(int page, int size, Long productId, String keyword, Boolean warningOnly) {
        ensureInventoriesForAllProducts();
        int safePage = page <= 0 ? 1 : page;
        int safeSize = size <= 0 ? 10 : size;

        Specification<Inventory> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            Join<Inventory, Product> product = root.join("product", JoinType.INNER);
            if (productId != null) {
                predicates.add(cb.equal(product.get("id"), productId));
            }
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim() + "%";
                predicates.add(cb.or(
                        cb.like(product.get("productNo"), pattern),
                        cb.like(product.get("name"), pattern),
                        cb.like(product.get("category"), pattern),
                        cb.like(product.get("spec"), pattern)
                ));
            }
            if (Boolean.TRUE.equals(warningOnly)) {
                predicates.add(cb.isNotNull(product.get("warningStock")));
                predicates.add(cb.lessThanOrEqualTo(root.get("availableStock"), product.get("warningStock")));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        PageRequest pageable = PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Direction.DESC, "updateTime"));
        Page<Inventory> result = inventoryRepository.findAll(spec, pageable);
        List<InventoryVO> records = result.getContent().stream()
                .map(this::toVO)
                .collect(Collectors.toList());
        return Result.ok(PageResult.of(new PageImpl<>(records, pageable, result.getTotalElements())));
    }

    @Override
    @Transactional
    public Result<InventoryVO> inbound(InventoryInboundRequest request) {
        Product product = productRepository.findByIdForUpdate(request.getProductId())
                .orElseThrow(() -> new BusinessException(404, "产品不存在"));
        StockChange change = applyChange(product, request.getQuantity(), 0, request.getQuantity());
        saveFlow(change, InventoryFlowTypeEnum.INBOUND, null, getCurrentOperator(), request.getRemark());
        Inventory inventory = inventoryRepository.findByProduct_Id(product.getId()).orElseThrow();
        return Result.ok("入库成功", toVO(inventory));
    }

    @Override
    @Transactional
    public Result<InventoryVO> adjust(InventoryAdjustmentRequest request) {
        Product product = productRepository.findByIdForUpdate(request.getProductId())
                .orElseThrow(() -> new BusinessException(404, "产品不存在"));
        Inventory inventory = ensureInventoryForUpdate(product);
        int beforeActual = safeStock(inventory.getActualStock());
        int beforeOccupied = safeStock(inventory.getOccupiedStock());
        int beforeAvailable = safeStock(inventory.getAvailableStock());
        int afterActual = request.getActualStock();
        if (afterActual < beforeOccupied) {
            throw new BusinessException(409, "实际库存不能小于占用库存");
        }
        int afterAvailable = afterActual - beforeOccupied;
        inventory.setActualStock(afterActual);
        inventory.setAvailableStock(afterAvailable);
        product.setStock(afterAvailable);

        StockChange change = new StockChange(
                product.getId(),
                product.getProductNo(),
                product.getName(),
                beforeActual,
                afterActual - beforeActual,
                afterActual,
                beforeOccupied,
                0,
                beforeOccupied,
                beforeAvailable,
                afterAvailable - beforeAvailable,
                afterAvailable
        );
        saveFlow(change, InventoryFlowTypeEnum.ADJUSTMENT, null, getCurrentOperator(), request.getRemark());
        return Result.ok("库存调整成功", toVO(inventory));
    }

    @Override
    @Transactional(readOnly = true)
    public Result<PageResult<InventoryFlowVO>> listFlows(int page, int size, Long productId, String flowType, String orderNo, String startTime, String endTime) {
        int safePage = page <= 0 ? 1 : page;
        int safeSize = size <= 0 ? 10 : size;
        InventoryFlowTypeEnum typeFilter = parseFlowType(flowType);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        Specification<InventoryFlow> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (productId != null) {
                predicates.add(cb.equal(root.get("productId"), productId));
            }
            if (typeFilter != null) {
                predicates.add(cb.equal(root.get("flowType"), typeFilter));
            }
            if (orderNo != null && !orderNo.isBlank()) {
                predicates.add(cb.like(root.get("orderNoSnapshot"), "%" + orderNo.trim() + "%"));
            }
            try {
                if (startTime != null && !startTime.isBlank()) {
                    LocalDateTime start = LocalDateTime.parse(startTime, formatter);
                    predicates.add(cb.greaterThanOrEqualTo(root.get("createTime"), start));
                }
                if (endTime != null && !endTime.isBlank()) {
                    LocalDateTime end = LocalDateTime.parse(endTime, formatter);
                    predicates.add(cb.lessThanOrEqualTo(root.get("createTime"), end));
                }
            } catch (Exception e) {
                throw new BusinessException(400, "时间格式错误");
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        PageRequest pageable = PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Direction.DESC, "createTime"));
        Page<InventoryFlow> result = inventoryFlowRepository.findAll(spec, pageable);
        List<InventoryFlowVO> records = result.getContent().stream()
                .map(this::toFlowVO)
                .collect(Collectors.toList());
        return Result.ok(PageResult.of(new PageImpl<>(records, pageable, result.getTotalElements())));
    }

    @Override
    @Transactional
    public void ensureInventoriesForAllProducts() {
        productRepository.findAll().forEach(this::createInventoryForProduct);
    }

    @Override
    @Transactional
    public void createInventoryForProduct(Product product) {
        if (product.getId() == null || inventoryRepository.existsByProduct_Id(product.getId())) {
            return;
        }
        createNewInventory(product);
    }

    @Override
    @Transactional
    public void deleteInventoryForProduct(Long productId) {
        inventoryRepository.deleteByProduct_Id(productId);
    }

    @Override
    @Transactional
    public void syncProductAvailableStock(Product product, int newAvailableStock, String remark) {
        Inventory inventory = ensureInventoryForUpdate(product);
        int beforeActual = safeStock(inventory.getActualStock());
        int beforeOccupied = safeStock(inventory.getOccupiedStock());
        int beforeAvailable = safeStock(inventory.getAvailableStock());
        int afterActual = beforeOccupied + newAvailableStock;
        inventory.setActualStock(afterActual);
        inventory.setAvailableStock(newAvailableStock);
        product.setStock(newAvailableStock);

        StockChange change = new StockChange(
                product.getId(),
                product.getProductNo(),
                product.getName(),
                beforeActual,
                afterActual - beforeActual,
                afterActual,
                beforeOccupied,
                0,
                beforeOccupied,
                beforeAvailable,
                newAvailableStock - beforeAvailable,
                newAvailableStock
        );
        saveFlow(change, InventoryFlowTypeEnum.ADJUSTMENT, null, getCurrentOperator(), remark);
    }

    @Override
    @Transactional
    public StockChange occupyStock(Product product, int quantity) {
        return applyChange(product, 0, quantity, -quantity);
    }

    @Override
    @Transactional
    public StockChange adjustOccupiedStock(Product product, int quantityDelta) {
        return applyChange(product, 0, quantityDelta, -quantityDelta);
    }

    @Override
    @Transactional
    public StockChange releaseStock(Product product, int quantity) {
        return applyChange(product, 0, -quantity, quantity);
    }

    @Override
    @Transactional
    public StockChange outboundStock(Product product, int quantity) {
        return applyChange(product, -quantity, -quantity, 0);
    }

    @Override
    @Transactional
    public void recordOrderFlow(StockChange change, InventoryFlowTypeEnum flowType, Order order, User operator, String remark) {
        saveFlow(change, flowType, order, operator, remark);
    }
}
