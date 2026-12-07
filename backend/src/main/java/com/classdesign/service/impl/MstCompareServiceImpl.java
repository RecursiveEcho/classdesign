package com.classdesign.service.impl;

import com.classdesign.graph.UndirectedGraph;
import com.classdesign.model.ConstructionPlan;
import com.classdesign.service.MstCompareService;
import com.classdesign.service.solver.MstSolver;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MstCompareServiceImpl implements MstCompareService {

    @Resource
    private List<MstSolver> solvers;

    private Map<String, MstSolver> solverMap;

    @PostConstruct
    public void init() {
        this.solverMap = solvers.stream()
                .collect(Collectors.toMap(s -> s.algorithmName().toLowerCase(), Function.identity()));
    }

    @Override
    public CompareResult compare(UndirectedGraph graph, String first, String second) {
        MstSolver firstSolver = solverMap.get(first.toLowerCase());
        MstSolver secondSolver = solverMap.get(second.toLowerCase());
        if (firstSolver == null || secondSolver == null) {
            throw new IllegalArgumentException("不支持的算法，仅支持 Prim / Kruskal");
        }
        ConstructionPlan firstPlan = firstSolver.solve(graph);
        ConstructionPlan secondPlan = secondSolver.solve(graph);
        return new CompareResult(firstPlan, secondPlan);
    }
}
