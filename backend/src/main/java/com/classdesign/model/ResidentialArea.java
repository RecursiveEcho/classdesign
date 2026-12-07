package com.classdesign.model;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@TableName("residential_area")
@Schema(description = "居民区（图中的一个顶点）")
public class ResidentialArea {
    @Schema(description = "居民区编号，主键", example = "1")
    private Integer id;

    @NotBlank(message = "居民区名称不能为空")
    @Size(max = 100, message = "居民区名称最长 100 字")
    @Schema(description = "居民区名称", example = "阳光小区", maxLength = 100)
    private String name;
}
