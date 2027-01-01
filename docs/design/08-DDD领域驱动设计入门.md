# DDD 领域驱动设计系统入门 —— 写给 MVC 背景的 Java 开发者

> 版本：v1.0 ｜ 目的：从 MVC/三层架构出发理解 DDD，建立对 AI（codex 等）生成代码的**审查框架**
> 关联：docs/00（本项目架构约定）、docs/03（数据库设计）、docs/07（测试计划）
> 阅读建议：先读 §1-§2 建立动机与全景，重点精读 §4（战术设计）、§6（代码对比）、§8（代码把控清单），§9 是落地路线

---

## 0. 三十秒版 TL;DR

| 问题 | 答案 |
|---|---|
| DDD 是什么？ | 一套**用业务模型组织代码**的方法论（不是框架、不是新技术栈），含战略（切边界）与战术（建模）两部分 |
| MVC 缺什么？ | MVC 是**技术分层**（管 Controller→Service→DB 的数据流）；DDD 强调**业务先建模**，再让技术适配模型 |
| 最核心的一个转变？ | **贫血模型 → 充血模型**：让业务规则住进领域对象里，而不是堆在 Service 里判断魔法数字 |
| 对单体 MVP 值不值得？ | 值得**借思想**：模块化 + 关键子域聚合建模 + 防腐，不等于要上全套重流程 |
| 学了用来干嘛？ | 能判断 AI 生成的代码"业务规则放对位置没有、边界破没破、依赖方向倒没倒" |

---

## 1. 动机：MVC/三层架构的代码是怎么一步步烂掉的

### 1.1 你熟悉的形态（也是本项目当前形态）

```
Controller（收参/返回）→ Service（业务+事务，一个类几百行）→ Mapper/DAO（SQL）
                             ↓
                        Entity = 数据库表映射（只有 getter/setter）
```

国内 Java Web 的"Controller-Service-Mapper"，本质是 **MVC 中 Model 层被简化成数据库表映射**的三层架构。它在简单 CRUD 时非常高效——这也是它统治国内后端这么多年的原因。

### 1.2 当业务复杂起来，问题开始出现

```java
// 典型"贫血模型"代码：Entity 只是数据壳，规则散落在 Service
@Service
public class OrderService {
    public void pay(Long orderId, boolean simulateSuccess) {
        Orders order = orderMapper.selectById(orderId);
        if (order.getStatus() == 2) {                    // 魔法数字 2 是什么？
            throw new BizException("订单已取消不能支付");
        }
        if (simulateSuccess) {
            order.setStatus(1);                          // 1=已支付？还是待支付？
            order.setPaidAt(LocalDateTime.now());
            orderMapper.updateById(order);               // 散落的 update
            paymentService.updateStatus(orderId, 1);     // 另一张表又改一次
        } else {
            paymentService.updateStatus(orderId, 2);     // 失败状态散落两处判断
        }
    }
    // …… 取消订单也写一套 if/else；退款将来再写一套
}
```

这类代码的典型病征（对照你自己的经验检查）：

1. **魔法数字泛滥**：`status == 1` 的含义只存在于程序员脑子里，没人能说出"2 在交易上下文里到底是不是取消"。
2. **规则散落**：同一个状态机逻辑，在"支付""取消""查询"三个 Service 方法里各写一遍，改一处漏两处。
3. **Entity 是"死壳"**：它不阻止任何非法操作——任何 Service 都能 `order.setStatus(999)` 然后保存。
4. **领域语言丢失**：代码里全是 `status/flag/type`，业务上说的"待支付、已支付、已取消"在代码里没有名字。
5. **Service 上帝化**：一个 Service 同时操作 orders/payment/user 三张表，谁也说不清它的职责边界。
6. **几乎无法单元测试**：要测"支付规则"，得先 mock Mapper、Service、事务……规则本身被 IO 淹没。

> 本质：**业务复杂度被平均摊平到了每一行 IO 代码里**。CRUD 简单时没问题；规则一多，摊平的成本（改错、重复、不可测）就指数上涨。

