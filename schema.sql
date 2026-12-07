CREATE TABLE IF NOT EXISTS residential_area (
    id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '居民区编号',
    name VARCHAR(100) NOT NULL COMMENT '居民区名称',
    CONSTRAINT chk_residential_area_name CHECK (name REGEXP '[^[:space:]]')
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '居民区表';

CREATE TABLE IF NOT EXISTS pipeline_edge (
    id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '管道编号',
    area_a_id INT UNSIGNED NOT NULL COMMENT '较小的居民区编号',
    area_b_id INT UNSIGNED NOT NULL COMMENT '较大的居民区编号',
    cost DECIMAL(12,2) NOT NULL COMMENT '敷设代价',
    CONSTRAINT uq_pipeline_edge_areas UNIQUE (area_a_id, area_b_id),
    CONSTRAINT chk_pipeline_edge_area_order CHECK (area_a_id < area_b_id),
    CONSTRAINT chk_pipeline_edge_cost CHECK (cost >= 0),
    CONSTRAINT fk_pipeline_edge_area_a FOREIGN KEY (area_a_id) REFERENCES residential_area (id),
    CONSTRAINT fk_pipeline_edge_area_b FOREIGN KEY (area_b_id) REFERENCES residential_area (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '候选管道边表';
