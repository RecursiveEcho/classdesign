package com.classdesign.controller;

import com.classdesign.graph.UndirectedGraph;
import com.classdesign.model.PipelineEdge;
import com.classdesign.model.ResidentialArea;
import com.classdesign.service.PipelineQueryService;
import com.classdesign.service.PlanService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CompareEndpointTest {
    @Autowired MockMvc mvc;
    @MockBean PipelineQueryService queryService;
    @MockBean PlanService planService;

    private ResidentialArea area(int id) {
        ResidentialArea area = new ResidentialArea();
        area.setId(id);
        area.setName("居民区" + id);
        return area;
    }

    private PipelineEdge edge(int id, int a, int b) {
        PipelineEdge edge = new PipelineEdge();
        edge.setId(id);
        edge.setAreaAId(a);
        edge.setAreaBId(b);
        edge.setCost(new BigDecimal("1.00"));
        return edge;
    }

    private void compare() throws Exception {
        when(planService.savePlans(any(), any())).thenReturn(new PlanService.PlanIds(1, 2));
        mvc.perform(post("/api/v1/mst/compare").contentType(MediaType.APPLICATION_JSON)
                .content("{\"firstAlgorithm\":\"Prim\",\"secondAlgorithm\":\"Kruskal\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.firstAlgorithm").value("Prim"))
            .andExpect(jsonPath("$.data.secondAlgorithm").value("Kruskal"))
            .andExpect(jsonPath("$.data.firstTotal").value(2.00))
            .andExpect(jsonPath("$.data.secondTotal").value(2.00))
            .andExpect(jsonPath("$.data.sameTotalCost").value(true))
            .andExpect(jsonPath("$.data.firstSelectedEdges.length()").value(2))
            .andExpect(jsonPath("$.data.secondSelectedEdges.length()").value(2))
            .andExpect(jsonPath("$.data.firstSelectedEdges[0].areaAName").value("居民区1"))
            .andExpect(jsonPath("$.data.firstSelectedEdges[0].selectedCost").value(1.00))
            .andExpect(jsonPath("$.data.firstSelectedEdges[1].id").value(2))
            .andExpect(jsonPath("$.data.secondSelectedEdges[0].id").value(3))
            .andExpect(jsonPath("$.data.firstPlanId").value(1))
            .andExpect(jsonPath("$.data.secondPlanId").value(2));
    }

    @Test void equalCostDifferentEdges() throws Exception {
        when(queryService.loadAndBuildGraph()).thenReturn(new UndirectedGraph(
                List.of(area(1), area(2), area(3)),
                List.of(edge(3, 1, 3), edge(1, 1, 2), edge(2, 2, 3))));
        compare();
    }

    @Test void disconnectedGraphReturnsError() throws Exception {
        when(queryService.loadAndBuildGraph()).thenReturn(new UndirectedGraph(
                List.of(area(1), area(2), area(3)), List.of(edge(1, 1, 2))));
        mvc.perform(post("/api/v1/mst/compare").contentType(MediaType.APPLICATION_JSON)
                .content("{\"firstAlgorithm\":\"Prim\",\"secondAlgorithm\":\"Kruskal\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
            .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test void invalidGraphDataReturns400AndSkipsSave() throws Exception {
        when(queryService.loadAndBuildGraph())
                .thenThrow(new IllegalArgumentException("存在重复管道: 1:2"));
        mvc.perform(post("/api/v1/mst/compare").contentType(MediaType.APPLICATION_JSON)
                .content("{\"firstAlgorithm\":\"Prim\",\"secondAlgorithm\":\"Kruskal\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
            .andExpect(jsonPath("$.message").value("存在重复管道: 1:2"))
            .andExpect(jsonPath("$.data").doesNotExist());
        verify(planService, never()).savePlans(any(), any());
    }

    @Test void invalidQueryParametersReturnClearErrors() throws Exception {
        mvc.perform(get("/api/v1/edges/by-cost").param("min", "1"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("缺少参数：max"));
        mvc.perform(get("/api/v1/edges/by-cost").param("min", "abc").param("max", "10"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("参数格式不正确：min"));
    }
}
