package com.classdesign.model;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("pipeline_edge")
@Schema(description = "候选管道边（两个居民区之间可敷设的一条管道）")
public class PipelineEdge {
    @Schema(description = "管道编号，主键", example = "1")
    private Integer id;

    @NotNull(message = "端点 A 不能为空")
    @Schema(description = "端点居民区编号（较小的那个）", example = "1")
    private Integer areaAId;

    @NotNull(message = "端点 B 不能为空")
    @Schema(description = "端点居民区编号（较大的那个）", example = "2")
    private Integer areaBId;

    @NotNull(message = "敷设代价不能为空")
    @DecimalMin(value = "0.00", message = "敷设代价不能为负")
    @Schema(description = "当前敷设代价，保留两位小数，允许为 0", example = "12.50")
    private BigDecimal cost;

    // MyBatis 用无参构造；校验逻辑在 Service 写入时做，不在 Model 里重复
    public PipelineEdge() {
    }

    public int otherEnd(int areaId) {
        if (areaAId == areaId) {
            return areaBId;
        }
        if (areaBId == areaId) {
            return areaAId;
        }
        throw new IllegalArgumentException("居民区不在此边上: " + areaId);
    }
}
