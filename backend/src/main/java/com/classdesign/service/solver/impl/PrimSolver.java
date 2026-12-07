package com.classdesign.service.solver.impl;

import com.classdesign.graph.UndirectedGraph;
import com.classdesign.model.ConstructionPlan;
import com.classdesign.model.PipelineEdge;
import com.classdesign.service.solver.MstSolver;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Prim：像“从已接通的居民区往外长”，每次接代价最低、能接到新区的管道。
 */
@Component
public class PrimSolver implements MstSolver {
    @Override
    public String algorithmName() {
        return "Prim";
    }

    @Override
    public ConstructionPlan solve(UndirectedGraph graph) {
        Objects.requireNonNull(graph, "图不能为空");
        ConstructionPlan plan = new ConstructionPlan(algorithmName());

        int n = graph.vertexCount();
        if (n == 0) {
            return plan;
        }

        // 无顶点可任选起点；LinkedHashMap 保证顺序稳定，方便和 Kruskal 对照结果
        Integer startId = graph.getVertices().keySet().iterator().next();
        Set<Integer> inTree = new HashSet<>();
        inTree.add(startId);

        // 候选边按代价升序；代价相同再比 id，结果更确定
        PriorityQueue<PipelineEdge> candidates = new PriorityQueue<>(
                Comparator.comparing(PipelineEdge::getCost)
                        .thenComparing(PipelineEdge::getId, Comparator.nullsLast(Integer::compareTo))
        );
        candidates.addAll(graph.neighbors(startId));

        // 生成树需要 n-1 条边；候选空了却还没长满，说明图不连通
        while (inTree.size() < n && !candidates.isEmpty()) {
            PipelineEdge edge = candidates.poll();
            boolean aIn = inTree.contains(edge.getAreaAId());
            boolean bIn = inTree.contains(edge.getAreaBId());
            if (aIn == bIn) {
                // 两端都已在树里（或都在树外，不应出现）→ 跳过
                continue;
            }

            int newVertexId = aIn ? edge.getAreaBId() : edge.getAreaAId();
            plan.addEdge(edge);
            inTree.add(newVertexId);

            for (PipelineEdge next : graph.neighbors(newVertexId)) {
                if (!inTree.contains(next.otherEnd(newVertexId))) {
                    candidates.offer(next);
                }
            }
        }

        if (inTree.size() < n) {
            throw new IllegalArgumentException("图不连通，无法用 Prim 生成最小生成树");
        }
        return plan;
    }
}
