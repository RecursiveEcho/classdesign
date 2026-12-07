package com.classdesign.service;

import com.classdesign.graph.UndirectedGraph;
import com.classdesign.model.ConstructionPlan;

import java.math.BigDecimal;

public interface MstCompareService {

    CompareResult compare(UndirectedGraph graph, String first, String second);

    record CompareResult(ConstructionPlan firstPlan, ConstructionPlan secondPlan) {
        public BigDecimal firstTotal() {
            return firstPlan.totalCost();
        }

        public BigDecimal secondTotal() {
            return secondPlan.totalCost();
        }

        public boolean sameTotalCost() {
            return firstTotal().compareTo(secondTotal()) == 0;
        }
    }
}
