package com.classdesign.graph;

import com.classdesign.model.PipelineEdge;
import com.classdesign.model.ResidentialArea;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class GraphBuilder {

    private final int minVertexExclusive;

    public GraphBuilder(@Value("${app.graph.min-vertex-exclusive:10}") int minVertexExclusive) {
        this.minVertexExclusive = minVertexExclusive;
    }

    public UndirectedGraph build(List<ResidentialArea> areas, List<PipelineEdge> edges) {
        if (areas == null || areas.size() <= minVertexExclusive) {
            throw new IllegalArgumentException("居民区数量须满足 N > " + minVertexExclusive);
        }
        Set<Integer> ids = new HashSet<>();
        for (ResidentialArea area : areas) {
            if (!ids.add(area.getId())) {
                throw new IllegalArgumentException("居民区编号重复: " + area.getId());
            }
        }
        return new UndirectedGraph(areas, edges);
    }
}
