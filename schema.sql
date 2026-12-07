CREATE TABLE residential_area (
    id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '居民区编号',
    name VARCHAR(100) NOT NULL COMMENT '居民区名称',
    CONSTRAINT chk_residential_area_name CHECK (name REGEXP '[^[:space:]]')
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '居民区表';
