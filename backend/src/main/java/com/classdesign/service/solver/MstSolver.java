package com.classdesign.service.solver;

import com.classdesign.graph.UndirectedGraph;
import com.classdesign.model.ConstructionPlan;

public interface MstSolver {
    String algorithmName();

    ConstructionPlan solve(UndirectedGraph graph);
}
