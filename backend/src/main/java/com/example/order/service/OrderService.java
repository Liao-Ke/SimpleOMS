package com.example.order.service;

import com.example.order.common.Result;
import com.example.order.dto.*;
import org.springframework.data.domain.Page;

public interface OrderService {

    Result<Page<OrderVO>> listOrders(OrderQueryRequest query);

    Result<OrderVO> getOrder(Long id);

    Result<?> createOrder(OrderCreateRequest request);

    Result<?> updateOrder(Long id, OrderUpdateRequest request);

    Result<?> deleteOrder(Long id);

    Result<?> changeStatus(Long id, OrderStatusRequest request);
}
