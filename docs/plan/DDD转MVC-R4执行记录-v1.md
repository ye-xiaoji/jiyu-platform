# DDD 转 MVC R4 执行记录

## 1. 执行边界与基线

- 依据：`docs/plan/DDD转MVC重构行动指南-v1.md` R4，以及 `docs/plan/DDD转MVC-R3执行记录-v1-review.md` 第 5 节。
- 仅迁移 `community`、`interaction`、`media`；不重做 R0-R3，不进入 R5。
- 基线 HEAD 仍为 `a641be60347a9a236e26d4e944576318da0d47a7`；保留全部 R1-R3 未提交改动、审核文档和用户资产，不执行整仓 reset/clean，不自动 commit/push。
- 由于当前权限不能写入 `.git/index.lock`，本轮使用文件系统移动而不是 `git mv`；没有写入 Git 索引。旧路径显示为删除、新路径为未跟踪是当前未提交工作区的正常表现。

## 2. 完整 Java 文件移动清单

### community（17 个）

| 原路径 | 新路径 |
| --- | --- |
| `app/backend/src/main/java/com/jiyu/community/application/AdminContentService.java` | `app/backend/src/main/java/com/jiyu/community/service/AdminContentService.java` |
| `app/backend/src/main/java/com/jiyu/community/application/CommunityService.java` | `app/backend/src/main/java/com/jiyu/community/service/CommunityService.java` |
| `app/backend/src/main/java/com/jiyu/community/domain/ArticleCategory.java` | `app/backend/src/main/java/com/jiyu/community/enums/ArticleCategory.java` |
| `app/backend/src/main/java/com/jiyu/community/domain/CommentTargetType.java` | `app/backend/src/main/java/com/jiyu/community/enums/CommentTargetType.java` |
| `app/backend/src/main/java/com/jiyu/community/domain/ContentVisibilityStatus.java` | `app/backend/src/main/java/com/jiyu/community/enums/ContentVisibilityStatus.java` |
| `app/backend/src/main/java/com/jiyu/community/domain/HelpStatus.java` | `app/backend/src/main/java/com/jiyu/community/enums/HelpStatus.java` |
| `app/backend/src/main/java/com/jiyu/community/domain/PostType.java` | `app/backend/src/main/java/com/jiyu/community/enums/PostType.java` |
| `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/ArticleDO.java` | `app/backend/src/main/java/com/jiyu/community/entity/ArticleDO.java` |
| `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/ArticleMapper.java` | `app/backend/src/main/java/com/jiyu/community/mapper/ArticleMapper.java` |
| `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/CommentDO.java` | `app/backend/src/main/java/com/jiyu/community/entity/CommentDO.java` |
| `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/CommentMapper.java` | `app/backend/src/main/java/com/jiyu/community/mapper/CommentMapper.java` |
| `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/PostDO.java` | `app/backend/src/main/java/com/jiyu/community/entity/PostDO.java` |
| `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/PostMapper.java` | `app/backend/src/main/java/com/jiyu/community/mapper/PostMapper.java` |
| `app/backend/src/main/java/com/jiyu/community/web/AdminContentController.java` | `app/backend/src/main/java/com/jiyu/community/controller/AdminContentController.java` |
| `app/backend/src/main/java/com/jiyu/community/web/AdminContentDtos.java` | `app/backend/src/main/java/com/jiyu/community/dto/AdminContentDtos.java` |
| `app/backend/src/main/java/com/jiyu/community/web/CommunityController.java` | `app/backend/src/main/java/com/jiyu/community/controller/CommunityController.java` |
| `app/backend/src/main/java/com/jiyu/community/web/CommunityDtos.java` | `app/backend/src/main/java/com/jiyu/community/dto/CommunityDtos.java` |

`community/package-info.java` 留在模块根包，未改变。

### interaction（13 个）

