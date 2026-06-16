# RustFS 图片迁移维护说明

## 目标

将 MySQL 中保存的本地图片地址迁移到 RustFS，同时保留分步验证能力，避免一次性改库导致图片不可回退。

当前 RustFS 测试配置：

- API 地址：`http://localhost:9000`
- 控制台：`http://localhost:9001`
- Bucket：`chidian-assets`
- AccessKey：`rustfsadmin`
- SecretKey：`rustfsadmin`

后端测试接口统一在：

```text
/api/v1/dev/rustfs
```

迁移完成后，`/api/v1/dev/rustfs/**` 统一作为管理员维护入口，要求 `ADMIN` 角色；业务端不应依赖该路径。

正式图片只读预览接口为：

```text
/api/v1/assets/preview
```

## 已有接口

### 单图测试上传

```http
POST /api/v1/dev/rustfs/upload-image
```

`form-data`：

- `file`：图片文件
- `type`：可选，支持 `dish`、`avatar`、`review`、`post`、`merchant-logo`、`test`

返回 `previewUrl` 后，可用完整地址预览：

```text
http://localhost:8080{previewUrl}
```

### 图片预览

```http
GET /api/v1/dev/rustfs/preview/{objectKey}
```

该接口由后端从 RustFS 读取对象并流式返回图片，暂时不依赖 bucket 公共读权限。

该路径属于迁移期 dev 路径。稳定访问建议使用正式路径：

```http
GET /api/v1/assets/preview/{objectKey}
```

正式路径同样由后端从 RustFS 读取对象并流式返回图片，适合作为业务表中的长期图片 URL 前缀。

当前最终策略：

- 业务图片访问：公开只读 `GET /api/v1/assets/preview/{objectKey}`
- 迁移盘点、上传、备份、正式更新、回滚、路径提升：`/api/v1/dev/rustfs/**`，仅管理员可调用
- 业务表中的图片 URL 不再使用 `/api/v1/dev/rustfs/preview/...`

### 迁移预览

```http
GET /api/v1/dev/rustfs/migration-preview
```

只读 MySQL 和本地 `uploads` 目录，不上传、不更新数据库。

重点字段：

- `totalReferences`：MySQL 图片字段引用总数
- `distinctUrlCount`：去重 URL 数
- `existingLocalFileCount`：本地文件存在且可迁移数量
- `missingLocalFileCount`：数据库引用存在但本地文件缺失数量
- `externalUrlCount`：外链数量
- `rustfsUrlCount`：已迁移到 RustFS preview URL 的数量
- `candidates`：待迁移本地文件清单

### 样本上传

```http
POST /api/v1/dev/rustfs/migration-sample-upload?limit=3
```

从 `migration-preview.candidates` 前面取少量文件上传到 RustFS，返回旧 URL 到新 preview URL 的映射。

该接口不会更新 MySQL。

### 全量候选上传

```http
POST /api/v1/dev/rustfs/migration-upload-all
```

上传 `migration-preview.candidates` 中所有本地候选文件，返回完整映射。

该接口不会更新 MySQL。

### MySQL 更新预案

```http
GET /api/v1/dev/rustfs/migration-update-plan
```

基于 `migration-preview.candidates` 生成旧 URL 到新 RustFS preview URL 的替换计划。

该接口不会更新 MySQL。

重点字段：

- `backupTableName`：建议使用的备份表名，当前为 `image_url_migration_backup`
- `mappingCount`：待替换素材映射数量
- `totalReferenceCount`：这些素材在 MySQL 图片字段中的引用次数
- `mappings[].oldUrlVariants`：需要匹配的旧 URL 形式，例如 `/uploads/...` 和 `http://localhost:8080/uploads/...`
- `mappings[].newUrl`：目标 RustFS preview URL

### 备份 MySQL 旧图片 URL

```http
POST /api/v1/dev/rustfs/migration-backup
```

创建并填充备份表 `image_url_migration_backup`。

备份表字段：

- `source_table`：原表名
- `source_column`：原图片字段名
- `source_id`：原表主键 ID
- `old_url`：迁移前 URL
- `created_at`：备份时间

该接口使用 `INSERT IGNORE`，同一个表字段同一行只保留首次备份值，重复调用不会覆盖原始 URL。

