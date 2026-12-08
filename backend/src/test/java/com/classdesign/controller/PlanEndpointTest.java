package com.classdesign.controller;

import com.classdesign.dto.CompareResponse;
import com.classdesign.dto.PlanDetailResponse;
import com.classdesign.dto.PlanSummaryResponse;
import com.classdesign.exception.NotFoundException;
import com.classdesign.service.PlanService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PlanEndpointTest {
    @Autowired MockMvc mvc;
    @MockBean PlanService planService;

    @Test void listPlansReturnsSummaries() throws Exception {
        when(planService.listPlans()).thenReturn(List.of(
                new PlanSummaryResponse(2, "Kruskal", LocalDateTime.of(2026, 12, 8, 17, 30),
                        new BigDecimal("128.50"), 10L),
                new PlanSummaryResponse(1, "Prim", LocalDateTime.of(2026, 12, 8, 17, 29),
                        new BigDecimal("128.50"), 10L)));
        mvc.perform(get("/api/v1/plans"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value("OK"))
            .andExpect(jsonPath("$.data.length()").value(2))
            .andExpect(jsonPath("$.data[0].id").value(2))
            .andExpect(jsonPath("$.data[0].algorithm").value("Kruskal"))
            .andExpect(jsonPath("$.data[0].totalCost").value(128.50))
            .andExpect(jsonPath("$.data[0].edgeCount").value(10));
    }

    @Test void planDetailReturnsEdgesAndTotal() throws Exception {
        when(planService.getPlanDetail(1)).thenReturn(new PlanDetailResponse(
                "Prim", LocalDateTime.of(2026, 12, 8, 17, 29), new BigDecimal("2.00"),
                List.of(
                        new CompareResponse.SelectedEdgeResponse(1, 1, "居民区1", 2, "居民区2", new BigDecimal("1.00")),
                        new CompareResponse.SelectedEdgeResponse(2, 2, "居民区2", 3, "居民区3", new BigDecimal("1.00")))));
        mvc.perform(get("/api/v1/plans/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value("OK"))
            .andExpect(jsonPath("$.data.algorithm").value("Prim"))
            .andExpect(jsonPath("$.data.totalCost").value(2.00))
            .andExpect(jsonPath("$.data.edges.length()").value(2))
            .andExpect(jsonPath("$.data.edges[0].areaAName").value("居民区1"))
            .andExpect(jsonPath("$.data.edges[0].selectedCost").value(1.00));
    }

    @Test void missingPlanReturns404() throws Exception {
        when(planService.getPlanDetail(999999)).thenThrow(new NotFoundException("方案不存在：999999"));
        mvc.perform(get("/api/v1/plans/999999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("NOT_FOUND"))
            .andExpect(jsonPath("$.data").doesNotExist());
    }
}
