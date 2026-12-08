package com.classdesign.service.impl;

import com.classdesign.dto.CompareResponse;
import com.classdesign.dto.PlanDetailResponse;
import com.classdesign.dto.PlanSummaryResponse;
import com.classdesign.exception.NotFoundException;
import com.classdesign.mapper.PlanEdgeRecordMapper;
import com.classdesign.mapper.PlanRecordMapper;
import com.classdesign.model.ConstructionPlan;
import com.classdesign.model.PlanEdgeRecord;
import com.classdesign.model.PlanRecord;
import com.classdesign.service.PlanService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class PlanServiceImpl implements PlanService {

    @Resource
    private PlanRecordMapper planRecordMapper;

    @Resource
    private PlanEdgeRecordMapper planEdgeRecordMapper;

    @Override
    @Transactional
    public PlanIds savePlans(ConstructionPlan first, ConstructionPlan second) {
        return new PlanIds(savePlan(first), savePlan(second));
    }

    private Integer savePlan(ConstructionPlan plan) {
        PlanRecord record = new PlanRecord();
        record.setAlgorithm(plan.getAlgorithm());
        planRecordMapper.insert(record);

        for (ConstructionPlan.SelectedEdge selected : plan.getSelectedEdges()) {
            PlanEdgeRecord edge = new PlanEdgeRecord();
            edge.setPlanId(record.getId());
            edge.setEdgeId(selected.edge().getId());
            edge.setSelectedCost(selected.selectedCost());
            planEdgeRecordMapper.insert(edge);
        }
        return record.getId();
    }

    @Override
    public List<PlanSummaryResponse> listPlans() {
        return planRecordMapper.selectSummaries();
    }

    @Override
    public PlanDetailResponse getPlanDetail(Integer planId) {
        PlanRecord record = planRecordMapper.selectById(planId);
        if (record == null) {
            throw new NotFoundException("方案不存在：" + planId);
        }
        List<CompareResponse.SelectedEdgeResponse> edges = planEdgeRecordMapper.selectDetailByPlanId(planId);
        BigDecimal total = edges.stream()
                .map(CompareResponse.SelectedEdgeResponse::getSelectedCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new PlanDetailResponse(record.getAlgorithm(), record.getCreatedAt(), total, edges);
    }
}
