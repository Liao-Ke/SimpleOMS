package com.example.order.config;

import com.example.order.common.ProductStatusEnum;
import com.example.order.common.UserRoleEnum;
import com.example.order.entity.Inventory;
import com.example.order.entity.Product;
import com.example.order.entity.User;
import com.example.order.repository.InventoryRepository;
import com.example.order.repository.ProductRepository;
import com.example.order.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;

    @Override
    @Transactional
    public void run(String... args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        if (userRepository.count() == 0) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword(encoder.encode("123456"));
            admin.setRole(UserRoleEnum.ADMIN);
            admin.setEnabled(true);
            admin.setCreateTime(LocalDateTime.now());

            User user1 = new User();
            user1.setUsername("user1");
            user1.setPassword(encoder.encode("123456"));
            user1.setRole(UserRoleEnum.USER);
            user1.setEnabled(true);
            user1.setCreateTime(LocalDateTime.now());

            userRepository.saveAll(List.of(admin, user1));
        }

        if (productRepository.count() == 0) {
            Product p1 = new Product();
            p1.setProductNo("PRD-0001");
            p1.setName("商品A - 无线鼠标");
            p1.setCategory("办公外设");
            p1.setSpec("静音 2.4G");
            p1.setUnit("个");
            p1.setPrice(new BigDecimal("19.90"));
            p1.setCostPrice(new BigDecimal("10.00"));
            p1.setDescription("静音无线办公鼠标");
            p1.setStock(100);
            p1.setWarningStock(10);
            p1.setDiscountAllowed(true);
            p1.setDefaultDiscount(BigDecimal.ONE);
            p1.setStatus(ProductStatusEnum.ON_SALE);
            p1.setCreateTime(LocalDateTime.now());

            Product p2 = new Product();
            p2.setProductNo("PRD-0002");
            p2.setName("商品B - 机械键盘");
            p2.setCategory("办公外设");
            p2.setSpec("青轴 RGB");
            p2.setUnit("把");
            p2.setPrice(new BigDecimal("299.00"));
            p2.setCostPrice(new BigDecimal("180.00"));
            p2.setDescription("青轴机械键盘 RGB背光");
            p2.setStock(50);
            p2.setWarningStock(8);
            p2.setDiscountAllowed(true);
            p2.setDefaultDiscount(BigDecimal.ONE);
            p2.setStatus(ProductStatusEnum.ON_SALE);
            p2.setCreateTime(LocalDateTime.now());

            Product p3 = new Product();
            p3.setProductNo("PRD-0003");
            p3.setName("商品C - 显示器支架");
            p3.setCategory("办公配件");
            p3.setSpec("双屏支架");
            p3.setUnit("套");
            p3.setPrice(new BigDecimal("99.00"));
            p3.setCostPrice(new BigDecimal("55.00"));
            p3.setDescription("桌面双屏支架");
            p3.setStock(20);
            p3.setWarningStock(5);
            p3.setDiscountAllowed(false);
            p3.setDefaultDiscount(BigDecimal.ONE);
            p3.setStatus(ProductStatusEnum.ON_SALE);
            p3.setCreateTime(LocalDateTime.now());

            productRepository.saveAll(List.of(p1, p2, p3));
        }

        productRepository.findAll().forEach(product -> {
            if (inventoryRepository.existsByProduct_Id(product.getId())) {
                return;
            }
            Inventory inventory = new Inventory();
            inventory.setProduct(product);
            inventory.setActualStock(product.getStock());
            inventory.setOccupiedStock(0);
            inventory.setAvailableStock(product.getStock());
            inventoryRepository.save(inventory);
        });
    }
}
