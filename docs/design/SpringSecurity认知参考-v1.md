# Spring Security 认知参考 v1

> 来源：项目所有者在购物车轮 Review 时提出的疑问（"Controller 里直接注入 Authentication 是什么机制？和我以前用的 ThreadLocal 有什么区别？"），由评审整理成文。
> 定位：**认知/学习参考，非规范**。规范以 `rules/` 与各模块任务书为准。读完可对照本项目源码（见文末"结合本项目的读法"）加深理解。

## 一、一句话模型

Spring Security = **一条过滤器链 + 一个"当前用户上下文"（SecurityContext）**。
它的底层和你熟悉的 `ThreadLocal` 是同一个思路，但存储、生命周期、注入都由框架托管，你不再自己 `set/remove`。

## 二、当前用户到底存在哪

- 核心类：`SecurityContextHolder`，默认策略 `MODE_THREADLOCAL` → 内部就是一个 `ThreadLocal<SecurityContext>`。
- `SecurityContext` 里放 `Authentication`（登录认证对象）。我们项目里这个对象就是 `UsernamePasswordAuthenticationToken(subject=userId, authorities=[ROLE_xxx])`，由自定义 `JwtAuthenticationFilter` 解析 Bearer token 后放进去。
- 对比"手动 ThreadLocal 方案"（旧项目常见：Filter 里 `userThreadLocal.set(user)`，业务层静态取）：

| 维度 | 手动 ThreadLocal | Spring Security |
|---|---|---|
| 存储 | 自己定义 ThreadLocal | SecurityContextHolder（同为 ThreadLocal） |
| 设置 | 自己在 Filter 里 set | 框架在过滤器链中设置 |
| 清理 | 容易忘 → 线程池复用串号 | 框架请求结束自动清理 |
| 读取 | 业务层到处静态取（隐式依赖） | 集中：Controller 参数注入 / 方法级注解 |
| 测试 | 麻烦 | 测试可 `SecurityContextHolder.getContext().setAuthentication(...)` |
| 扩展 | 只有 userId | 认证+授权+角色+后续可换自定义主体 |

**关键结论**：不是"不用 ThreadLocal 了"，而是"ThreadLocal 的脏活累活交给框架，你只暴露类型化接口"。

## 三、Controller 里 `Authentication` 参数是谁塞进来的

这是 **Spring MVC + Spring Security 的协作特性**，不是普通方法传参：

1. 请求到达 `DispatcherServlet`，Spring MVC 根据 HandlerMethod 解析参数；
2. `spring-security-web` 提供的**参数解析器**识别到参数类型是 `Authentication`（或标 `@AuthenticationPrincipal` 的参数）；
3. 解析器从 `SecurityContextHolder` 取出当前 `Authentication` 注入；
4. Controller 拿到后只做一件事：`Long.valueOf(authentication.getName())` → userId，然后传给 service。

等价写法（更"声明式"，可选演进）：
```java
@GetMapping("/api/cart")
public ApiResponse<CartView> list(@AuthenticationPrincipal CustomPrincipal principal) { ... }
```
本项目当前用 `Authentication.getName()`（即 JWT subject = userId）已经够用；等需要传更多用户信息时再引入自定义 principal，不提前造。

## 四、一条请求的完整旅程（对照本项目）

```text
HTTP 请求
 └─ SecurityFilterChain（Spring Security 过滤器链，本项目无状态）
     ├─ (csrf 已禁用、cors 已配置)
     ├─ JwtAuthenticationFilter        ← 解析 Bearer；成功 → 放入 SecurityContextHolder；
     │                                 失败 → 只在 request 记 authErrorCode，交给后面出口处理
     ├─ ExceptionTranslationFilter     ← 把"未认证/无权限"翻译成 401/403 出口
     └─ AuthorizationFilter            ← 执行 authorizeHttpRequests 的放行/需认证规则
 └─ DispatcherServlet → Controller     ← 参数解析器注入 Authentication（见 §三）
     ├─ @PreAuthorize（方法级）          ← 授权异常走 GlobalExceptionHandler → 403（项目内已实现）
     └─ Service / Mapper
响应出口：未认证/令牌无效 → RestAuthenticationEntryPoint(401 JSON)
         无权限            → RestAccessDeniedHandler 或 GlobalExceptionHandler（403 JSON）
```

要点：
- 401/403 的 JSON 统一是**过滤器/异常处理器出口**的输出（`ApiResponse` 语义：鉴权失败走 HTTP 401/403；业务失败走 HTTP 200+code）。
- 你以前"手写 Filter + 每个接口自己判 token"做的事，框架把"解析→存储→注入→出口"全流程规范化了。

## 五、为什么业务层不要直接读 SecurityContextHolder

`CartService` 的 userId 全部来自 Controller 参数——这是**有意设计**：
- 业务层不藏隐式全局态，方法签名自解释（`list(userId)`）；
- 单测直接传 userId，无需伪造 SecurityContext；
- 未来换认证方式（Session/其他）只动入口，不动业务。

判据：**只允许 Web 入口层接触 SecurityContext；进入 service 前完成"认证对象 → 业务参数"转换**。

## 六、常见坑与边界（写代码前必看）

1. **不要自己 set/clear SecurityContextHolder**：框架管；若在测试里 set，记得测试后清，避免污染同线程其他用例。
2. **异步不自动传递**：`parallelStream`、`@Async`、新线程里 SecurityContext 不会跟着走（ThreadLocal 特性）。本项目暂无此场景；将来若出现，用显式传参而不是依赖上下文。
3. **过滤器顺序敏感**：`JwtAuthenticationFilter` 必须加在需要读取认证的授权过滤之前；本项目通过 `addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)` 保证。
4. **放行 ≠ 无认证**：permitAll 的公开接口若带了无效 token，过滤器仍会解析失败但不会拒绝（公开路径不要求认证）——本项目 `request.setAttribute("authErrorCode", ...)` 的手法正是把"解析失败"延迟到真正需要认证的路径上才报 401。
5. **401 vs 200 语义**（本项目约定）：过滤链产生的鉴权失败 = HTTP 401/403；Controller 内业务失败 = HTTP 200 + `ApiResponse.code`。二者不要混，前端拦截器分别处理。
6. **@PreAuthorize 与 URL 规则是两条授权路径**，异常出口不同但都收敛到统一 JSON（详见 §四）。

## 七、结合本项目的读法（按序）

1. `common/security/SecurityConfig.java`：无状态链、放行清单、CORS、方法级安全开关——先看它知道"有哪些关卡"；
2. `common/security/JwtAuthenticationFilter.java`：Bearer 解析 + 放入 SecurityContext（§二/§四 的"设置"环节）；
3. `common/security/RestAuthenticationEntryPoint.java`、`RestAccessDeniedHandler.java` + `common/web/GlobalExceptionHandler.java`：401/403 统一出口；
4. `auth/web/AuthController.java` 的 `/me`、`cart/web/CartController.java`：Controller 参数注入的实际用法（§三）；
5. `auth/application/AuthService` 与 `user` 模块：登录时签发 token、`/me` 查库刷新状态的业务侧。

## 八、一句话记忆

> Spring Security 把"当前用户"放进了框架托管的 ThreadLocal（SecurityContextHolder），
> 过滤器负责放、Spring MVC 负责注入 Controller 参数、异常出口负责 401/403，
> 你只需要在入口把 `Authentication` 翻译成业务参数（userId），然后忘掉 ThreadLocal。
