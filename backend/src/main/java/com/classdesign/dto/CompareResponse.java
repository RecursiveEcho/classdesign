package com.classdesign.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "两种最小生成树算法比较结果")
public record CompareResponse(
        @Schema(description = "第一种算法名称", example = "Prim") String firstAlgorithm,
        @Schema(description = "第一种算法算出的总代价", example = "128.50") BigDecimal firstTotal,
        @Schema(description = "第二种算法名称", example = "Kruskal") String secondAlgorithm,
        @Schema(description = "第二种算法算出的总代价", example = "128.50") BigDecimal secondTotal,
        @Schema(description = "两种算法总代价是否相同", example = "true") boolean sameTotalCost
) {
}
