package com.classdesign.graph;

import com.classdesign.model.PipelineEdge;
import com.classdesign.model.ResidentialArea;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class UndirectedGraph {
    private final Map<Integer, ResidentialArea> vertices = new LinkedHashMap<>();
    private final Map<Integer, List<PipelineEdge>> adjacency = new LinkedHashMap<>();
    private final List<PipelineEdge> edges = new ArrayList<>();

    public UndirectedGraph(List<ResidentialArea> areas, List<PipelineEdge> pipelineEdges) {
        for (ResidentialArea area : areas) {
            vertices.put(area.getId(), area);
            adjacency.put(area.getId(), new ArrayList<>());
        }
        for (PipelineEdge edge : pipelineEdges) {
            if (!vertices.containsKey(edge.getAreaAId()) || !vertices.containsKey(edge.getAreaBId())) {
                throw new IllegalArgumentException("边端点不在居民区列表中");
            }
            edges.add(edge);
            adjacency.get(edge.getAreaAId()).add(edge);
            adjacency.get(edge.getAreaBId()).add(edge);
        }
    }

    public int vertexCount() {
        return vertices.size();
    }

    public Map<Integer, ResidentialArea> getVertices() {
        return Collections.unmodifiableMap(vertices);
    }

    public List<PipelineEdge> getEdges() {
        return Collections.unmodifiableList(edges);
    }

    public List<PipelineEdge> neighbors(int areaId) {
        return Collections.unmodifiableList(adjacency.get(areaId));
    }
}
