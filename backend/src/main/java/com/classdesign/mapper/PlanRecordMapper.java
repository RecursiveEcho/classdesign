package com.classdesign.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.classdesign.dto.PlanSummaryResponse;
import com.classdesign.model.PlanRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/** 只管 construction_plan 表；明细由 PlanEdgeRecordMapper 负责 */
@Mapper
public interface PlanRecordMapper extends BaseMapper<PlanRecord> {

    /**
     * 历史方案列表：每个方案的总价由明细 selected_cost 相加得到，
     * 按生成时间倒序（同一时刻再按编号倒序）。
     */
    @Select("""
            SELECT p.id, p.algorithm, p.created_at,
                   COALESCE(SUM(pe.selected_cost), 0) AS total_cost,
                   COUNT(pe.edge_id) AS edge_count
            FROM construction_plan p
            LEFT JOIN plan_edge pe ON pe.plan_id = p.id
            GROUP BY p.id, p.algorithm, p.created_at
            ORDER BY p.created_at DESC, p.id DESC
            """)
    List<PlanSummaryResponse> selectSummaries();
}
