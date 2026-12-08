package com.classdesign.service;

import com.classdesign.dto.PlanDetailResponse;
import com.classdesign.dto.PlanSummaryResponse;
import com.classdesign.model.ConstructionPlan;

import java.util.List;

/** 方案存档：把算好的方案写入数据库，并提供历史查询。 */
public interface PlanService {

    /** 两个方案及各自的明细一起保存；任一失败时全部撤销。 */
    PlanIds savePlans(ConstructionPlan first, ConstructionPlan second);

    record PlanIds(Integer first, Integer second) {}

    /** 历史方案列表，按生成时间倒序。 */
    List<PlanSummaryResponse> listPlans();

    /** 单个方案详情：算法、时间、选中管道明细与总价。 */
    PlanDetailResponse getPlanDetail(Integer planId);
}
