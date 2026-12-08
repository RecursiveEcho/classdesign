# backend（Spring Boot）

## 已实现（对应课设功能 1-6 + 存储要求）

1. 功能1：从 MySQL 读取居民区与管道代价
2. 功能2：构造无向图并校验 `N > 10`
3. 功能3：比较 Prim 和 Kruskal 的总代价并返回选中的管道
4. 功能4-6：输出方案（选边+总价）、菜单交互、非法数据与不连通图处理
5. 存储要求：每次比较自动把两套方案存入 `construction_plan` / `plan_edge`（同一事务），并提供历史列表与详情查询

关键文件：算法在 `service/solver/impl/PrimSolver.java`（优先队列）、`KruskalSolver.java`（并查集）；方案存档在 `model/PlanRecord`、`model/PlanEdgeRecord`、`mapper/PlanRecordMapper`、`mapper/PlanEdgeRecordMapper`、`service/PlanService`；构图与非法边校验（负代价/自环/重复边/悬空端点）在 `graph/UndirectedGraph.java`。

## 启动

1. 先在项目根执行：`mysql -u 用户名 -p 数据库名 < ../schema.sql`
2. 复制本地环境文件并改账号：`cp .env.example .env`
3. 在 `backend` 目录运行（必须在此目录，才会加载 `.env`）：

```bash
mvn spring-boot:run
```

## 前端启动

先按上面的步骤启动后端，然后在另一个终端运行：

```bash
cd frontend
npm install
npm run dev
```

在项目根目录执行上述命令，按终端显示的地址打开网页。前端默认连接 `localhost:8080`；如果后端使用其他端口，可在启动前端时指定，例如 `VITE_API_TARGET=http://localhost:18083 npm run dev`。三维场景需要支持 WebGL 的浏览器。

## API 列表

- `GET /api/v1/areas` 读取居民区
- `GET /api/v1/edges` 读取候选边
- `GET /api/v1/edges/by-cost?min=1&max=100` 按代价范围查边
- `GET /api/v1/graph/summary` 构图并返回顶点/边数量（会触发 `N > 10` 校验）
- `POST /api/v1/mst/compare` 比较两算法，返回总代价及各自选中的管道，并把两套方案存档（响应含 `firstPlanId` / `secondPlanId`）
- `GET /api/v1/plans` 历史方案列表（按生成时间倒序，含总价与选中边数）
- `GET /api/v1/plans/{id}` 方案详情（算法、时间、选中管道明细与总价；方案不存在时返回 404 `NOT_FOUND`）

所有接口（含报错）统一包在 `ApiResult` 里：

```json
{
  "code": "OK",
  "message": "success",
  "data": { }
}
```

比较结果中的 `firstSelectedEdges` 和 `secondSelectedEdges` 分别对应第一、第二种算法。
每条管道包含 `id`、`areaAId`、`areaAName`、`areaBId`、`areaBName` 和选中时的 `selectedCost`。例如（仅展示一条明细）：

```json
{
  "code": "OK",
  "message": "success",
  "data": {
    "firstAlgorithm": "Prim",
    "firstTotal": 1.00,
    "secondAlgorithm": "Kruskal",
    "secondTotal": 1.00,
    "sameTotalCost": true,
    "firstSelectedEdges": [{"id": 1, "areaAId": 1, "areaAName": "居民区A", "areaBId": 2, "areaBName": "居民区B", "selectedCost": 1.00}],
    "secondSelectedEdges": [{"id": 1, "areaAId": 1, "areaAName": "居民区A", "areaBId": 2, "areaBName": "居民区B", "selectedCost": 1.00}],
    "firstPlanId": 1,
    "secondPlanId": 2
  }
}
```

实际请求须满足居民区数大于 10；总代价相同的方案可以选中不同管道。

失败时 `code` 为错误码（如 `VALIDATION_ERROR`），`data` 为 `null`。

比较请求体示例：

```json
{
  "firstAlgorithm": "Prim",
  "secondAlgorithm": "Kruskal"
}
```
