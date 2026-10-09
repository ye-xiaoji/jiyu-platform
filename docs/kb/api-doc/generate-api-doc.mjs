// 生成「API 文档」页面内容（借鉴参照稿：公共约定 → 业务分节 → 每端点字段级契约）
import fs from 'node:fs';

const D = 'C:/Users/a123/AppData/Local/Temp/jiyu-kb2/';
const inv = JSON.parse(fs.readFileSync(D + 'api-inventory.json', 'utf8'));
const { endpoints, records, enums } = inv;
const esc = (s) => String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
const code = (s) => `<code>${esc(s)}</code>`;

// ---- 一句话说明（按 方法 + 路径） ----
const DESC = {
  'POST /api/auth/register': '注册账号（建待验证用户并发验证码）',
  'POST /api/auth/send-verification-code': '重新发送邮箱验证码',
  'POST /api/auth/verify-email': '校验邮箱验证码并激活账号',
  'POST /api/auth/password-reset/send-code': '忘记密码：发送重置验证码',
  'POST /api/auth/password-reset/confirm': '忘记密码：校验验证码并重置密码',
  'POST /api/auth/login': '登录并签发双令牌',
  'POST /api/auth/refresh': '刷新令牌（轮换：旧令牌即刻失效）',
  'POST /api/auth/logout': '登出（吊销刷新令牌）',
  'GET /api/auth/me': '读取当前登录用户（含强制改密标记）',
  'GET /api/me/profile': '我的资料',
  'PATCH /api/me/profile': '修改我的资料',
  'POST /api/me/password': '修改密码（改后吊销全部刷新令牌）',
  'POST /api/me/email/send-code': '换绑邮箱：向新邮箱发送验证码',
  'PATCH /api/me/email': '换绑邮箱：校验验证码并完成换绑',
  'GET /api/me/posts': '我的动态',
  'GET /api/me/articles': '我的文章',
  'GET /api/me/favorites': '我的收藏',
  'GET /api/me/stats': '我的统计（收藏数、获赞数等）',
  'GET /api/me/purchase-intents': '我的购买意向',
  'GET /api/me/comments': '我的评论（目标被删也保留行）',
  'GET /api/products': '分页查询上架商品',
  'GET /api/products/{id}': '商品详情（含 SKU 与库存档位）',
  'GET /api/categories': '商品分类列表',
  'GET /api/cart': '读取购物车（价格与状态实时计算）',
  'POST /api/cart/items': '加入购物车（同 SKU 合并数量）',
  'PATCH /api/cart/items/{id}': '修改购物车条目数量',
  'DELETE /api/cart/items/{id}': '删除购物车条目（幂等）',
  'DELETE /api/cart': '清空购物车',
  'POST /api/orders': '创建订单（幂等键 + 库存扣减 + 快照）',
  'GET /api/orders': '我的订单分页',
  'GET /api/orders/{id}': '我的订单详情（下单快照）',
  'POST /api/orders/{id}/pay': '沙箱支付（仅待支付可转移）',
  'POST /api/orders/{id}/cancel': '取消待支付订单（回补库存）',
  'POST /api/purchase-intents': '提交购买意向（同商品同类型复用待处理）',
  'POST /api/purchase-intents/{id}/cancel': '撤回意向（仅待处理可撤回）',
  'GET /api/posts': '动态广场分页（可匿名）',
  'GET /api/posts/{id}': '动态详情',
  'POST /api/posts': '发布动态',
  'PUT /api/posts/{id}': '编辑本人动态',
  'DELETE /api/posts/{id}': '删除本人动态（连带评论）',
  'PATCH /api/posts/{id}/help-status': '切换求助状态（仅作者）',
  'GET /api/articles': '文章列表（可按分类）',
  'GET /api/articles/{id}': '文章详情',
  'POST /api/articles': '发布文章',
  'PUT /api/articles/{id}': '编辑本人文章',
  'DELETE /api/articles/{id}': '删除本人文章（连带评论）',
  'GET /api/comments': '评论分页（多态目标，可匿名）',
  'POST /api/comments': '发表评论或一级回复',
  'DELETE /api/comments/{id}': '删除本人评论（连带子回复）',
  'POST /api/likes/toggle': '点赞／取消点赞（切换语义）',
  'POST /api/favorites/toggle': '收藏／取消收藏（切换语义）',
  'POST /api/media': '上传媒体（图片或视频）',
  'GET /api/media/{id}': '读取媒体文件（公开）',
  'DELETE /api/media/{id}': '删除本人媒体（软删）',
  'GET /api/ai/status': 'AI 额度与状态',
  'POST /api/ai/sessions': '新建 AI 会话',
  'GET /api/ai/sessions': '我的 AI 会话列表',
  'GET /api/ai/sessions/{id}': 'AI 会话详情（含消息）',
  'POST /api/ai/sessions/{id}/messages': '发送消息（一次性返回）',
  'POST /api/ai/sessions/{id}/messages/stream': '发送消息（SSE 流式返回）',
  'DELETE /api/ai/sessions/{id}': '删除 AI 会话',
  'GET /api/admin/overview': '管理端概览统计',
  'GET /api/admin/users': '用户分页（后台视图）',
  'PATCH /api/admin/users/{id}/status': '启用／禁用用户',
  'GET /api/admin/products': '商品分页（后台视图，含下架）',
  'GET /api/admin/products/{id}': '商品详情（后台视图）',
  'PUT /api/admin/products/{id}': '更新商品（版本条件落库）',
  'PATCH /api/admin/products/{id}/recommendation': '切换推荐位',
  'GET /api/admin/products/{id}/skus': '商品 SKU 列表',
  'PUT /api/admin/products/{productId}/skus/{skuId}': '更新 SKU（版本条件落库）',
  'GET /api/admin/orders': '订单分页（可按状态筛选）',
  'GET /api/admin/orders/{id}': '订单详情（任意用户）',
  'POST /api/admin/orders/{id}/ship': '推进为已发货',
  'POST /api/admin/orders/{id}/complete': '推进为已完成',
  'GET /api/admin/content/posts': '动态管理分页（含隐藏）',
  'GET /api/admin/content/articles': '文章管理分页（含隐藏）',
  'GET /api/admin/content/comments': '评论管理分页（含隐藏）',
  'PATCH /api/admin/content/posts/{id}/visibility': '隐藏／恢复动态',
  'PATCH /api/admin/content/articles/{id}/visibility': '隐藏／恢复文章',
  'PATCH /api/admin/content/comments/{id}/visibility': '隐藏／恢复评论',
  'DELETE /api/admin/content/posts/{id}': '删除动态（连带评论）',
  'DELETE /api/admin/content/articles/{id}': '删除文章（连带评论）',
  'DELETE /api/admin/content/comments/{id}': '删除评论（连带子回复）',
  'GET /api/admin/purchase-intents': '意向分页（状态／类型／商品组合筛选）',
  'PATCH /api/admin/purchase-intents/{id}/status': '推进意向状态（只能正向一步）',
  'GET /api/admin/media': '媒体分页（后台视图）',
  'DELETE /api/admin/media/{id}': '删除任意媒体',
  'GET /api/admin/media/orphans/preview': '孤立媒体预览（不删）',
  'POST /api/admin/media/orphans/cleanup': '执行孤立媒体清理',
  'GET /api/admin/ai/stats': 'AI 调用统计（只看日志）',
  'GET /api/health': '健康检查（公开）',
};

