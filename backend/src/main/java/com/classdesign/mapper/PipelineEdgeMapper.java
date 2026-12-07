package com.classdesign.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.classdesign.model.PipelineEdge;
import org.apache.ibatis.annotations.Mapper;

/** 只管 pipeline_edge 表；居民区由 ResidentialAreaMapper 负责 */
@Mapper
public interface PipelineEdgeMapper extends BaseMapper<PipelineEdge> {
}
