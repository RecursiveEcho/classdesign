package com.classdesign.service.solver.impl;

import com.classdesign.graph.UndirectedGraph;
import com.classdesign.model.ConstructionPlan;
import com.classdesign.service.solver.MstSolver;
import org.springframework.stereotype.Component;

@Component
public class KruskalSolver implements MstSolver {
    @Override
    public String algorithmName() {
        return "Kruskal";
    }

    @Override
    public ConstructionPlan solve(UndirectedGraph graph) {
        throw new UnsupportedOperationException("Kruskal 未实现：你只需要改这个类");
    }
}
