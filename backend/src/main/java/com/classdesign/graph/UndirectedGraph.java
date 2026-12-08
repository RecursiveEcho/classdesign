package com.classdesign.graph;

import com.classdesign.model.PipelineEdge;
import com.classdesign.model.ResidentialArea;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 无向图：顶点是居民区，边是候选管道。
 * 构造时统一校验边的合法性（端点、自环、代价、重复边）；
 * 项目约定构图后不再修改边对象，校验只在构造当时执行一次。
 */
public class UndirectedGraph {
    private final Map<Integer, ResidentialArea> vertices = new LinkedHashMap<>();
    private final Map<Integer, List<PipelineEdge>> adjacency = new LinkedHashMap<>();
    private final List<PipelineEdge> edges = new ArrayList<>();

    public UndirectedGraph(List<ResidentialArea> areas, List<PipelineEdge> pipelineEdges) {
        for (ResidentialArea area : areas) {
            vertices.put(area.getId(), area);
            adjacency.put(area.getId(), new ArrayList<>());
        }
        Set<String> pairs = new HashSet<>();
        for (PipelineEdge edge : pipelineEdges) {
            Integer a = edge.getAreaAId();
            Integer b = edge.getAreaBId();
            // 先显式判 null 再查顶点集：顶点列表若含 null 编号，containsKey(null) 会误判通过
            if (a == null || b == null || !vertices.containsKey(a) || !vertices.containsKey(b)) {
                throw new IllegalArgumentException("边端点不在居民区列表中");
            }
            if (a.equals(b)) {
                throw new IllegalArgumentException("管道端点或代价不合法");
            }
            if (edge.getCost() == null || edge.getCost().compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("管道端点或代价不合法");
            }
            // 无向边按小端在前的写法去重：1-2 与 2-1 是同一条管道
            String pair = Math.min(a, b) + ":" + Math.max(a, b);
            if (!pairs.add(pair)) {
                throw new IllegalArgumentException("存在重复管道: " + pair);
            }
            edges.add(edge);
            adjacency.get(a).add(edge);
            adjacency.get(b).add(edge);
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
