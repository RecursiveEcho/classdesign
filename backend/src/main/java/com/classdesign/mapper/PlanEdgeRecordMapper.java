package com.classdesign.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.classdesign.dto.CompareResponse;
import com.classdesign.model.PlanEdgeRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/** 只管 plan_edge 表；方案本体由 PlanRecordMapper 负责 */
@Mapper
public interface PlanEdgeRecordMapper extends BaseMapper<PlanEdgeRecord> {

    /**
     * 某方案选中的管道明细，带两端居民区名称，按管道编号排序。
     * 列名靠下划线转驼峰映射到 SelectedEdgeResponse 的同名字段。
     */
    @Select("""
            SELECT pe.edge_id AS id, e.area_a_id, a.name AS area_a_name,
                   e.area_b_id, b.name AS area_b_name, pe.selected_cost
            FROM plan_edge pe
            JOIN pipeline_edge e ON e.id = pe.edge_id
            JOIN residential_area a ON a.id = e.area_a_id
            JOIN residential_area b ON b.id = e.area_b_id
            WHERE pe.plan_id = #{planId}
            ORDER BY pe.edge_id
            """)
    List<CompareResponse.SelectedEdgeResponse> selectDetailByPlanId(@Param("planId") Integer planId);
}
