package com.classdesign.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.classdesign.graph.GraphBuilder;
import com.classdesign.graph.UndirectedGraph;
import com.classdesign.mapper.PipelineEdgeMapper;
import com.classdesign.mapper.ResidentialAreaMapper;
import com.classdesign.model.PipelineEdge;
import com.classdesign.model.ResidentialArea;
import com.classdesign.service.PipelineQueryService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class PipelineQueryServiceImpl implements PipelineQueryService {

    @Resource
    private ResidentialAreaMapper residentialAreaMapper;

    @Resource
    private PipelineEdgeMapper pipelineEdgeMapper;

    @Resource
    private GraphBuilder graphBuilder;

    @Override
    public List<ResidentialArea> findAllAreas() {
        return residentialAreaMapper.selectList(null);
    }

    @Override
    public List<PipelineEdge> findAllEdges() {
        return pipelineEdgeMapper.selectList(null);
    }

    @Override
    public List<PipelineEdge> findEdgesByCostRange(BigDecimal min, BigDecimal max) {
        if (min == null || max == null || min.compareTo(max) > 0) {
            throw new IllegalArgumentException("代价区间不合法");
        }
        return pipelineEdgeMapper.selectList(
                new QueryWrapper<PipelineEdge>().between("cost", min, max).orderByAsc("cost", "id"));
    }

    @Override
    public UndirectedGraph loadAndBuildGraph() {
        return graphBuilder.build(findAllAreas(), findAllEdges());
    }
}