---

## 2. DDD 全景：战略设计与战术设计

DDD（Domain-Driven Design，领域驱动设计）分两半，经常被混为一谈：

```
┌──────────────────── 战略设计（大图：系统怎么切） ────────────────────┐
│  子域 Subdomain          核心域 / 支撑域 / 通用域                     │
│  限界上下文 BC           一个业务边界 = 一个独立模型 + 一个代码模块     │
│  上下文映射 CM            上下文之间怎么协作（防腐层/开放主机/共享内核） │
│  通用语言 UL             业务术语在代码/文档/沟通中统一                 │
└──────────────────────────────────────────────────────────────────────┘
                              │ 战略定了边界，战术填边界内的代码
┌──────────────────── 战术设计（小图：模块内怎么建模） ─────────────────┐
│  实体 Entity ──── 值对象 Value Object                                 │
│  聚合 Aggregate（聚合根 Aggregate Root，一致性/事务边界）               │
│  领域服务 / 领域事件 / 仓储 Repository / 工厂                          │
└──────────────────────────────────────────────────────────────────────┘
```

- **战略设计回答**："这个业务系统该拆成几块？每块的模型长什么样、边界在哪？块之间怎么通信？"——微服务拆分、中台建设、多模块单体，都靠它。
- **战术设计回答**："在一个边界（模块）内，实体/值对象/聚合怎么组织，规则放哪，数据怎么存取。"——这是**写代码的人每天面对的**。

对单人或小团队 MVP：**先学战术，用它规范模块内部；战略只在系统明显过大时全面展开**。

---

## 3. 战略设计速览（看懂大图）

### 3.1 通用语言 Ubiquitous Language
业务方说"下单但还没付钱"，代码里就应该有 `OrderStatus.PENDING_PAYMENT` 或中文枚举注释，而不是 `status=0`。
**通用语言 = 让代码可被业务讨论**。它是 DDD 最便宜、收益最直接的实践，MVC 项目也能立刻用。

### 3.2 子域 Subdomain
业务按重要度分：
| 子域 | 含义 | 本项目（机器人平台）参考 |
|---|---|---|
| 核心域 | 决定产品竞争力的部分，投入最大 | 高客单机器人的"选型-询价-交易"链路、技术社区对销售的导流 |
| 支撑域 | 需要但没有差异化 | 订单履约、帖子审核流 |
| 通用域 | 买现成的即可 | 用户账号体系（可用现成方案/简化）、文件存储 |

> 提醒：核心域判断因人而异，这里只是示范"怎么想"。

### 3.3 限界上下文 Bounded Context（战略设计的核心）
一句话：**同一个词在不同业务场景里含义不同，所以模型要按业务边界切分，各自独立演化**。

例："订单"在**交易上下文**里关心 金额/状态/收货人；在**售后上下文**里关心 凭证/责任方——它们不该共用同一个 Order 类。
本项目 `server` 里按 `module/user、product、trade、forum、admin` 分包，**这已经是限界上下文的雏形**（模块化单体的边界）。战略设计就是告诉你：边界内部可以自治，**边界之间只通过明确的接口（而不是互相改表）协作**。

### 3.4 上下文映射与防腐层 ACL
两个上下文要协作时，常见手段（重点记一个）：
- **防腐层 Anti-Corruption Layer（ACL）**：在"我方边界"上放一个翻译适配层，把对方的模型翻译成我方的模型，**防止对方的模型/概念污染我的领域**。
- 典型场景：对接外部支付网关、对接老系统、对接别的团队的模型。

> 例：`PaymentGateway` 接口（docs/00 里我们预留的支付抽象）就是一个雏形 ACL：业务只认识 `PayResult`，不认识微信/支付宝的报文结构。

---

## 4. 战术设计（写代码的核心知识）

> 这块决定你能不能看出 AI 写的代码"像不像 DDD"。六个构件：实体、值对象、聚合、领域服务、领域事件、仓储。

