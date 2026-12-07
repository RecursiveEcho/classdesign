package com.classdesign.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Getter
@Schema(description = "施工方案：某次算法选出的边集合及总代价")
public class ConstructionPlan {
    @Schema(description = "求解算法名称", example = "Prim", allowableValues = {"Prim", "Kruskal"})
    private final String algorithm;

    @Schema(description = "本方案选中的管道列表")
    private final List<SelectedEdge> selectedEdges = new ArrayList<>();

    public ConstructionPlan(String algorithm) {
        this.algorithm = algorithm;
    }

    public void addEdge(PipelineEdge edge) {
        selectedEdges.add(new SelectedEdge(edge, edge.getCost().setScale(2, RoundingMode.HALF_UP)));
    }

    @Schema(description = "方案总代价（各选中边代价之和）")
    public BigDecimal totalCost() {
        return selectedEdges.stream()
                .map(SelectedEdge::selectedCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    @Schema(description = "方案中选中的一条边及其当时代价")
    public record SelectedEdge(
            @Schema(description = "选中的候选管道") PipelineEdge edge,
            @Schema(description = "选中当时的敷设代价", example = "12.50") BigDecimal selectedCost
    ) {
    }
}
