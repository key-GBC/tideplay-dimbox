# SKU 增量更新方案

## 1. 背景与目标

`product` 的商品更新 `update` 当前是「删除旧 SKU 后重建」，会重置 SKU 的 id 与库存。一旦有订单/秒杀/盲盒引用了旧 SKU id，编辑商品后订单里的 SKU 快照就会对不上，库存也会被意外重置。本期目标：把 `update` 改为「按 id 增量更新」，保留已有 SKU 的 id 与库存。

## 2. 现状分析

| 环节 | 现状 |
|---|---|
| `ProductServiceImpl.update` | `delete(旧 SKU)` + `saveSkus(全部重建)` |
| `SkuRequestDto` | 无 `id` 字段，无法区分新增与更新 |
| 前端 `ProductManage.vue` | 编辑时 `skus.map` 丢失 `id`，提交的 SKU 无 id |

## 3. 改动方案

### 3.1 DTO：`SkuRequestDto` 增加 `id`

```java
/** SKU id，更新时必填，新增时为空 */
private Long id;
```

### 3.2 `update` 改为增量对比

```text
1. 校验商品存在 + 分类/品牌存在
2. 查出现有 SKU 列表 existing
3. 遍历 request.skus：
   - id == null        → 新增（insert，带初始 stock）
   - id != null 且属于本商品 → 更新（只改 skuName/image/price，不动 stock）
   - id != null 但不属于本商品 → 抛 400 参数错误
4. existing 中存在但 request.skus 没有的 id → 逻辑删除
5. 保证最终至少 1 个 SKU（由 @NotEmpty 与删除逻辑兜底）
6. 缓存失效 productCacheService.evict(id)
```

> 关键：更新已有 SKU **不更新 stock**。库存变化应走单品 SKU 管理接口或补货接口，编辑商品不应静默重置库存。

### 3.3 前端 `ProductManage.vue`

- 编辑时 SKU 带 id：`detail.skus.map((s) => ({ id: s.id, skuName, image, price, stock }))`
- 新增的 SKU 行 id 为 `null`
- 删除一行时：有 id 的行从数组移除即可，后端按「existing 有但 request 没有」自动逻辑删除

## 4. 边界与校验

- SKU 归属校验：id 非空的 SKU 必须属于当前商品，否则返回 `400`。
- 至少一个 SKU：`ProductSaveRequestDto.skus` 已有 `@NotEmpty` 保证非空。
- 库存：新增 SKU 使用传入 `stock`；更新已有 SKU 不写 `stock` 字段。

## 5. 测试点

- 新增 SKU：请求带一个 `id=null` 的新 SKU，验证 insert 且初始库存正确。
- 更新 SKU：请求带 `id=已有` 的 SKU 且改了价格，验证 id 不变、库存不变。
- 删除 SKU：请求不包含某个已有 SKU，验证该 SKU 被逻辑删除。
- 归属校验：传一个其他商品的 SKU id，验证返回参数错误。

## 6. 实施流程

```text
1. 拉分支：git checkout -b feature/sku-incremental-update
2. 后端：改 SkuRequestDto + ProductServiceImpl.update
3. 前端：改 ProductManage.vue（带 id）
4. 编译 + 单元测试 + 手工联调
5. 验收通过后合并 main 并推送
```

