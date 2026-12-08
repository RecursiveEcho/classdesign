package com.classdesign.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 施工方案表记录：一次算法求解的结果摘要（历史记录的"封面"）。
 * 总代价不单独存，由 plan_edge.selected_cost 相加得到。
 */
@Data
@TableName("construction_plan")
@Schema(description = "施工方案表记录：一次算法求解的结果摘要")
public class PlanRecord {
    @TableId(type = IdType.AUTO)
    @Schema(description = "方案编号，主键，插入时自动递增", example = "1")
    private Integer id;

    @Schema(description = "求解算法名称", example = "Prim", allowableValues = {"Prim", "Kruskal"})
    private String algorithm;

    @Schema(description = "方案生成时间，默认当前时刻", example = "2026-12-08T17:23:45")
    private LocalDateTime createdAt;
}