### 正式更新 MySQL 图片 URL

```http
POST /api/v1/dev/rustfs/migration-apply
```

该接口会：

1. 先调用备份逻辑，确保旧图片 URL 已写入 `image_url_migration_backup`
2. 基于 `migration-update-plan` 的映射分表更新图片 URL
3. 返回每个表字段更新的行数

该接口会修改 MySQL 业务表中的图片字段。

### 回滚 MySQL 图片 URL

```http
POST /api/v1/dev/rustfs/migration-rollback
```

该接口会从 `image_url_migration_backup` 读取首次备份的旧 URL，并按原表主键回填到 8 个图片字段。

返回重点字段：

- `backupTableName`：使用的备份表名，当前为 `image_url_migration_backup`
- `backupRows`：备份表当前记录数
- `totalRolledBackRows`：本次实际回填的总行数
- `tableUpdates`：每个业务表字段的回填行数

注意：

- 回滚接口依赖 `image_url_migration_backup` 已存在且已完成备份。
- 回滚按 `source_table + source_column + source_id` 定位原业务行，不依赖当前图片 URL 是否仍是某个固定 preview URL。
- RustFS 中已上传的对象不会被删除，回滚只恢复 MySQL 图片字段。

### 提升 preview URL 到正式 assets 路径

```http
POST /api/v1/dev/rustfs/migration-promote-preview-path
```

该接口会把 8 个图片字段中的：

```text
/api/v1/dev/rustfs/preview/...
```

批量替换为：

```text
/api/v1/assets/preview/...
```

用途：

- 迁移早期如果已把业务表更新为 dev preview URL，可用该接口切到正式 assets preview URL。
- 新增的迁移更新预案默认会生成 `/api/v1/assets/preview/...`，后续迁移不应再写入 dev preview URL。

注意：

- 调用前必须先部署或重启包含 `GET /api/v1/assets/preview/**` 的后端版本。
- 该接口只替换 dev preview 前缀，不会修改外链、本地 `/uploads/...` 或已经是正式 assets preview 的 URL。
- 该接口会修改 MySQL 业务表。

## 当前纳入迁移扫描的字段

- `dish.cover_image_url`
- `dish_image.image_url`
- `student_post.cover_image_url`
- `student_post_image.image_url`
- `review_image.image_url`
- `sys_user.avatar_url`
- `merchant.logo_url`
- `lottery_pool.cover_image_url`

## 推荐迁移流程

1. 调用 `GET /api/v1/dev/rustfs/migration-preview`，确认候选数量和缺失文件数量。
2. 调用 `POST /api/v1/dev/rustfs/migration-sample-upload?limit=3`，抽样上传。
3. 用返回的 `previewUrl` 逐个打开，确认图片可预览。
4. 调用 `POST /api/v1/dev/rustfs/migration-upload-all`，上传全部候选文件并保存返回映射。
5. 调用 `GET /api/v1/dev/rustfs/migration-update-plan`，确认旧 URL 到新 URL 的替换计划。
6. 调用 `POST /api/v1/dev/rustfs/migration-backup`，备份 MySQL 图片字段旧值。
7. 调用 `POST /api/v1/dev/rustfs/migration-apply`，按映射分表更新 MySQL 图片 URL。
8. 如果返回的是 dev preview URL，部署新版后调用 `POST /api/v1/dev/rustfs/migration-promote-preview-path`，切到正式 assets preview URL。
9. 重新调用业务查询接口，确认图片字段已切到 RustFS preview URL。

## 正式迁移执行记录

当前状态：图片资源完整迁移已完成。数据库业务图片字段、商家 logo 外链、正式访问路径、种子脚本中的旧图片地址均已切换到 RustFS assets preview 策略。

正式执行时建议记录：

