package com.classdesign.service;

import com.classdesign.graph.UndirectedGraph;
import com.classdesign.model.PipelineEdge;
import com.classdesign.model.ResidentialArea;

import java.math.BigDecimal;
import java.util.List;

public interface PipelineQueryService {

    List<ResidentialArea> findAllAreas();

    List<PipelineEdge> findAllEdges();

    List<PipelineEdge> findEdgesByCostRange(BigDecimal min, BigDecimal max);

    UndirectedGraph loadAndBuildGraph();
}
