package com.classdesign.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 历史方案列表里的一条：方案摘要。
 * 普通类（不用 record）：MyBatis 需要无参构造和 setter 来装查询结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "历史方案摘要：一条存档方案的算法、时间、总价与边数")
public class PlanSummaryResponse {
    @Schema(description = "方案编号", example = "1")
    private Integer id;

    @Schema(description = "求解算法名称", example = "Prim")
    private String algorithm;

    @Schema(description = "方案生成时间", example = "2026-12-08T17:23:45")
    private LocalDateTime createdAt;

    @Schema(description = "方案总代价（选中边 selected_cost 之和）", example = "128.50")
    private BigDecimal totalCost;

    @Schema(description = "选中的管道条数", example = "10")
    private Long edgeCount;
}
