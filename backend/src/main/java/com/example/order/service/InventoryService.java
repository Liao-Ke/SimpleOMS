package com.example.order.service;

import com.example.order.common.InventoryFlowTypeEnum;
import com.example.order.common.Result;
import com.example.order.dto.InventoryAdjustmentRequest;
import com.example.order.dto.InventoryFlowVO;
import com.example.order.dto.InventoryInboundRequest;
import com.example.order.dto.InventoryVO;
import com.example.order.dto.PageResult;
import com.example.order.entity.Order;
import com.example.order.entity.Product;
import com.example.order.entity.User;

public interface InventoryService {

    record StockChange(
            Long productId,
            String productNo,
            String productName,
            int beforeActualStock,
            int changeActualStock,
            int afterActualStock,
            int beforeOccupiedStock,
            int changeOccupiedStock,
            int afterOccupiedStock,
            int beforeAvailableStock,
            int changeAvailableStock,
            int afterAvailableStock
    ) {
    }

    Result<PageResult<InventoryVO>> listInventories(int page, int size, Long productId, String keyword, Boolean warningOnly);

    Result<InventoryVO> inbound(InventoryInboundRequest request);

    Result<InventoryVO> adjust(InventoryAdjustmentRequest request);

    Result<PageResult<InventoryFlowVO>> listFlows(int page, int size, Long productId, String flowType, String orderNo, String startTime, String endTime);

    void ensureInventoriesForAllProducts();

    void createInventoryForProduct(Product product);

    void deleteInventoryForProduct(Long productId);

    void syncProductAvailableStock(Product product, int newAvailableStock, String remark);

    StockChange occupyStock(Product product, int quantity);

    StockChange adjustOccupiedStock(Product product, int quantityDelta);

    StockChange releaseStock(Product product, int quantity);

    StockChange outboundStock(Product product, int quantity);

    void recordOrderFlow(StockChange change, InventoryFlowTypeEnum flowType, Order order, User operator, String remark);
}
