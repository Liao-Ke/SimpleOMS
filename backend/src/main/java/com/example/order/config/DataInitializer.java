package com.example.order.config;

import com.example.order.common.UserRoleEnum;
import com.example.order.entity.Product;
import com.example.order.entity.User;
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
            p1.setName("商品A - 无线鼠标");
            p1.setPrice(new BigDecimal("19.90"));
            p1.setDescription("静音无线办公鼠标");
            p1.setStock(100);
            p1.setCreateTime(LocalDateTime.now());

            Product p2 = new Product();
            p2.setName("商品B - 机械键盘");
            p2.setPrice(new BigDecimal("299.00"));
            p2.setDescription("青轴机械键盘 RGB背光");
            p2.setStock(50);
            p2.setCreateTime(LocalDateTime.now());

            Product p3 = new Product();
            p3.setName("商品C - 显示器支架");
            p3.setPrice(new BigDecimal("99.00"));
            p3.setDescription("桌面双屏支架");
            p3.setStock(20);
            p3.setCreateTime(LocalDateTime.now());

            productRepository.saveAll(List.of(p1, p2, p3));
        }
    }
}