// ---- 鉴权判定（按 SecurityConfig 的公开集合） ----
const PUBLIC_EXACT = ['/api/health', '/api/auth/register', '/api/auth/send-verification-code', '/api/auth/verify-email', '/api/auth/login', '/api/auth/refresh'];
const PUBLIC_PREFIX = ['/api/auth/password-reset/'];
const PUBLIC_GET = ['/api/categories', '/api/products/', '/api/posts/', '/api/articles/', '/api/comments/', '/api/media/'];
function authOf(e) {
  if (e.admin) return '需要 ADMIN 角色';
  if (PUBLIC_EXACT.includes(e.path)) return '公开';
  if (PUBLIC_PREFIX.some((p) => e.path.startsWith(p))) return '公开';
  if (e.verb === 'GET') {
    if (e.path === '/api/products' || e.path === '/api/categories') return '公开';
    const hit = PUBLIC_GET.some((p) => e.path === p || e.path === p.replace(/\/$/, '') || e.path.startsWith(p));
    if (hit && !['/api/me/', '/api/admin/'].some((x) => e.path.startsWith(x))) return '公开';
  }
  return '需要登录（Bearer access 令牌）';
}

// ---- 类型与约束渲染 ----
const jt = (t) => {
  const x = t.trim();
  if (/^(String)$/.test(x)) return 'string';
  if (/^(Long|long|Integer|int|BigDecimal|Double|double)$/.test(x)) return 'number';
  if (/^(Boolean|boolean)$/.test(x)) return 'boolean';
  if (/^(Instant|LocalDateTime|LocalDate)$/.test(x)) return 'string(date-time)';
  const arr = x.match(/^(?:List|Set|Collection)<([\s\S]+)>$/);
  if (arr) return `array<${jt(arr[1])}>`;
  const leaf = x.split('.').pop();
  if (enums[leaf]) return `string（${enums[leaf].join(' / ')}）`;
  if (records[leaf]) return 'object';
  return x.toLowerCase();
};
const cons = (ann) => {
  const out = [];
  for (const a of ann) {
    if (/^NotBlank|^NotNull/.test(a)) out.push('必填');
    else if (/^Size/.test(a)) {
      const mi = a.match(/min\s*=\s*(\d+)/), ma = a.match(/max\s*=\s*(\d+)/);
      out.push(`长度 ${mi ? mi[1] : '0'}~${ma ? ma[1] : '不限'}`);
    } else if (/^Email/.test(a)) out.push('邮箱格式');
    else if (/^Pattern/.test(a)) {
      const rx = (a.match(/regexp\s*=\s*"([^"]*)"/) || [])[1] || '';
      if (rx && /^[A-Za-z0-9_|]+$/.test(rx) && rx.includes('|')) out.push('取值：' + rx.split('|').join(' / '));
      else out.push('格式校验');
    }
    else if (/^Max\(/.test(a)) out.push('≤' + ((a.match(/Max\(\s*(\d+)/) || [])[1] || ''));
    else if (/^Min\(/.test(a)) out.push('≥' + ((a.match(/Min\(\s*(\d+)/) || [])[1] || ''));
    else if (/^Positive/.test(a)) out.push('必须大于 0');
    else if (/^NotBlank$/.test(a)) out.push('必填');
  }
  return out.length ? '（' + [...new Set(out)].join('、') + '）' : '';
};
const fieldList = (typeName, depth = 0) => {
  const leaf = typeName.split('.').pop().trim();
  const rec = records[leaf];
  if (!rec) {
    if (enums[leaf]) return `<li>${code(leaf)}：string（${enums[leaf].join(' / ')}）</li>`;
    return `<li>${code(leaf)}：${esc(jt(typeName))}</li>`;
  }
  const inner = rec.map((f) => {
    const sub = f.type.match(/^(?:List|Set|Collection)<([\s\S]+)>$/);
    const inner2 = sub ? sub[1] : f.type;
    let note = '';
    if (depth < 1 && records[inner2.split('.').pop().trim()]) {
      note = `<ul>${fieldList(inner2, depth + 1)}</ul>`;
    }
    return `<li>${code(f.name)} ${esc(jt(f.type))} ${cons(f.ann)}</li>${note}`;
  }).join('');
  return inner;
};
const jsonExample = (typeName) => {
  const leaf = typeName.split('.').pop().trim();
  const rec = records[leaf];
  if (!rec) return null;
  const val = (t, n) => {
    const x = t.trim();
    if (/^(Integer|int|Long|long)$/.test(x)) return 1;
    if (/^(BigDecimal|Double|double)$/.test(x)) return 100;
    if (/^(Boolean|boolean)$/.test(x)) return true;
    const arr = x.match(/^(?:List|Set|Collection)<([\s\S]+)>$/);
    if (arr) return [];
    const e = x.split('.').pop();
    if (enums[e]) return enums[e][0];
    if (records[e]) return {};
    if (/password/i.test(n)) return 'StrongP@ss1';
    if (/^code$/i.test(n)) return '123456';
    if (/nickname/i.test(n)) return '新用户';
    if (/url$/i.test(n)) return 'https://...';
    if (/^(key|idempotencyKey|clientRequestId)$/i.test(n)) return 'demo-key-001';
    if (/email/i.test(n)) return 'user@example.com';
    if (/Token/i.test(n)) return '<token>';
    return 'string';
  };
  return '{\n' + rec.map((f) => `  "${f.name}": ${JSON.stringify(val(f.type, f.name))}`).join(',\n') + '\n}';
};

// ---- 分节 ----
const SECTIONS = [
  ['认证与账号', ['AuthController']],
  ['用户资料与个人中心', ['MeController']],
  ['商品目录', ['ProductController', 'CategoryController']],
  ['购物车', ['CartController']],
  ['订单', ['OrderController']],
  ['购买意向', ['PurchaseIntentController']],
  ['社区（动态 · 文章 · 评论）', ['CommunityController']],
  ['互动（点赞 · 收藏）', ['InteractionController']],
  ['媒体', ['MediaController']],
  ['AI 助手', ['AiController']],
  ['管理端', ['AdminOverviewController', 'AdminUserController', 'AdminProductController', 'AdminOrderController', 'AdminContentController', 'AdminPurchaseIntentController', 'AdminMediaController', 'AdminAiController', 'HealthController']],
];

const parts = ['<title>API 文档</title>'];
const P = (s) => parts.push(s);

P(`<h2 seq="auto">公共约定</h2><callout emoji="📐" background-color="light-blue" border-color="blue"><p>本文档由源码生成：路径、方法、鉴权与字段清单都取自各 <code>*Controller</code> 与 <code>*Dtos</code>，字段上的校验约束（必填／长度／格式）来自 Bean Validation 注解。<b>枚举字段直接列出全部取值</b>。</p></callout><ul>
<li>基础路径：${code('/api')}（当前版本没有版本前缀，全部为 <code>/api/...</code>）</li>
<li>内容类型：${code('application/json')}；上传媒体为 ${code('multipart/form-data')}；AI 流式回答为 ${code('text/event-stream')}</li>
<li>鉴权：公开接口无需鉴权；受保护接口需 ${code('Authorization: Bearer <access_token>')}；管理端接口需 ADMIN 角色</li>
<li>401 语义：${code('TOKEN_EXPIRED')}（前端静默刷新）、${code('TOKEN_INVALID')}（伪造或类型不符，前端跳登录）、${code('AUTH_REQUIRED')}（未带凭证）</li>
<li>403 语义：${code('FORBIDDEN')}（权限不足）与 ${code('PASSWORD_CHANGE_REQUIRED')}（首次登录未改密，只放行改密相关四条路径）</li>
<li>统一响应：${code('ApiResponse{code, message, data, timestamp}')}，成功为 ${code('code = "OK"')}；业务失败以业务码表达（错误码全集见「项目配置相关文件」的公共底座小节）</li>
<li>分页响应：${code('PageResult{items, page, size, total}')}；分页请求参数 ${code('page')}（从 1 开始，默认 1）与 ${code('size')}（默认 12，上限 50）</li>
<li>时间统一为 ISO-8601 字符串；<b>金额字段一律为整数分</b>（例如 <code>priceCents</code>）</li>
<li>幂等：下单使用 <code>idempotencyKey</code>；购物车删除、意向撤回等操作本身幂等</li>
</ul>`);

for (const [title, classes] of SECTIONS) {
  const list = endpoints.filter((e) => classes.includes(e.cls));
  if (!list.length) continue;
  P(`<h2 seq="auto">${title}</h2>`);
  for (const e of list) {
    const key = `${e.verb} ${e.path}`;
    const desc = DESC[key] || '(待补充说明)';
    P(`<h3 seq="auto">${desc}</h3><ul><li>方法：${code(e.verb)}</li><li>路径：${code(e.path)}</li><li>鉴权：${esc(authOf(e))}</li></ul>`);
    // 请求
    const req = e.reqTypes[0];
    if (req) {
      const leaf = req.t.split('.').pop();
      const isQuery = e.verb === 'GET' || /Query$/.test(leaf);
      P(`<ul><li>${isQuery ? '查询参数' : '请求体'}：${code(leaf)}<ul>${fieldList(req.t)}</ul></li></ul>`);
      const ex = jsonExample(req.t);
      if (ex) P(`<pre caption="${esc(leaf)} 请求示例" lang="JSON"><code>${esc(ex).split('\n').join('<br/>')}</code></pre>`);
    } else {
      const qm = e.path.includes('{') ? '路径参数见路径中的花括号；' : '';
      P(`<ul><li>请求体：无（${qm}查询参数以接口实现为准，分页统一用 <code>page</code> 与 <code>size</code>）</li></ul>`);
    }
    // 响应
    const r = e.respType;
    if (/^Void$/.test(r)) P(`<ul><li>响应：无数据体（只看 ${code('code')}）</li></ul>`);
    else {
      const pr = r.match(/^PageResult<([\s\S]+)>$/);
      if (pr) P(`<ul><li>响应：分页结构（见公共约定），${code('items')} 元素为：<ul>${fieldList(pr[1])}</ul></li></ul>`);
      else if (/^ResponseEntity|^Resource|^byte\[\]$/.test(r)) P(`<ul><li>响应：<b>二进制文件流</b>（<code>Content-Type</code> 取自文件的 MIME 类型；支持 Range 断点续传，见 <code>MediaController</code>）</li></ul>`);
    else P(`<ul><li>响应：<ul>${fieldList(r)}</ul></li></ul>`);
    }
  }
}

const out = parts.join('\n');
fs.writeFileSync(D + 'api-doc.xml', out);
const h3 = (out.match(/<h3 /g) || []).length;
console.log('api-doc.xml：长度', out.length, '| h1', (out.match(/<h1>/g) || []).length, '| h2', (out.match(/<h2 /g) || []).length, '| 端点(h3)', h3, '| 代码块', (out.match(/<pre /g) || []).length);
const undesc = endpoints.filter((e) => !DESC[`${e.verb} ${e.path}`]);
console.log('缺说明的端点:', undesc.map((e) => `${e.verb} ${e.path}`));