| 原路径 | 新路径 |
| --- | --- |
| `app/backend/src/main/java/com/jiyu/interaction/application/InteractionService.java` | `app/backend/src/main/java/com/jiyu/interaction/service/InteractionService.java` |
| `app/backend/src/main/java/com/jiyu/interaction/application/MeService.java` | `app/backend/src/main/java/com/jiyu/interaction/service/MeService.java` |
| `app/backend/src/main/java/com/jiyu/interaction/domain/FavoriteTargetType.java` | `app/backend/src/main/java/com/jiyu/interaction/enums/FavoriteTargetType.java` |
| `app/backend/src/main/java/com/jiyu/interaction/domain/LikeTargetType.java` | `app/backend/src/main/java/com/jiyu/interaction/enums/LikeTargetType.java` |
| `app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/ContentLikeDO.java` | `app/backend/src/main/java/com/jiyu/interaction/entity/ContentLikeDO.java` |
| `app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/ContentLikeMapper.java` | `app/backend/src/main/java/com/jiyu/interaction/mapper/ContentLikeMapper.java` |
| `app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/FavoriteDO.java` | `app/backend/src/main/java/com/jiyu/interaction/entity/FavoriteDO.java` |
| `app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/FavoriteMapper.java` | `app/backend/src/main/java/com/jiyu/interaction/mapper/FavoriteMapper.java` |
| `app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/MeCommentPageRow.java` | `app/backend/src/main/java/com/jiyu/interaction/projection/MeCommentPageRow.java` |
| `app/backend/src/main/java/com/jiyu/interaction/web/InteractionController.java` | `app/backend/src/main/java/com/jiyu/interaction/controller/InteractionController.java` |
| `app/backend/src/main/java/com/jiyu/interaction/web/InteractionDtos.java` | `app/backend/src/main/java/com/jiyu/interaction/dto/InteractionDtos.java` |
| `app/backend/src/main/java/com/jiyu/interaction/web/MeController.java` | `app/backend/src/main/java/com/jiyu/interaction/controller/MeController.java` |
| `app/backend/src/main/java/com/jiyu/interaction/web/MeDtos.java` | `app/backend/src/main/java/com/jiyu/interaction/dto/MeDtos.java` |

### media（11 个）

| 原路径 | 新路径 |
| --- | --- |
| `app/backend/src/main/java/com/jiyu/media/application/MediaService.java` | `app/backend/src/main/java/com/jiyu/media/service/MediaService.java` |
| `app/backend/src/main/java/com/jiyu/media/domain/MediaType.java` | `app/backend/src/main/java/com/jiyu/media/enums/MediaType.java` |
| `app/backend/src/main/java/com/jiyu/media/infrastructure/persistence/MediaFileDO.java` | `app/backend/src/main/java/com/jiyu/media/entity/MediaFileDO.java` |
| `app/backend/src/main/java/com/jiyu/media/infrastructure/persistence/MediaFileMapper.java` | `app/backend/src/main/java/com/jiyu/media/mapper/MediaFileMapper.java` |
| `app/backend/src/main/java/com/jiyu/media/infrastructure/persistence/MediaOwnerRow.java` | `app/backend/src/main/java/com/jiyu/media/projection/MediaOwnerRow.java` |
| `app/backend/src/main/java/com/jiyu/media/infrastructure/persistence/MediaReferenceRow.java` | `app/backend/src/main/java/com/jiyu/media/projection/MediaReferenceRow.java` |
| `app/backend/src/main/java/com/jiyu/media/infrastructure/storage/LocalMediaStorage.java` | `app/backend/src/main/java/com/jiyu/media/storage/LocalMediaStorage.java` |
| `app/backend/src/main/java/com/jiyu/media/infrastructure/storage/MediaStorage.java` | `app/backend/src/main/java/com/jiyu/media/storage/MediaStorage.java` |
| `app/backend/src/main/java/com/jiyu/media/web/AdminMediaController.java` | `app/backend/src/main/java/com/jiyu/media/controller/AdminMediaController.java` |
| `app/backend/src/main/java/com/jiyu/media/web/MediaController.java` | `app/backend/src/main/java/com/jiyu/media/controller/MediaController.java` |
| `app/backend/src/main/java/com/jiyu/media/web/MediaDtos.java` | `app/backend/src/main/java/com/jiyu/media/dto/MediaDtos.java` |

`media/config/MediaConfiguration.java` 与 `media/config/MediaProperties.java` 是 R1 已归位文件，本轮保留并只同步其对 `MediaStorage` 的引用。共移动 41 个 Java 文件。

## 3. 调用方、测试和 XML 引用