### 4.1 实体 Entity
- 有**唯一标识**（ID），标识贯穿生命周期不变；
- 有**生命周期**，状态可变；
- 判断标准：业务上"它是谁"比"它是什么"重要。例：订单、用户、帖子是实体（有 id，会经历状态变化）。

### 4.2 值对象 Value Object
- **没有标识**，两个对象"值相等"就算同一个；
- **不可变**（创建后不可改，要新值就新建）；
- 判断标准：业务上"它是什么"（长什么样）比"它是谁"重要。例：金额、地址、时间段、颜色、评分。

```java
// 反例：金额用原始类型散落 —— 分和元混用、负金额没人管
public void pay(Order o, long amountFen) { ... }   // 谁能保证不传负数？

// 正例：值对象自带规则
public record Money(long amountFen) {
    public Money {
        if (amountFen < 0) throw new IllegalArgumentException("金额不能为负");
    }
    public Money add(Money other) { return new Money(amountFen + other.amountFen); }
}
```
值对象把"低级的对/错"关在类型里，编译器帮你挡掉一类 bug。

### 4.3 聚合 Aggregate 与聚合根 Aggregate Root（战术设计最重要）
- **聚合 = 一组必须保持一致的对象的边界**；
- **聚合根 = 这个边界的唯一入口**：外部要改聚合里任何东西，都必须通过聚合根的方法；
- 聚合边界 = **事务边界**：一个事务只改一个聚合；
- 跨聚合的一致性，不用"一个大事务"，而用领域事件 + 最终一致。

```java
// 反例：购物车直接把 item 暴露出去随便改（绕过校验）
cart.getItems().get(0).setQuantity(-5);   // 谁都能改坏它

// 正例：聚合根是唯一入口，内部一致性由它保证
public class Cart {                        // 聚合根
    private CartId id;
    private List<CartItem> items;          // CartItem 是聚合内部实体
    public void addItem(SkuId skuId, int qty) {
        if (qty <= 0) throw new IllegalArgumentException("数量必须为正");
        // 相同 sku 合并数量等规则都在这里
    }
}
```
**判定聚合的实用口诀（Vernon）**：① 在一致性边界内建模（别把不需要一起保证一致的东西硬塞一个聚合）；② 聚合之间只引用对方的 **ID**（不持有对方对象）；③ 跨聚合变更用领域事件。

本项目对应：`Order`（聚合根）+ `OrderItem`（内部实体）+ 金额（值对象）是一个聚合；`Payment` 流水可作为独立聚合（或基础设施层的追加记录），由"支付成功"事件驱动 `Order` 与账务各自更新——这就是后面代码示例的骨架。

### 4.4 领域服务 Domain Service
当一段业务规则**不属于任何一个实体/值对象**（横跨多个实体）时，放进领域服务。判断标准：放进 Order 里别扭、放 Application Service 里又太业务，那就建 `DiscountCalculator`、`OrderAmountCalculator` 这类**无状态、纯业务**的类。

### 4.5 领域事件 Domain Event
记录"业务上已经发生的事实"，如 `OrderPaidEvent(orderId, paidAt)`。作用：
- 解耦：支付成功后要"发短信 + 加积分 + 更新销量"，发布一个事件，各监听者自己做；
- 可追溯：事件本身就是审计日志；
- 支撑跨聚合最终一致。

### 4.6 仓储 Repository（依赖倒置的关键落点）
- **领域层定义接口**（`OrderRepository`），只谈业务语言：`findById`、`save`；
- **基础设施层实现它**（MyBatis/JPA 实现类）；
- 效果：**领域代码完全不 import MyBatis/JPA/Spring Data**，换存储、写单元测试（用内存假实现）都容易。

```java
// 领域层（不依赖任何框架）
public interface OrderRepository {
    Order findById(OrderId id);
    void save(Order order);          // 实现方决定怎么落库
}
```
> 与 MVC 的区别：MVC 的 Mapper 是"技术接口"（`selectById(Long)` 直接操作表）；Repository 是"业务接口"（操作聚合，由实现方翻译成 SQL）。