- 检查时间：2026-06-15 10:30 Asia/Shanghai
- 本轮是否调用 `migration-apply`：否，原因是更新预案已无待更新映射
- `migration-update-plan.mappingCount`：0
- `migration-update-plan.totalReferenceCount`：0
- 执行后 `migration-preview.existingLocalFileCount`：0
- 执行后 `migration-preview.missingLocalFileCount`：0
- 路径提升前 `migration-preview.rustfsUrlCount`：29 个去重 RustFS URL
- 路径提升前 8 个图片字段统计：106 条 RustFS preview URL，0 条本地 `/uploads/...` URL，3 条外链
- 备份表 `image_url_migration_backup`：109 条备份，其中 106 条为原始本地图片 URL，0 条 RustFS URL
- 遗留外链：3 条商家 logo，分别为 `https://example.com/logo/sichuan.png`、`https://example.com/logo/lightfood.png`、`https://example.com/logo/bbq.png`
- 抽样验证过的业务接口：`GET /api/v1/dishes?page=1&size=3`、`GET /api/v1/posts?page=1&size=3`、`GET /api/v1/merchants`
- 抽样验证过的 preview URL：`GET /api/v1/dev/rustfs/preview/avatar/20260506/fcd6faeb-8dfb-43c2-a8aa-45e4e5e4a185.jpg` 返回 `200 image/jpeg`

### 当前待执行的路径提升

本轮已在代码中新增正式路径 `GET /api/v1/assets/preview/**`，并将后续迁移生成的新 URL 默认切换为 `/api/v1/assets/preview/...`。

已执行：

1. 已重启后端，加载新增的 assets preview controller。
2. 已调用 `POST /api/v1/dev/rustfs/migration-promote-preview-path`，将当前库中的 dev preview URL 提升为正式 assets preview URL。
3. 路径提升接口返回 `totalUpdatedRows = 106`：
   - `dish.cover_image_url`：27
   - `dish_image.image_url`：48
   - `student_post.cover_image_url`：1
   - `student_post_image.image_url`：1
   - `review_image.image_url`：0
   - `sys_user.avatar_url`：1
   - `merchant.logo_url`：0
   - `lottery_pool.cover_image_url`：28
4. 已调用 `GET /api/v1/dev/rustfs/migration-preview`，确认 RustFS URL 仍被正确统计。
5. 已抽样调用业务接口，确认返回图片 URL 前缀为 `/api/v1/assets/preview/...`。
6. 已抽样打开 assets preview URL，确认图片可显示。

### 商家 logo 外链处理记录

已处理 3 条 `https://example.com/logo/...` 商家 logo 外链。

处理方式：

1. 为 3 个商家生成临时 PNG logo：
   - `川味小炒`：红底“川味”
   - `能量轻食`：绿底“轻食”
   - `烤肉饭屋`：橙底“烤肉”
2. 通过 `POST /api/v1/dev/rustfs/upload-image` 上传到 RustFS，类型为 `merchant-logo`。
3. 更新 `merchant.logo_url` 为正式 assets preview URL。

更新结果：

- `merchant.id = 1`：`/api/v1/assets/preview/merchant-logo/20260615/787300e7-b943-4628-8179-9fa4a8317cba.png`
- `merchant.id = 2`：`/api/v1/assets/preview/merchant-logo/20260615/442bf7ce-6496-487d-b17e-1d7891b5c660.png`
- `merchant.id = 3`：`/api/v1/assets/preview/merchant-logo/20260615/800c680f-4cef-4e57-a053-f46dd44b18e4.png`

最终验证：

- `migration-preview.totalReferences`：109
- `migration-preview.existingLocalFileCount`：0
- `migration-preview.missingLocalFileCount`：0
- `migration-preview.externalUrlCount`：0
- `migration-preview.rustfsUrlCount`：32 个去重 RustFS URL
- 当前 8 个图片字段统计：109 条 assets preview URL，0 条 dev preview URL，0 条本地 `/uploads/...` URL，0 条外链
- 3 个商家 logo assets preview URL 均返回 `200 image/png`

### 种子脚本迁移记录

为避免后续重建库或重新执行种子脚本时重新写回旧图片地址，已同步更新数据库脚本：

- `database/07_student_browse_seed.sql`：3 个商家 logo 从 `https://example.com/logo/...` 改为 RustFS assets preview URL。
- `database/17_update_dish_image_urls.sql`：20 个菜品图片从 `/uploads/dish/...` 改为 `/api/v1/assets/preview/dish/...`。

当前仓库关键路径检查结果：

