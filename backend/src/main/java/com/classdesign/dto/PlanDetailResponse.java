package com.classdesign.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "方案详情：一次存档方案的选中管道明细与总代价")
public record PlanDetailResponse(
        @Schema(description = "求解算法名称", example = "Prim") String algorithm,
        @Schema(description = "方案生成时间", example = "2026-12-08T17:23:45") LocalDateTime createdAt,
        @Schema(description = "方案总代价（选中边 selected_cost 之和）", example = "128.50") BigDecimal totalCost,
        @Schema(description = "选中的管道明细") List<CompareResponse.SelectedEdgeResponse> edges
) {
}