### 4.7 应用服务 Application Service（你熟悉的 Service 瘦身后的角色）
- 一个用例一个方法（下单、支付、取消）；
- 职责：**拿仓储 → 调领域逻辑 → 保存**，外加开启事务、调用事件发布；
- **必须是"薄"的**：业务规则不在它里面。

---

## 5. 分层架构与依赖方向（画图理解）

```
          ┌──────────────────────────────────────────────┐
          │   接口层 Interfaces（Controller / DTO 转换）    │  ← 只有这里碰 HTTP/参数
          ├──────────────────────────────────────────────┤
          │   应用层 Application（AppService：用例编排/事务）│  ← 薄
          ├──────────────────────────────────────────────┤
          │   领域层 Domain（实体/值对象/聚合/领域服务/事件/  │  ← 最厚，规则的家
          │             Repository 接口）                  │
          ├──────────────────────────────────────────────┤
          │   基础设施层 Infrastructure（MyBatis/JPA 实现、 │
          │             外部网关、文件）                    │
          └──────────────────────────────────────────────┘
                    依赖方向：外层 → 内层（都指向 Domain）
                    领域层禁止依赖任何框架/数据库/外部系统
```

**对照你熟悉的 MVC，一张表看懂**：

| MVC/三层 | DDD | 变化 |
|---|---|---|
| Controller | 接口层 Interfaces | 职责不变：参数校验+DTO 转换，不做业务 |
| Service（一个类干所有事） | **拆成两个**：应用服务（编排/事务）+ 领域服务/实体方法（规则） | 业务逻辑从 Service 下沉 |
| Entity（表映射死壳） | 领域模型（充血：实体+值对象+聚合） | 从"数据壳"变"行为体" |
| Mapper/DAO（表操作） | 仓储接口（领域定义）+ 基础设施实现 | 依赖倒置，领域不再依赖 ORM |
| （无） | 领域事件 / 防腐层 | 跨聚合/跨上下文解耦 |

**依赖倒置（SOLID 的 D）是本架构的命门**：领域层声明 `OrderRepository` 接口，MyBatis 实现类在基础设施层 `implements` 它——方向是"实现找接口"，而不是"接口找实现"。

---

## 6. 代码对比：本项目 trade 模块，贫血版 vs DDD 版

用我们自己的沙箱支付场景（docs/01 用户故事 U5/U6），看同一业务两种写法。

### 6.1 贫血版（类似现在 server 里的实现思路，简化展示）

```java
@Service
public class OrderService {
    public void pay(Long orderId, String simulateResult) {
        Orders order = orderMapper.selectById(orderId);      // 直接摸表
        Payment payment = paymentMapper.selectByOrderId(orderId);
        if (order.getStatus() == 0 && "success".equals(simulateResult)) {
            order.setStatus(1);                              // 魔法数字：状态靠记忆
            order.setPaidAt(LocalDateTime.now());
            orderMapper.updateById(order);
            payment.setStatus(1);
            payment.setTransactionId("MOCK-" + System.currentTimeMillis());
            paymentMapper.updateById(payment);
        } else if ("fail".equals(simulateResult)) {
            payment.setStatus(2);
            paymentMapper.updateById(payment);
        } else {
            throw new BizException("当前状态不可支付");        // 规则散落在 Service
        }
    }
}
```
问题回放：状态规则没人兜底（换个 Service 就能把已取消订单改已支付）；表操作顺序散落；"待支付才能支付"这条规则没有名字、没有家。

### 6.2 DDD 版（同一用例重画）

