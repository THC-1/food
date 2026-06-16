package com.eatnow.backend.admin.controller;

import com.eatnow.backend.common.result.ApiResponse;
import com.eatnow.backend.vector.DishVectorSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/vector/dishes")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminVectorController {

    private final DishVectorSyncService syncService;

    @PostMapping("/rebuild")
    public ApiResponse<DishVectorSyncService.RebuildResult> rebuildDishVectors() {
        return ApiResponse.success(syncService.rebuildDishVectors());
    }

    @GetMapping("/rebuild-preview")
    public ApiResponse<DishVectorSyncService.RebuildPreview> previewDishVectorRebuild() {
        return ApiResponse.success(syncService.previewRebuildDishVectors());
    }

    @GetMapping("/status")
    public ApiResponse<DishVectorSyncService.VectorStatus> getDishVectorStatus() {
        return ApiResponse.success(syncService.getDishVectorStatus());
    }
}
