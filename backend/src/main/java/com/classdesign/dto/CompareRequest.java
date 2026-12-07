package com.classdesign.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@Schema(description = "最小生成树算法比较请求")
public class CompareRequest {
    @NotBlank(message = "第一种算法不能为空")
    @Pattern(regexp = "Prim|Kruskal", message = "算法只能是 Prim 或 Kruskal")
    @Schema(description = "第一种算法", example = "Prim", allowableValues = {"Prim", "Kruskal"})
    private String firstAlgorithm;

    @NotBlank(message = "第二种算法不能为空")
    @Pattern(regexp = "Prim|Kruskal", message = "算法只能是 Prim 或 Kruskal")
    @Schema(description = "第二种算法", example = "Kruskal", allowableValues = {"Prim", "Kruskal"})
    private String secondAlgorithm;

    public String getFirstAlgorithm() {
        return firstAlgorithm;
    }

    public void setFirstAlgorithm(String firstAlgorithm) {
        this.firstAlgorithm = firstAlgorithm;
    }

    public String getSecondAlgorithm() {
        return secondAlgorithm;
    }

    public void setSecondAlgorithm(String secondAlgorithm) {
        this.secondAlgorithm = secondAlgorithm;
    }
}
