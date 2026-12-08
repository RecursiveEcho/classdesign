package com.classdesign.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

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
        @Schema(description = "第二种算法选中的管道") List<SelectedEdgeResponse> secondSelectedEdges,
        @Schema(description = "第一种算法方案的存档编号", example = "1") Integer firstPlanId,
        @Schema(description = "第二种算法方案的存档编号", example = "2") Integer secondPlanId
) {
    /**
     * 选中的一条管道及选中时的代价。
     * 普通类（不用 record）：MyBatis 需要无参构造和 setter 来装数据库查询结果。
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "方案中选中的一条管道")
    public static class SelectedEdgeResponse {
        @Schema(description = "管道编号", example = "1")
        private Integer id;

        @Schema(description = "端点居民区编号（较小的那个）", example = "1")
        private Integer areaAId;

        @Schema(description = "端点居民区名称", example = "居民区A")
        private String areaAName;

        @Schema(description = "端点居民区编号（较大的那个）", example = "2")
        private Integer areaBId;

        @Schema(description = "端点居民区名称", example = "居民区B")
        private String areaBName;

        @Schema(description = "选中时的敷设代价", example = "12.50")
        private BigDecimal selectedCost;
    }
}
