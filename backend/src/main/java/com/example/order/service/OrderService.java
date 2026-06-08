package com.example.order.service;

import com.example.order.common.Result;
import com.example.order.dto.*;

public interface OrderService {

    Result<PageResult<OrderVO>> listOrders(OrderQueryRequest query);

    Result<OrderVO> getOrder(Long id);

    Result<?> createOrder(OrderCreateRequest request);

    Result<?> updateOrder(Long id, OrderUpdateRequest request);

    Result<?> deleteOrder(Long id);

    Result<?> changeStatus(Long id, OrderStatusRequest request);

    Result<?> approveOrder(Long id, OrderApprovalRequest request);
}