- 跨模块调用方：`community/service/CommunityService.java` 与 `interaction/service/InteractionService.java`/`MeService.java` 之间的既有 Service/Mapper/实体关系原样保留；`app/backend/src/main/java/com/jiyu/product/service/ProductQueryService.java` 更新 interaction Service/枚举；`app/backend/src/main/java/com/jiyu/user/infrastructure/persistence/UserDO.java` 与 `UserMapper.java` 更新 `ArticleCategory`。
- media 配置和服务：`media/config/MediaConfiguration.java`、`MediaProperties.java`、`media/service/MediaService.java`、`media/storage/LocalMediaStorage.java` 保持 `MediaStorage` 抽象和原配置属性/路径。
- 测试引用：`CommunityIntegrationTest`、`AdminContentIntegrationTest`、`InteractionIntegrationTest` 保持原路由/权限用例；`MediaIntegrationTest` 更新 `MediaFileMapper` 与 `MediaService` 的完整类名，Range、文件引用和清理用例不改。
- XML：`app/backend/src/main/resources/mapper/community/CommentMapper.xml`、`PostMapper.xml` 仅更新 namespace、resultType、javaType 的完整类名；interaction/media 没有 Mapper XML。SQL、字段、条件、排序和结果映射保持不变。
- 全局扫描 `app/backend/src/main`、`src/test`、`scripts` 未发现旧的 `com.jiyu.(community|interaction|media).(web|application|domain|infrastructure...)` 引用。

## 4. 行为与安全不变量

- HTTP 路径、方法、DTO 字段、序列化和权限注解保持；内容可见性、反枚举行为、点赞/收藏计数和角色边界保持。
- `InteractionService` 的事务入口、PostgreSQL `pg_advisory_xact_lock`、锁 key 与锁顺序保持；未改变并发 toggle 的条件写入与计数逻辑。
- `MediaStorage`/`LocalMediaStorage` 抽象保持；上传校验、媒体目录、文件路径、Range 解析/206/416 响应保持。
- media 引用计数、引用保护、软删与 GC 防误删保持；文件系统操作仍在原有 `TransactionTemplate`/事务协作边界外观下执行，未把文件操作塞入 Mapper，未改变数据库或文件删除路径。
- 未修改 SQL、DTO、数据库结构、Redis key、profile、Flyway、权限策略或业务规则；未新增依赖、账号、容器、共享服务或真实模型调用。
- 迁移前后 41 个 Java 文件在归一化 package/import/FQCN 后主体一致；2 个 community XML 在归一化 FQCN 后与 HEAD 一致。

## 5. 命令、结果与环境阻塞

环境为 Windows 工作区，cwd 为 `E:\projectfamily\web-project\robotdemo1`。本轮未建账号、改密码、启动容器/共享服务、安装浏览器/依赖或调用真实模型。

1. `mvn -q -DskipTests compile`：通过。
2. 指定 R4 回归：

   ```text
   mvn -q -Dtest=CommunityIntegrationTest,AdminContentIntegrationTest,InteractionIntegrationTest,MediaIntegrationTest test
   ```

   未进入测试执行。Surefire 在解析 `surefire-junit-platform:3.5.3` 时无法写入 `E:\apache-maven-3.9.11\mvn_repo\org\apache\maven\surefire\surefire-junit-platform\3.5.3\surefire-junit-platform-3.5.3.pom.lastUpdated`，返回 Access denied。

3. 离线重试同一四类测试：因该 provider 未从可用仓库下载，离线模式同样阻塞；没有测试通过数可报告。
4. `mvn clean verify`：clean、主代码编译和测试编译均通过；在 Surefire provider 解析阶段因上述本地仓库 tracking file 权限错误退出 1，未执行测试，不能报告 R4 的全量用例数。
5. 静态证据：旧 FQCN 扫描无结果；Java 主体归一化比对 `41/41` 通过；community 两个 XML 归一化比对通过。未将 R3 的历史 113/0/0/0 计入 R4 结果。

## 6. 推荐阅读顺序与待验边界

建议先读：行动指南 R4 → R3 审核记录第 5 节 → 本记录第 4、5 节 → `enums`/`constants` → `entity`/`projection`/`dto` → `mapper` 与 community XML → `storage`/`config` → `service` → `controller` → 跨模块调用方与四个测试 → 本记录第 2、3 节。

待验项：Maven Surefire provider 的本地仓库权限/仓库可用性恢复后，必须重新执行四个 R4 定向测试和完整 `mvn clean verify`，再补录真实测试数量、并发与权限覆盖。当前没有浏览器、真实 Redis、真实模型、共享服务或外部支付证据，不作通过推断。

R4 代码与文档工作到此停止，等待 Claude 审核；不进入 R5，不自动提交或推送。