```java
// ---------- 领域层（纯 Java，不依赖 Spring/MyBatis） ----------

// 值对象：金额
public record Money(long amountFen) {
    public Money { if (amountFen < 0) throw new IllegalArgumentException("金额不能为负"); }
}

// 值对象：订单状态 —— 用枚举消灭魔法数字，状态机集中定义
public enum OrderStatus {
    PENDING_PAYMENT, PAID, CANCELLED;

    public boolean canPay()      { return this == PENDING_PAYMENT; }
    public boolean canCancel()   { return this == PENDING_PAYMENT; }
}

// 聚合根：Order（充血 —— 状态机长在实体里，外部无法绕过）
public class Order {
    private final OrderId id;
    private Money totalAmount;
    private OrderStatus status;
    private LocalDateTime paidAt;
    private final List<OrderItem> items;      // 内部实体（略）

    Order(OrderId id, Money total, List<OrderItem> items) { /* 构造即校验 */ }

    public OrderId id() { return id; }

    /** 业务动作：支付。规则在这里，任何入口都无法绕过 */
    public void pay(boolean gatewaySuccess) {
        if (!status.canPay()) throw new OrderStateException("只有待支付订单可支付");
        if (gatewaySuccess) {
            this.status = OrderStatus.PAID;
            this.paidAt = LocalDateTime.now();
            // registerEvent(new OrderPaidEvent(id(), paidAt));  // 领域事件（可选）
        } // 失败：状态不变，天然支持重试
    }

    public void cancel() {
        if (!status.canCancel()) throw new OrderStateException("已支付订单不可取消");
        this.status = OrderStatus.CANCELLED;
    }
}

// 仓储：领域层只定义接口
public interface OrderRepository {
    Order findById(OrderId id);
    void save(Order order);
}

// ---------- 应用层（薄，只做编排+事务） ----------
@Service
@Transactional
public class PayOrderAppService {
    private final OrderRepository orderRepository;
    public void pay(Long orderId, boolean simulateSuccess) {
        Order order = orderRepository.findById(OrderId.of(orderId));
        order.pay(simulateSuccess);                 // 状态机/规则在领域对象里
        orderRepository.save(order);                // 落库交给基础设施实现
    }
}

// ---------- 基础设施层 ----------
@Repository
public class MybatisOrderRepository implements OrderRepository {
    private final OrderMapper orderMapper;          // 原有的 Mapper 仍然可用！
    private final OrderItemMapper itemMapper;
    @Override public Order findById(OrderId id) { /* 查表→组装聚合 */ }
    @Override public void save(Order order) {       /* diff→更新表 */ }
}
```

### 6.3 两版对照结论

| 维度 | 贫血版 | DDD 版 |
|---|---|---|
| "待支付才能支付"规则 | 散落在 Service if 里 | 集中在你无法绕过的 `Order.pay()` |
| 状态含义 | `0/1/2` 魔法数字 | `OrderStatus` 枚举，能 `.canPay()` |
| 谁能改状态 | 任何 Service 都能 set | 只有聚合根方法能改，且带校验 |
| 金额 | long 裸奔 | `Money` 值对象自带非负校验 |
| 领域依赖 ORM | Entity 是表映射，处处 import | 领域层零框架依赖，仓储接口隔离 |
| 单测 | 要 mock Mapper+事务 | 内存假仓储即可，直接测 `Order.pay()` |

> 注意：**表 Entity（Orders/OrderItem）可以继续存在**，它们退化为"持久化对象/DO"，由基础设施层在 DO 与领域模型之间做翻译。完全 DDD 下领域模型 ≠ 表结构——这是它与 MVC 最深的认知差异。渐进改造时，可以先只做"枚举化+状态机进实体"，不必一步到位。

---

## 7. 适用边界：什么时候用、什么时候别用（重要）

DDD 是**给复杂业务用的工具**，不是银弹，更不是 KPI：

| 场景 | 建议 |
|---|---|
| 业务规则复杂、状态机多、会长期演进 | ✅ 值得 DDD（本项目 trade/forum 的规则部分） |
| 领域专家能深度参与、业务语言清晰 | ✅ 收益最大 |
| 纯 CRUD 管理后台（本项目 admin 的商品/板块管理） | ❌ 用 DDD 是浪费，保持 Controller+Service+Mapper 即可 |
| 简单展示/内容站 | ❌ |
| 团队没人懂、deadline 紧、业务本身就是简单增删改查 | ❌ 先别上 |

