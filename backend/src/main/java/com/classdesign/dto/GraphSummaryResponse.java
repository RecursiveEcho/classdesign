package com.classdesign.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "无向图构图摘要")
public record GraphSummaryResponse(
        @Schema(description = "顶点数量（居民区数，须大于 10）", example = "12") int vertexCount,
        @Schema(description = "边数量（候选管道数）", example = "20") int edgeCount
) {
}
