package com.classdesign.controller;

import com.classdesign.dto.ApiResult;
import com.classdesign.dto.CompareRequest;
import com.classdesign.dto.CompareResponse;
import com.classdesign.dto.GraphSummaryResponse;
import com.classdesign.dto.PlanDetailResponse;
import com.classdesign.dto.PlanSummaryResponse;
import com.classdesign.graph.UndirectedGraph;
import com.classdesign.model.ConstructionPlan;
import com.classdesign.model.PipelineEdge;
import com.classdesign.model.ResidentialArea;
import com.classdesign.service.MstCompareService;
import com.classdesign.service.PipelineQueryService;
import com.classdesign.service.PlanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 * 对外统一入口，所有功能通过 /api/v1/* 暴露。
 * 协作：搭档扩展功能 4-6 时在本类新增方法即可，不要另开 Controller。
 * 返回一律包在 ApiResult 里，方便前端只认一种 JSON 形状。
 */
@Tag(name = "管道敷设", description = "居民区、候选管道、构图与最小生成树比较")
@Validated
@RestController
@RequestMapping("/api/v1")
public class ApiController {

    private final PipelineQueryService pipelineQueryService;
    private final MstCompareService mstCompareService;
    private final PlanService planService;

    public ApiController(PipelineQueryService pipelineQueryService, MstCompareService mstCompareService,
                         PlanService planService) {
        this.pipelineQueryService = pipelineQueryService;
        this.mstCompareService = mstCompareService;
        this.planService = planService;
    }

    // ── 功能 1：从数据库读取敷设代价 ──────────────────────────────────────

    @Operation(summary = "查询全部居民区", description = "从数据库读取所有居民区（图中的顶点）")
    @GetMapping("/areas")
    public ApiResult<List<ResidentialArea>> areas() {
        return ApiResult.ok(pipelineQueryService.findAllAreas());
    }

    @Operation(summary = "查询全部候选管道", description = "从数据库读取所有可敷设管道及当前代价（图中的边）")
    @GetMapping("/edges")
    public ApiResult<List<PipelineEdge>> edges() {
        return ApiResult.ok(pipelineQueryService.findAllEdges());
    }

    @Operation(summary = "按代价范围查询管道", description = "查询代价在 [min, max] 闭区间内的候选管道")
    @GetMapping("/edges/by-cost")
    public ApiResult<List<PipelineEdge>> edgesByCost(
            @Parameter(description = "最小代价（含）", example = "1.00")
            @RequestParam @NotNull(message = "min 不能为空")
            @DecimalMin(value = "0.00", message = "min 不能为负") BigDecimal min,
            @Parameter(description = "最大代价（含）", example = "100.00")
            @RequestParam @NotNull(message = "max 不能为空")
            @DecimalMin(value = "0.00", message = "max 不能为负") BigDecimal max) {
        return ApiResult.ok(pipelineQueryService.findEdgesByCostRange(min, max));
    }

    // ── 功能 2：构造无向图 ────────────────────────────────────────────────

    @Operation(summary = "构图摘要", description = "读取库中数据构造无向图，并校验顶点数 N > 10，返回顶点与边数量")
    @GetMapping("/graph/summary")
    public ApiResult<GraphSummaryResponse> graphSummary() {
        UndirectedGraph graph = pipelineQueryService.loadAndBuildGraph();
        return ApiResult.ok(new GraphSummaryResponse(graph.vertexCount(), graph.getEdges().size()));
    }

    // ── 功能 3：Prim / Kruskal 比较 ───────────────────────────────────────

    @Operation(summary = "比较两种最小生成树算法", description = "对同一张图分别求解，返回各自选边、总代价及是否一致，并把两套方案存档")
    @PostMapping("/mst/compare")
    public ApiResult<CompareResponse> mstCompare(@Valid @RequestBody CompareRequest request) {
        UndirectedGraph graph = pipelineQueryService.loadAndBuildGraph();
        MstCompareService.CompareResult result = mstCompareService.compare(
                graph, request.getFirstAlgorithm(), request.getSecondAlgorithm());
        PlanService.PlanIds planIds = planService.savePlans(result.firstPlan(), result.secondPlan());
        return ApiResult.ok(new CompareResponse(
                result.firstPlan().getAlgorithm(), result.firstTotal(),
                result.secondPlan().getAlgorithm(), result.secondTotal(),
                result.sameTotalCost(),
                selectedEdges(result.firstPlan(), graph), selectedEdges(result.secondPlan(), graph),
                planIds.first(), planIds.second()));
    }

    private List<CompareResponse.SelectedEdgeResponse> selectedEdges(ConstructionPlan plan, UndirectedGraph graph) {
        return plan.getSelectedEdges().stream().map(selected -> {
            PipelineEdge edge = selected.edge();
            return new CompareResponse.SelectedEdgeResponse(
                    edge.getId(), edge.getAreaAId(), graph.getVertices().get(edge.getAreaAId()).getName(),
                    edge.getAreaBId(), graph.getVertices().get(edge.getAreaBId()).getName(),
                    selected.selectedCost());
        }).toList();
    }

    // ── 方案存档与历史查询 ──────────────────────────────────────────────

    @Operation(summary = "历史方案列表", description = "按生成时间倒序返回存档方案，含总价与选中边数")
    @GetMapping("/plans")
    public ApiResult<List<PlanSummaryResponse>> plans() {
        return ApiResult.ok(planService.listPlans());
    }

    @Operation(summary = "历史方案详情", description = "返回某方案选中管道明细与总代价")
    @GetMapping("/plans/{id}")
    public ApiResult<PlanDetailResponse> planDetail(
            @Parameter(description = "方案编号", example = "1") @PathVariable Integer id) {
        return ApiResult.ok(planService.getPlanDetail(id));
    }
}
