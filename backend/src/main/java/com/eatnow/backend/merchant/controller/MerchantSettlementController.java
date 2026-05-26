package com.eatnow.backend.merchant.controller;

import com.eatnow.backend.common.result.ApiResponse;
import com.eatnow.backend.merchant.service.MerchantSettlementService;
import com.eatnow.backend.merchant.vo.SettlementAccountVo;
import com.eatnow.backend.merchant.vo.SettlementLedgerVo;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/v1/merchant/settlement")
@RequiredArgsConstructor
public class MerchantSettlementController {

    private final MerchantSettlementService merchantSettlementService;

    @GetMapping("/account")
    public ApiResponse<SettlementAccountVo> getAccount() {
        return ApiResponse.success(merchantSettlementService.getAccount());
    }

    @GetMapping("/ledger")
    public ApiResponse<List<SettlementLedgerVo>> getLedger(
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size
    ) {
        return ApiResponse.success(merchantSettlementService.getLedger(page, size));
    }
}
