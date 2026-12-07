package com.classdesign.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 统一 REST 返回外壳：成功失败都长一样，业务数据放在 data 里。
 * 例：查构图摘要 → { "code":"OK", "message":"success", "data":{ "vertexCount":12, "edgeCount":20 } }
 */
@Schema(description = "统一 REST 返回")
public record ApiResult<T>(
        @Schema(description = "业务码，成功为 OK", example = "OK") String code,
        @Schema(description = "说明文字", example = "success") String message,
        @Schema(description = "业务数据；失败时一般为 null") T data
) {
    public static <T> ApiResult<T> ok(T data) {
        return new ApiResult<>("OK", "success", data);
    }

    public static <T> ApiResult<T> fail(String code, String message) {
        return new ApiResult<>(code, message, null);
    }
}
