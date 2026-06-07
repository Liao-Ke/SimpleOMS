package com.example.order.service.impl;

import com.example.order.common.BusinessException;
import com.example.order.common.Result;
import com.example.order.dto.*;
import com.example.order.entity.Product;
import com.example.order.repository.OrderRepository;
import com.example.order.repository.ProductRepository;
import com.example.order.service.AdminProductService;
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
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminProductServiceImpl implements AdminProductService {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    private ProductVO toVO(Product product) {
        ProductVO vo = new ProductVO();
        vo.setId(product.getId());
        vo.setName(product.getName());
        vo.setPrice(product.getPrice());
        vo.setDescription(product.getDescription());
        vo.setStock(product.getStock());
        vo.setCreateTime(product.getCreateTime());
        vo.setUpdateTime(product.getUpdateTime());
        return vo;
    }

    @Override
    public Result<PageResult<ProductVO>> listProducts(int page, int size, String keyword) {
        int safePage = page <= 0 ? 1 : page;
        int safeSize = size <= 0 ? 10 : size;

        Specification<Product> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword + "%";
                predicates.add(cb.or(
                        cb.like(root.get("name"), pattern),
                        cb.like(root.get("description"), pattern)
                ));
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
        Product product = new Product();
        product.setName(dto.getName());
        product.setPrice(dto.getPrice());
        product.setDescription(dto.getDescription());
        product.setStock(dto.getStock());

        productRepository.save(product);
        return Result.ok("产品创建成功", toVO(product));
    }

    @Override
    @Transactional
    public Result<ProductVO> updateProduct(Long id, ProductUpdateRequest dto) {
        Product product = productRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(404, "产品不存在"));

        if (dto.getName() != null) {
            product.setName(dto.getName());
        }
        if (dto.getPrice() != null) {
            product.setPrice(dto.getPrice());
        }
        if (dto.getDescription() != null) {
            product.setDescription(dto.getDescription());
        }
        if (dto.getStock() != null) {
            product.setStock(dto.getStock());
        }

        productRepository.save(product);
        return Result.ok("产品更新成功", toVO(product));
    }

    @Override
    @Transactional
    public Result<?> deleteProduct(Long id) {
        Product product = productRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(404, "产品不存在"));

        if (orderRepository.existsByProductId(id)) {
            throw new BusinessException(409, "该产品已被订单引用，无法删除");
        }

        productRepository.delete(product);
        return Result.ok("产品删除成功", null);
    }
}
