package com.classdesign.model;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 方案管道明细表记录：「某个方案选中了某条管道」。
 * selected_cost 记下选中当时的代价，以后边表调价也能还原历史总代价。
 */
@Data
@TableName("plan_edge")
@Schema(description = "方案管道明细：某个方案选中的一条管道及选中时的代价")
public class PlanEdgeRecord {
    @Schema(description = "所属方案编号，对应 construction_plan.id", example = "1")
    private Integer planId;

    @Schema(description = "选中的管道编号，对应 pipeline_edge.id", example = "3")
    private Integer edgeId;

    @Schema(description = "选中当时的敷设代价", example = "12.50")
    private BigDecimal selectedCost;
}
