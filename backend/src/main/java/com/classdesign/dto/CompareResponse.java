package com.classdesign.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "两种最小生成树算法比较结果")
public record CompareResponse(
        @Schema(description = "第一种算法名称", example = "Prim") String firstAlgorithm,
        @Schema(description = "第一种算法算出的总代价", example = "128.50") BigDecimal firstTotal,
        @Schema(description = "第二种算法名称", example = "Kruskal") String secondAlgorithm,
        @Schema(description = "第二种算法算出的总代价", example = "128.50") BigDecimal secondTotal,
        @Schema(description = "两种算法总代价是否相同", example = "true") boolean sameTotalCost,
        @Schema(description = "第一种算法选中的管道") List<SelectedEdgeResponse> firstSelectedEdges,
        @Schema(description = "第二种算法选中的管道") List<SelectedEdgeResponse> secondSelectedEdges
) {
    public record SelectedEdgeResponse(
            Integer id, Integer areaAId, String areaAName,
            Integer areaBId, String areaBName, BigDecimal selectedCost
    ) {
    }
}
