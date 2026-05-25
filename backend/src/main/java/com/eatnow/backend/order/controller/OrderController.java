package com.eatnow.backend.order.controller;

import com.eatnow.backend.common.result.ApiResponse;
import com.eatnow.backend.common.result.PageResult;
import com.eatnow.backend.order.dto.OrderCreateRequest;
import com.eatnow.backend.order.dto.OrderPreviewRequest;
import com.eatnow.backend.order.service.OrderService;
import com.eatnow.backend.order.vo.OrderPricePreviewVo;
import com.eatnow.backend.order.vo.OrderVo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping("/preview")
    public ApiResponse<OrderPricePreviewVo> preview(@Valid @RequestBody OrderPreviewRequest request) {
        return ApiResponse.success(orderService.preview(request));
    }

    @PostMapping
    public ApiResponse<OrderVo> create(@Valid @RequestBody OrderCreateRequest request) {
        return ApiResponse.success(orderService.create(request));
    }

    @PostMapping("/{id}/mock-pay")
    public ApiResponse<OrderVo> mockPay(@PathVariable Long id) {
        return ApiResponse.success(orderService.mockPay(id));
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<OrderVo> cancel(@PathVariable Long id) {
        return ApiResponse.success(orderService.cancel(id));
    }

    @PostMapping("/{id}/complete")
    public ApiResponse<OrderVo> complete(@PathVariable Long id) {
        return ApiResponse.success(orderService.complete(id));
    }

    @GetMapping
    public ApiResponse<PageResult<OrderVo>> listMine(
            @RequestParam(required = false) @Min(1) Integer page,
            @RequestParam(required = false) @Min(1) @Max(50) Integer size
    ) {
        return ApiResponse.success(orderService.listMine(page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<OrderVo> detail(@PathVariable Long id) {
        return ApiResponse.success(orderService.detail(id));
    }
}
