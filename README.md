# 8、管道敷设施工方案

## 当前进度（先看这里）

技术方案：**Spring Boot 后端最小 MVP**，前端暂不做。代码在 [`backend/`](backend/)，接口说明见 [`backend/README.md`](backend/README.md)。

| 必做功能 | 状态 |
| --- | --- |
| 1. 从数据库读取敷设代价 | 已实现（API） |
| 2. 构图，且 `N > 10` | 已实现（API） |
| 3. Prim / Kruskal 比较 | 骨架已实现；**算法本体待你填** |
| 4. 输出方案（边 + 总代价） | 未做（留给小伙伴） |
| 5. 菜单 / 交互 | 未做（留给小伙伴；后续可用前端） |
| 6. 非法数据与不连通图处理 | 仅有基础报错；完整交互未做 |

## 设计内容

为居民区之间敷设煤气管道或通信网络设计施工方案管理程序。设有 `N` 个居民区（`N > 10`），任意两个居民区之间均可敷设管道，但敷设代价不同。

从数据库读取敷设代价（权重），构造无向图。采用最小生成树算法选出总代价最小的敷设方案，输出总代价，并以边列表或图形化形式在屏幕上展示方案结果。

## 数据要求

居民区、边（敷设代价）及方案结果的数据结构应清晰，能够支持代价信息读取、无向图构造、最小生成树求解、方案输出，以及数据的保存和加载。

## 必做功能

1. 从数据库读取敷设代价信息。
2. 以居民区为顶点构造无向图，顶点数须满足 `N > 10`。
3. 分别用 Prim 和 Kruskal 算法求最小生成树，并比较两者的结果。
4. 输出敷设方案，包括选中的边及总代价。
5. 提供菜单交互，并处理非法输入。
6. 处理非法数据与不连通图。

## 存储结构

- 图采用邻接矩阵或邻接表存储。
- 数据库至少建立 3 张表，包括居民区表、边表和方案结果表。
- 将边信息和方案结果存入数据库，支持按代价范围查询和方案历史查询。

### 数据库表设计

一个方案会选中多条管道，同一条管道也可能被多个方案选中。因此用一张方案明细表记录“哪个方案选了哪条管道”。

| 表名 | 一行代表什么 | 字段 |
| --- | --- | --- |
| `residential_area` 居民区表 | 一个居民区 | `id` 为自动分配的整数主键，`name` 为居民区名称，使用 `VARCHAR(100) NOT NULL`。 |
| `pipeline_edge` 边表 | 两个居民区之间的一条候选管道 | `id` 为整数主键，`area_a_id` 和 `area_b_id` 均引用 `residential_area.id`，`cost` 为当前敷设代价。 |
| `construction_plan` 方案结果表 | 一种算法在一次计算中生成的方案 | `id` 为自动分配的整数主键，`algorithm` 记录 `Prim` 或 `Kruskal`，`created_at` 默认为生成时间。 |
| `plan_edge` 方案明细表 | 某个方案选中的一条边 | `plan_id` 引用 `construction_plan.id`，`edge_id` 引用 `pipeline_edge.id`，两者合起来作为主键。`selected_cost` 记录选中时的敷设代价。 |

在项目根目录的终端运行 `mysql -u 用户名 -p 数据库名 < schema.sql`，把用户名和数据库名换成自己的，即可创建四张表。已建过居民区表和边表时，同一条命令会补建方案表和明细表并保留原数据。[建表脚本](schema.sql)

用旧版脚本建过表的数据库，可执行一次 `ALTER TABLE residential_area DROP CHECK chk_residential_area_name;` 移除旧的名称格式检查。

所有字段均为必填。两个代价字段都用 `DECIMAL(12,2)` 保存；允许零、禁止负值，以及无向边端点顺序，由程序写入前校验，表里不重复写 `CHECK`。

- **防止重复边**。保存前把较小的居民区编号放在 `area_a_id`，并保证 `area_a_id < area_b_id`。数据库对这对编号做唯一约束。这样，1 到 2 和 2 到 1 只算一条边，也不会出现居民区连到自己的记录。
- **按代价查询**。用 `pipeline_edge.cost` 筛选指定范围内的管道，包含范围的两个端点。
- **保存和查看历史**。程序应在同一事务中保存方案和选边明细，并保留被历史方案引用的边的原端点。按 `created_at` 查看历史，按 `plan_id` 读取选中的边。把这些边的 `selected_cost` 相加就是当时的总代价，以后调价也能还原原方案。

### 表与程序对象的对应关系

`ResidentialArea` 表示一个居民区，`PipelineEdge` 表示一条边的两个端点和代价。`ConstructionPlan` 管理本方案选中的边，并用选中时的代价计算总价。

程序从数据库读出全部居民区和候选边来构图，这样也能发现没有任何连边的居民区。Prim 和 Kruskal 对同一张图分别求解，各自返回一个 `ConstructionPlan`。数据库读写由单独的存取代码负责。

## 代码结构与协作分工

根目录只保留课设文档与建表脚本；可运行代码都在 `backend/`。

```
classdesign/
├── schema.sql                 # 四张表
├── README.md                  # 本题说明 + 进度
└── backend/                   # Spring Boot
    ├── pom.xml
    ├── README.md              # 启动与 API
    └── src/main/java/com/classdesign/
        ├── model/             # 居民区、边、方案
        ├── mapper/            # 功能1：读 MySQL
        ├── graph/             # 功能2：无向图 + N>10
        ├── service/           # 接口：读库编排、比较两种算法
        │   ├── impl/          # Service 实现类
        │   └── solver/        # MstSolver 接口
        │       └── impl/      # Prim / Kruskal（你改这里）
        ├── controller/        # HTTP 接口
        ├── dto/               # 请求/响应小对象（含统一外壳 ApiResult）
        └── exception/         # 异常转 ApiResult
```

| 谁 | 改哪里 |
| --- | --- |
| 你 | 只改 `backend/.../service/solver/impl/PrimSolver.java` 和 `KruskalSolver.java` |
| 小伙伴 | 功能 4–6（输出、交互、非法/不连通）；不要改你的两个 Solver |
| 公共约定 | `ConstructionPlan` 表示一套方案；算法返回它，展示层只读它 |

### 最小 API（细节见 backend/README）

- `GET /api/v1/areas`、`/edges`、`/edges/by-cost` → 功能 1
- `GET /api/v1/graph/summary` → 功能 2
- `POST /api/v1/mst/compare` → 功能 3（算法未写完时返回未实现）
- 成功/失败都包在 `ApiResult`（`code` / `message` / `data`）里

### 启动

1. `mysql -u 用户名 -p 数据库名 < schema.sql`，准备 `N > 10` 样例数据。
2. `cd backend && cp .env.example .env`，改 `.env` 里的数据库账号密码。
3. 在 `backend` 目录运行 `mvn spring-boot:run`（工作目录要在 `backend`，才会读到 `.env`）。

## 测试重点

- 居民区数量不符合要求（`N ≤ 10`）。
- 负权边。
- 重复边。
- 图不连通。
