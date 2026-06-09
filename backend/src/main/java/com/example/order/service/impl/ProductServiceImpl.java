package com.example.order.service.impl;

import com.example.order.common.ProductStatusEnum;
import com.example.order.common.Result;
import com.example.order.dto.ProductVO;
import com.example.order.entity.Product;
import com.example.order.repository.ProductRepository;
import com.example.order.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.math.BigDecimal;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;

    private ProductVO toPublicVO(Product product) {
        ProductStatusEnum status = product.getStatus() != null ? product.getStatus() : ProductStatusEnum.ON_SALE;
        ProductVO vo = new ProductVO();
        vo.setId(product.getId());
        vo.setProductNo(product.getProductNo());
        vo.setName(product.getName());
        vo.setCategory(product.getCategory());
        vo.setSpec(product.getSpec());
        vo.setUnit(product.getUnit());
        vo.setPrice(product.getPrice());
        vo.setDescription(product.getDescription());
        vo.setStock(product.getStock());
        vo.setWarningStock(product.getWarningStock());
        vo.setDiscountAllowed(product.getDiscountAllowed() != null ? product.getDiscountAllowed() : true);
        vo.setDefaultDiscount(product.getDefaultDiscount() != null ? product.getDefaultDiscount() : BigDecimal.ONE);
        vo.setStatus(status.name());
        vo.setStatusText(status.getText());
        vo.setCreateTime(product.getCreateTime());
        vo.setUpdateTime(product.getUpdateTime());
        return vo;
    }

    @Override
    public Result<List<ProductVO>> listProducts() {
        List<ProductVO> products = productRepository.findAvailableProducts(ProductStatusEnum.ON_SALE).stream()
                .map(this::toPublicVO)
                .collect(Collectors.toList());
        return Result.ok(products);
    }
}