**判断信号**：当你的 Service 开始出现"第三个 if 分支""第四处同样的状态判断""超过 200 行"时，不是立刻套 DDD，而是**先局部抽取领域规则**——把 `OrderStatus` 枚举化、把状态机放进实体，这些"轻量 DDD"动作在任何架构里都安全。

---

## 8. 审阅 AI（codex 等）生成代码的把控清单

> 这是你学 DDD 的直接目的。AI 很擅长产出"看起来结构工整但规则乱放"的代码。拿到代码后，按下面顺序过一遍。

### 8.1 五步审查 SOP（按优先级）

1. **看依赖方向**：domain/模型类是否 `import` 了 Spring/MyBatis/axios/ORM？→ 领域被技术绑架，不合格。
2. **找业务规则的"家"**：搜 `if (xxx.getStatus() ==`、`setStatus(`、魔法数字/字符串比较——它们应该出现在**领域对象的业务方法**里，而不是 Controller、工具类、DTO。
3. **查聚合/事务边界**：一个 `@Transactional` 方法里是否横跨多个聚合根还硬塞一个事务？跨聚合的连锁操作是否用了事件/最终一致（单体里适度放宽，但要知道边界）？
4. **看仓储抽象**：业务代码是面向 `OrderRepository` 接口编程，还是直接 `orderMapper` 满天飞？
5. **看状态与金额**：是否用枚举/值对象表达状态与金额，而不是裸 `int/long` + 注释？

### 8.2 红灯清单（看到就该打回）

- ❌ Service 超过 ~200 行且全是 if/else 状态流转 → 规则应下沉
- ❌ 同一个状态判断在 2 个以上方法重复 → 状态机没被建模
- ❌ Entity 类只有 getter/setter（贫血壳）且业务明明复杂 → 充血化
- ❌ Controller 里出现业务判断（非参数校验）→ 上移
- ❌ 领域对象直接暴露内部集合可被外部修改（`getItems().add(...)`）→ 破坏聚合封装
- ❌ `new Order()` 后到处 `setStatus` 保存 → 没有聚合根入口
- ❌ domain 依赖了具体 Mapper/第三方 SDK → 依赖倒置失败
- ❌ 跨模块直接改别人表（`userMapper` 出现在 trade 模块）→ 上下文边界破裂

### 8.3 绿灯信号（好代码长这样）

- 业务动词以**实体方法**出现：`order.pay()`、`post.approve()`、`cart.addItem(sku, 2)`
- 状态是枚举、金额/区间是值对象，非法值在构造时就被拒绝
- domain 包零框架依赖，仓储只有接口
- 用例类小而清晰：`取数据 → 调领域 → 保存`，注释写"为什么"不写"是什么"

### 8.4 如何给 codex 写约束性提示词（片段）

```
重构这段支付逻辑为领域驱动风格：
1. 为订单状态建 OrderStatus 枚举（含 canPay()/canCancel() 等状态机判断）；
2. 把状态流转逻辑放进 Order 聚合根的业务方法 pay()/cancel()，禁止任何类直接 setStatus；
3. 金额使用 Money 值对象（不可变、非负校验）；
4. 业务层只依赖 OrderRepository 接口（定义在领域层），不得 import MyBatis；
5. 不要引入 DDD 框架（如 COLA/Axon），保持 Spring Boot 轻量分层。
```
约束越具体（边界/命名/禁项），AI 越不容易发挥"自由发挥"。

---

## 9. 渐进式落地路线（结合 robotdemo 现状）

> 我们项目当前 = **模块化单体 + 贫血模型**（docs/00 的分包方案）。这已经是向 DDD 迈出的第一步，不必推翻重来。推荐按阶段走，每阶段都有可验证产出：