- `database` 中不再包含 `example.com/logo`、`/uploads/` 或 `/api/v1/dev/rustfs/preview` 图片数据。
- `frontend-web/src` 和 `frontend-MiniProgram/pages` 中不再包含旧图片路径依赖。
- 后端主代码中保留的旧路径仅用于兼容本地上传、迁移预览、回滚和路径提升逻辑。

## 正式迁移后验证清单

1. 调用 `GET /api/v1/dev/rustfs/migration-preview`，确认本地候选数量下降，RustFS URL 数量上升，缺失本地文件数量仍为 0。
2. 抽样调用菜品列表/详情、抽奖池、帖子、用户头像、商家 logo 等业务接口。
3. 确认返回图片 URL 已变为 `/api/v1/dev/rustfs/preview/...`。
4. 用浏览器或 Apifox 打开抽样 preview URL，确认图片可正常显示。
5. 单独确认外链，例如 `https://example.com/logo/...`，决定忽略、下载上传或替换为真实图片。

## 回滚思路

更新 MySQL 前必须先执行备份，`migration-apply` 会自动调用备份逻辑，也可以提前手动调用 `migration-backup`。

如果更新后发现问题，优先调用自动回滚接口：

```http
POST /api/v1/dev/rustfs/migration-rollback
```

回滚完成后，再调用：

```http
GET /api/v1/dev/rustfs/migration-preview
```

预期现象：

- `/uploads/...` 本地图片 URL 数量恢复。
- RustFS preview URL 数量下降。
- `missingLocalFileCount` 仍为 0。

RustFS 中已上传的对象可以先保留，不急于删除。

## 迁移接口权限验收

验收时间：2026-06-15 14:13 Asia/Shanghai。

- `HEAD /api/v1/assets/preview/avatar/20260506/fcd6faeb-8dfb-43c2-a8aa-45e4e5e4a185.jpg`：返回 `200`，确认正式图片预览路径仍可公开只读访问。
- 未登录调用 `GET /api/v1/dev/rustfs/migration-preview`：返回 `401`。
- 管理员调用 `GET /api/v1/dev/rustfs/migration-preview`：返回 `200`。
- 普通学生账号调用 `GET /api/v1/dev/rustfs/migration-preview`：返回 `403`。
- 全局异常处理已覆盖 Spring Security 方法级授权拒绝，避免普通用户访问维护接口时落入 `500`。

## 图片显示故障排查记录

排查时间：2026-06-15 14:26 Asia/Shanghai。

- 现象：菜品图片已上传到 Docker 部署的 RustFS，但页面部分图片不显示。
- 根因 1：中文文件名图片的 preview URL 会被浏览器编码为 `%E7...`，后端 preview controller 直接把编码后的路径传给 MinIO/RustFS 客户端，客户端再次编码 `%`，最终请求到 `%25E7...`，RustFS 返回 `NoSuchKey`。
- 修复：`/api/v1/assets/preview/**` 和 `/api/v1/dev/rustfs/preview/**` 在读取对象前统一对 object key 做 UTF-8 URL decode。
- 根因 2：公开菜品列表 VO 未携带 `coverImageUrl`，部分页面只读取封面字段时会显示为空。
- 修复：`DishListVo` 新增 `coverImageUrl`，`DishMapper.selectDishList` 查询 `d.cover_image_url AS coverImageUrl`。
- 验证：中文菜品图 `HEAD /api/v1/assets/preview/dish/20260506/%E7%89%9B%E8%82%89%E8%83%BD%E9%87%8F%E7%A2%97.png` 返回 `200 image/png`；公开菜品列表已返回 `coverImageUrl`。

## 注意事项

- 当前迁移上传接口只负责上传和返回映射，不更新 MySQL。
- `http://localhost:8080/uploads/...` 会归一化为 `/uploads/...`，按本地物理文件处理。
- 外链如 `https://example.com/...` 不会作为本地文件上传，需要单独确认是否下载或替换。
- 未被 MySQL 引用的 `backend/uploads` 文件不在默认迁移范围内。
- 如果后续要让前端直接访问 RustFS，需要额外处理 bucket 公开读策略或生成可访问 URL。
- 迁移接口不应长期公开免登录；当前代码已将 `/api/v1/dev/rustfs/**` 收紧为 `ADMIN` 角色维护入口。
- 正式业务图片预览只保留 `/api/v1/assets/preview/**` 公开只读访问。
