package com.example.order.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.example.order.common.Result;
import com.example.order.dto.InventoryAdjustmentRequest;
import com.example.order.dto.InventoryFlowVO;
import com.example.order.dto.InventoryInboundRequest;
import com.example.order.dto.InventoryVO;
import com.example.order.dto.PageResult;
import com.example.order.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
@SaCheckRole("ADMIN")
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping
    public Result<PageResult<InventoryVO>> listInventories(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean warningOnly) {
        return inventoryService.listInventories(page, size, productId, keyword, warningOnly);
    }

    @PostMapping("/inbound")
    public Result<InventoryVO> inbound(@Valid @RequestBody InventoryInboundRequest request) {
        return inventoryService.inbound(request);
    }

    @PostMapping("/adjustments")
    public Result<InventoryVO> adjust(@Valid @RequestBody InventoryAdjustmentRequest request) {
        return inventoryService.adjust(request);
    }

    @GetMapping("/flows")
    public Result<PageResult<InventoryFlowVO>> listFlows(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String flowType,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        return inventoryService.listFlows(page, size, productId, flowType, orderNo, startTime, endTime);
    }
}
