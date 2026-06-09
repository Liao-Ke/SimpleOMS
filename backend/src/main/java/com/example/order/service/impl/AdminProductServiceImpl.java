package com.example.order.service.impl;

import com.example.order.common.BusinessException;
import com.example.order.common.ProductStatusEnum;
import com.example.order.common.Result;
import com.example.order.dto.*;
import com.example.order.entity.Product;
import com.example.order.repository.OrderItemRepository;
import com.example.order.repository.OrderRepository;
import com.example.order.repository.ProductRepository;
import com.example.order.service.AdminProductService;
import com.example.order.service.InventoryService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.text.SimpleDateFormat;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminProductServiceImpl implements AdminProductService {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final InventoryService inventoryService;

    private ProductStatusEnum getStatus(Product product) {
        return product.getStatus() != null ? product.getStatus() : ProductStatusEnum.ON_SALE;
    }

    private ProductStatusEnum parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return ProductStatusEnum.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BusinessException(400, "无效的商品状态");
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String generateProductNo() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
        Random random = new Random();
        String productNo;
        do {
            productNo = "PRD" + sdf.format(new Date()) + String.format("%04d", random.nextInt(10000));
        } while (productRepository.existsByProductNo(productNo));
        return productNo;
    }

    private void ensureProductNoAvailable(String productNo, Long currentProductId) {
        if (productNo == null) {
            return;
        }
        productRepository.findByProductNo(productNo)
                .filter(product -> !product.getId().equals(currentProductId))
                .ifPresent(product -> {
                    throw new BusinessException(409, "商品编号已存在");
                });
    }

    private BigDecimal defaultDiscount(BigDecimal value) {
        return value != null ? value : BigDecimal.ONE;
    }

    private ProductVO toVO(Product product) {
        ProductVO vo = new ProductVO();
        vo.setId(product.getId());
        vo.setProductNo(product.getProductNo());
        vo.setName(product.getName());
        vo.setCategory(product.getCategory());
        vo.setSpec(product.getSpec());
        vo.setUnit(product.getUnit());
        vo.setPrice(product.getPrice());
        vo.setCostPrice(product.getCostPrice());
        vo.setDescription(product.getDescription());
        vo.setStock(product.getStock());
        vo.setWarningStock(product.getWarningStock());
        vo.setDiscountAllowed(product.getDiscountAllowed() != null ? product.getDiscountAllowed() : true);
        vo.setDefaultDiscount(defaultDiscount(product.getDefaultDiscount()));
        vo.setStatus(getStatus(product).name());
        vo.setStatusText(getStatus(product).getText());
        vo.setCreateTime(product.getCreateTime());
        vo.setUpdateTime(product.getUpdateTime());
        return vo;
    }

    @Override
    public Result<PageResult<ProductVO>> listProducts(int page, int size, String keyword, String status) {
        int safePage = page <= 0 ? 1 : page;
        int safeSize = size <= 0 ? 10 : size;
        ProductStatusEnum statusFilter = parseStatus(status);

        Specification<Product> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim() + "%";
                predicates.add(cb.or(
                        cb.like(root.get("productNo"), pattern),
                        cb.like(root.get("name"), pattern),
                        cb.like(root.get("category"), pattern),
                        cb.like(root.get("spec"), pattern),
                        cb.like(root.get("description"), pattern)
                ));
            }
            if (statusFilter != null) {
                if (statusFilter == ProductStatusEnum.ON_SALE) {
                    predicates.add(cb.or(
                            cb.isNull(root.get("status")),
                            cb.equal(root.get("status"), statusFilter)
                    ));
                } else {
                    predicates.add(cb.equal(root.get("status"), statusFilter));
                }
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        PageRequest pageable = PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Direction.DESC, "createTime"));
        Page<Product> result = productRepository.findAll(spec, pageable);
        List<ProductVO> voList = result.getContent().stream()
                .map(this::toVO)
                .collect(Collectors.toList());

        return Result.ok(PageResult.of(new PageImpl<>(voList, pageable, result.getTotalElements())));
    }

    @Override
    public Result<ProductVO> getProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "产品不存在"));
        return Result.ok(toVO(product));
    }

    @Override
    @Transactional
    public Result<ProductVO> createProduct(ProductCreateRequest dto) {
        String productNo = trimToNull(dto.getProductNo());
        if (productNo == null) {
            productNo = generateProductNo();
        } else if (productRepository.existsByProductNo(productNo)) {
            throw new BusinessException(409, "商品编号已存在");
        }

        Product product = new Product();
        product.setProductNo(productNo);
        product.setName(dto.getName().trim());
        product.setCategory(trimToNull(dto.getCategory()));
        product.setSpec(trimToNull(dto.getSpec()));
        product.setUnit(trimToNull(dto.getUnit()));
        product.setPrice(dto.getPrice());
        product.setCostPrice(dto.getCostPrice());
        product.setDescription(trimToNull(dto.getDescription()));
        product.setStock(dto.getStock());
        product.setWarningStock(dto.getWarningStock());
        product.setDiscountAllowed(dto.getDiscountAllowed() != null ? dto.getDiscountAllowed() : true);
        product.setDefaultDiscount(defaultDiscount(dto.getDefaultDiscount()));
        product.setStatus(dto.getStatus() != null ? dto.getStatus() : ProductStatusEnum.ON_SALE);

        productRepository.save(product);
        inventoryService.createInventoryForProduct(product);
        return Result.ok("产品创建成功", toVO(product));
    }

    @Override
    @Transactional
    public Result<ProductVO> updateProduct(Long id, ProductUpdateRequest dto) {
        Product product = productRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(404, "产品不存在"));

        if (dto.getName() != null) {
            String name = trimToNull(dto.getName());
            if (name == null) {
                throw new BusinessException(400, "产品名称不能为空");
            }
            product.setName(name);
        }
        if (dto.getProductNo() != null) {
            String productNo = trimToNull(dto.getProductNo());
            if (productNo == null) {
                throw new BusinessException(400, "商品编号不能为空");
            }
            ensureProductNoAvailable(productNo, id);
            product.setProductNo(productNo);
        }
        if (dto.getCategory() != null) {
            product.setCategory(trimToNull(dto.getCategory()));
        }
        if (dto.getSpec() != null) {
            product.setSpec(trimToNull(dto.getSpec()));
        }
        if (dto.getUnit() != null) {
            product.setUnit(trimToNull(dto.getUnit()));
        }
        if (dto.getPrice() != null) {
            product.setPrice(dto.getPrice());
        }
        if (dto.getCostPrice() != null) {
            product.setCostPrice(dto.getCostPrice());
        }
        if (dto.getDescription() != null) {
            product.setDescription(trimToNull(dto.getDescription()));
        }
        if (dto.getStock() != null) {
            inventoryService.syncProductAvailableStock(product, dto.getStock(), "管理员编辑商品可用库存");
        }
        if (dto.getWarningStock() != null) {
            product.setWarningStock(dto.getWarningStock());
        }
        if (dto.getDiscountAllowed() != null) {
            product.setDiscountAllowed(dto.getDiscountAllowed());
        }
        if (dto.getDefaultDiscount() != null) {
            product.setDefaultDiscount(defaultDiscount(dto.getDefaultDiscount()));
        }
        if (dto.getStatus() != null) {
            product.setStatus(dto.getStatus());
        }

        productRepository.save(product);
        return Result.ok("产品更新成功", toVO(product));
    }

    @Override
    @Transactional
    public Result<?> deleteProduct(Long id) {
        Product product = productRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(404, "产品不存在"));

        if (orderRepository.existsByProductId(id) || orderItemRepository.existsByProduct_Id(id)) {
            throw new BusinessException(409, "该产品已被订单引用，无法删除");
        }

        inventoryService.deleteInventoryForProduct(id);
        productRepository.delete(product);
        return Result.ok("产品删除成功", null);
    }

    @Override
    @Transactional
    public Result<ProductVO> updateStatus(Long id, ProductStatusRequest dto) {
        Product product = productRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(404, "产品不存在"));
        product.setStatus(dto.getStatus());
        productRepository.save(product);
        return Result.ok("商品状态已更新", toVO(product));
    }
}
