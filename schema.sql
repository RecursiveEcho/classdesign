-- =============================================================================
-- 管道敷设施工方案：建表脚本
-- 用途：创建 4 张表，存居民区、候选管道、施工方案、方案选中的管道。
-- 用法：mysql -u 用户名 -p 数据库名 < schema.sql
-- 说明：表已存在时不会覆盖；可重复执行以补建缺失的表。
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. 居民区表
-- 一行 = 一个居民区（图里的一个点）。
-- 例：id=1 名称「阳光小区」。
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS residential_area (
    id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '居民区编号，主键，插入时自动递增',
    name VARCHAR(100) NOT NULL COMMENT '居民区名称，必填，最长 100 字'
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '居民区表：图中的顶点';

-- -----------------------------------------------------------------------------
-- 2. 候选管道边表
-- 一行 = 两个居民区之间可敷设的一条管道（图里的一条边）及当前代价。
-- 无向边：较小编号放 area_a_id，较大编号放 area_b_id，
--         这样「1—2」和「2—1」只存一条，也不会出现自己连自己。
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pipeline_edge (
    id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '管道编号，主键，插入时自动递增',
    area_a_id INT UNSIGNED NOT NULL COMMENT '端点居民区编号（较小的那个）',
    area_b_id INT UNSIGNED NOT NULL COMMENT '端点居民区编号（较大的那个）',
    -- 代价非负、area_a_id < area_b_id 由程序写入前校验，此处不重复 CHECK
    cost DECIMAL(12,2) NOT NULL COMMENT '当前敷设代价，保留两位小数',
    -- 同一对居民区只能有一条候选管道
    UNIQUE (area_a_id, area_b_id),
    -- 两端必须是已存在的居民区
    FOREIGN KEY (area_a_id) REFERENCES residential_area (id),
    FOREIGN KEY (area_b_id) REFERENCES residential_area (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '候选管道边表：图中的边及敷设代价';

-- -----------------------------------------------------------------------------
-- 3. 施工方案表
-- 一行 = 某次用某种算法算出的一套敷设方案（历史记录的“封面”）。
-- algorithm 一般写 Prim 或 Kruskal；总代价不单独存，由明细表 selected_cost 相加得到。
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS construction_plan (
    id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '方案编号，主键，插入时自动递增',
    algorithm VARCHAR(20) NOT NULL COMMENT '求解算法名称，如 Prim、Kruskal',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '方案生成时间，默认当前时刻'
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '施工方案表：一次算法求解的结果摘要';

-- -----------------------------------------------------------------------------
-- 4. 方案管道明细表
-- 一行 =「某个方案选中了某条管道」；一个方案多行，一条管道也可被多个方案引用。
-- selected_cost 记下选中当时的代价，以后边表调价也能还原历史总代价。
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS plan_edge (
    plan_id INT UNSIGNED NOT NULL COMMENT '所属方案编号，对应 construction_plan.id',
    edge_id INT UNSIGNED NOT NULL COMMENT '选中的管道编号，对应 pipeline_edge.id',
    -- 代价非负由程序写入前校验，此处不重复 CHECK
    selected_cost DECIMAL(12,2) NOT NULL COMMENT '选中当时的敷设代价',
    -- 同一方案里同一条管道只记一次
    PRIMARY KEY (plan_id, edge_id),
    -- 方案、管道都必须已存在
    FOREIGN KEY (plan_id) REFERENCES construction_plan (id),
    FOREIGN KEY (edge_id) REFERENCES pipeline_edge (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '方案管道明细表：方案与选中边的对应关系';
