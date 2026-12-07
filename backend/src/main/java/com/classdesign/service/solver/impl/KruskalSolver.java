package com.classdesign.service.solver.impl;

import com.classdesign.graph.UndirectedGraph;
import com.classdesign.model.ConstructionPlan;
import com.classdesign.model.PipelineEdge;
import com.classdesign.service.solver.MstSolver;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class KruskalSolver implements MstSolver {
    @Override
    public String algorithmName() {
        return "Kruskal";
    }

    @Override
    public ConstructionPlan solve(UndirectedGraph graph) {
        Map<Integer, Integer> indexById = new HashMap<>();
        for (Integer id : graph.getVertices().keySet()) {
            indexById.put(id, indexById.size());
        }

        // 先检查全部边，再开始选边，避免提前结束时漏掉非法数据。
        Set<String> pairs = new HashSet<>();
        List<PipelineEdge> edges = new ArrayList<>(graph.getEdges());
        for (PipelineEdge edge : edges) {
            Integer a = edge.getAreaAId();
            Integer b = edge.getAreaBId();
            if (a == null || b == null || !indexById.containsKey(a) || !indexById.containsKey(b)
                    || a.equals(b) || edge.getCost() == null || edge.getCost().compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("管道端点或代价不合法");
            }
            String pair = Math.min(a, b) + ":" + Math.max(a, b);
            if (!pairs.add(pair)) {
                throw new IllegalArgumentException("存在重复管道: " + pair);
            }
        }
        edges.sort(Comparator.comparing(PipelineEdge::getCost));

        int[] parent = new int[indexById.size()];
        for (int i = 0; i < parent.length; i++) {
            parent[i] = i;
        }
        ConstructionPlan plan = new ConstructionPlan(algorithmName());
        for (PipelineEdge edge : edges) {
            int rootA = find(parent, indexById.get(edge.getAreaAId()));
            int rootB = find(parent, indexById.get(edge.getAreaBId()));
            if (rootA != rootB) {
                // 连接两个不同的连通区域，不会形成环。
                parent[rootA] = rootB;
                plan.addEdge(edge);
                if (plan.getSelectedEdges().size() == graph.vertexCount() - 1) {
                    break;
                }
            }
        }
        if (plan.getSelectedEdges().size() != graph.vertexCount() - 1) {
            throw new IllegalArgumentException("图不连通，无法生成完整方案");
        }
        return plan;
    }

    // 寻找所在连通区域的代表，并缩短之后的查找路径。
    private int find(int[] parent, int vertex) {
        while (parent[vertex] != vertex) {
            parent[vertex] = parent[parent[vertex]];
            vertex = parent[vertex];
        }
        return vertex;
    }
}