| 阶段 | 动作 | 可验证产出 | 成本 |
|---|---|---|---|
| 0（现状） | module 按业务域分包（user/product/trade/forum/admin） | 依赖只允许 admin→各域，域间不互改表 | 已做 ✅ |
| 1 | 把魔法数字**枚举化**：OrderStatus/PostStatus/ProductStatus；金额语义化 | 代码里不再有裸 `status==1` | 低，立刻可做 |
| 2 | 选 1 个高价值子域（建议 trade）做**聚合建模**：Order 聚合根充血化 + 状态机进实体 | `Order.pay()/cancel()` 可单测，无需 mock 表 | 中 |
| 3 | 引入 **Repository 接口**隔离 MyBatis（仅 trade/forum 关键路径） | domain 包无框架 import | 中 |
| 4 | 领域事件串联跨聚合动作（支付成功→更新销量/发通知） | 事件表/发布器可见 | 中高 |
| 5 | 若拆服务/对接外部系统，再补**防腐层**与战略梳理 | 每个上下文有明确 ACL 边界 | 高，按需 |

对 codex 生成代码的把控也是一样：**先在"阶段 1-2"的约束下让它产出**（§8.4 提示词），评审通过再放开范围——比一次让它"用 DDD 重写整个项目"可控得多。

---

## 10. 术语速查表

| 术语 | 一句话 | MVC 对应物 | 本项目示例 |
|---|---|---|---|
| 通用语言 | 代码里的词要能跟业务对话 | （无） | `OrderStatus.PENDING_PAYMENT` 而非 `status=0` |
| 限界上下文 | 一个业务边界一个模型 | module 分包雏形 | module/trade 内部自治 |
| 子域 | 业务按重要度分层 | （无） | 交易链路=核心域，审核=支撑域 |
| 防腐层 ACL | 边界上的翻译层，隔离外部模型 | Service 里手写的对接代码 | `PaymentGateway` 抽象 |
| 实体 | 有 id、有生命周期的对象 | 表 Entity | Order/User/Post |
| 值对象 | 无 id、不可变、值相等 | （常被裸类型替代） | Money、OrderStatus、Address |
| 聚合/聚合根 | 一致性边界 + 唯一入口 | Service 里的"一串表操作" | Order 含 OrderItem |
| 领域服务 | 不属于单个实体的规则 | Service 里的计算段 | 订单金额计算器 |
| 领域事件 | 已发生事实，驱动解耦 | 方法直调 | OrderPaidEvent |
| 仓储 | 领域接口 + 基础设施实现 | Mapper | OrderRepository ← MybatisOrderRepository |
| 应用服务 | 用例编排/事务，薄 | Service | PayOrderAppService |
| 充血模型 | 规则住在实体里 | 贫血 Entity | `Order.pay()` |

---

## 11. 推荐学习资源

**书（按顺序）**
1. 《实现领域驱动设计》Vaughn Vernon（"红书"）——**实践优先，最适合工程师入门**，重点读聚合、仓储、限界上下文三章
2. 《领域驱动设计》Eric Evans（"蓝书"，原典）——理论源头，有一定经验后再精读
3. 中文实践：《解构领域驱动设计》（张逸）——面向国内实战场景

**在线**
- 极客时间《DDD 实战课》（欧创新）——分层 + 代码落地讲得细
- Martin Fowler 博客《AnemicDomainModel》（贫血模型批判原文）
- GitHub 搜 `ddd example java spring` / `ddd sample`——看他人项目里的 package 结构（domain 放哪、仓储怎么实现）

**劝退提醒**
- 别一上来上 DDD 框架（COLA、Axon、jdon）：框架约束反而让你学不到本质，Spring Boot + 手写分层足以表达 90% 的战术 DDD
- 别把 DDD 当"项目架构 KPI"：它是给"复杂业务"的建模语言，CRUD 里硬套会收获一堆没人维护的抽象

---

*文档完 —— 建议下一步：挑 trade 模块的支付用例，按 §6.2 手写一遍 DDD 版，再对照 §8 清单审一遍 codex 生成的代码，感受会完全不同。*
