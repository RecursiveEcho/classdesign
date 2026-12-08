package com.classdesign.graph;

import com.classdesign.model.PipelineEdge;
import com.classdesign.model.ResidentialArea;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 构图时的非法边校验：与 Kruskal/Prim 无关，任何入口构造图都会先经过这里。
 */
class UndirectedGraphTest {

    private final List<ResidentialArea> threeAreas = List.of(area(1), area(2), area(3));

    private ResidentialArea area(int id) {
        ResidentialArea area = new ResidentialArea();
        area.setId(id);
        area.setName("居民区" + id);
        return area;
    }

    private PipelineEdge edge(Integer id, Integer a, Integer b, String cost) {
        PipelineEdge edge = new PipelineEdge();
        edge.setId(id);
        edge.setAreaAId(a);
        edge.setAreaBId(b);
        edge.setCost(cost == null ? null : new BigDecimal(cost));
        return edge;
    }

    @Test void negativeCostRejected() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new UndirectedGraph(threeAreas, List.of(edge(1, 1, 2, "-1.00"))));
        assertEquals("管道端点或代价不合法", ex.getMessage());
    }

    @Test void nullCostRejectedWithoutNpe() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new UndirectedGraph(threeAreas, List.of(edge(1, 1, 2, null))));
        assertEquals("管道端点或代价不合法", ex.getMessage());
    }

    @Test void selfLoopRejected() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new UndirectedGraph(threeAreas, List.of(edge(1, 1, 1, "1.00"))));
        assertEquals("管道端点或代价不合法", ex.getMessage());
    }

    @Test void danglingEndpointRejected() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new UndirectedGraph(threeAreas, List.of(edge(1, 1, 4, "1.00"))));
        assertEquals("边端点不在居民区列表中", ex.getMessage());
    }

    @Test void nullEndpointRejected() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new UndirectedGraph(threeAreas, List.of(edge(1, null, 2, "1.00"))));
        assertEquals("边端点不在居民区列表中", ex.getMessage());
    }

    @Test void duplicatedEdgeRejected() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new UndirectedGraph(threeAreas,
                        List.of(edge(1, 1, 2, "1.00"), edge(2, 1, 2, "2.00"))));
        assertEquals("存在重复管道: 1:2", ex.getMessage());
    }

    @Test void reversedDuplicateRejected() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new UndirectedGraph(threeAreas,
                        List.of(edge(1, 1, 2, "1.00"), edge(2, 2, 1, "2.00"))));
        assertEquals("存在重复管道: 1:2", ex.getMessage());
    }

    @Test void zeroCostAccepted() {
        UndirectedGraph graph = new UndirectedGraph(threeAreas, List.of(edge(1, 1, 2, "0.00")));
        assertEquals(3, graph.vertexCount());
        assertEquals(1, graph.getEdges().size());
    }

    @Test void validGraphAccepted() {
        UndirectedGraph graph = new UndirectedGraph(threeAreas,
                List.of(edge(1, 1, 2, "1.00"), edge(2, 2, 3, "2.00"), edge(3, 1, 3, "3.00")));
        assertEquals(3, graph.vertexCount());
        assertEquals(3, graph.getEdges().size());
        assertEquals(2, graph.neighbors(1).size());
    }
}
