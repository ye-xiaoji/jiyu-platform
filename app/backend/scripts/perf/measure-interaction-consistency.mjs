import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import { randomUUID } from 'node:crypto';
import { performance } from 'node:perf_hooks';

// 只对自行启动的本机 jiyu_test 实例测量；不输出密码、JWT 或认证响应。
const arg = (name, fallback) => process.argv.find(x => x.startsWith(`--${name}=`))?.slice(name.length + 3) ?? fallback;
const base = arg('base-url', 'http://127.0.0.1:18092');
const output = arg('output', '');
const mode = arg('mode', 'all');
const targetTypes = arg('targets', 'POST,ARTICLE,PRODUCT').split(',');
if (!targetTypes.length || targetTypes.some(x => !['POST', 'ARTICLE', 'PRODUCT'].includes(x))) throw Error('Use POST, ARTICLE or PRODUCT targets.');
const concurrency = Number(arg('concurrency', '32'));
const rounds = Number(arg('rounds', '3'));
const batches = Number(arg('batches', '3'));
const psql = arg('psql-path', 'E:/PostgreSQL/18/bin/psql.exe');
const url = new URL(base);
if (url.protocol !== 'http:' || !['localhost', '127.0.0.1'].includes(url.hostname) || ['', '8084', '18084'].includes(url.port)) throw Error('Use an isolated localhost test instance.');
if (!['all', 'api', 'consistency'].includes(mode) || ![concurrency, rounds, batches].every(x => Number.isInteger(x) && x > 0) || concurrency > 64 || concurrency % 2) throw Error('Use positive rounds/batches and an even concurrency <=64.');
if (!process.env.DB_PASSWORD) throw Error('Inject DB_PASSWORD through the environment.');
const env = { ...process.env, PGUSER: process.env.DB_USERNAME || 'postgres', PGPASSWORD: process.env.DB_PASSWORD, PGCLIENTENCODING: 'UTF8' };
const backend = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const sql = text => execFileSync(psql, ['-X', '--no-password', '-v', 'ON_ERROR_STOP=1', '-A', '-t', '-d', 'jiyu_test', '-f', '-'], { env, input: text, encoding: 'utf8', maxBuffer: 16 * 1024 * 1024 }).trim();
if (sql('SELECT current_database()') !== 'jiyu_test') throw Error('Database safety check failed.');
const percentile = (values, p) => [...values].sort((a, b) => a - b)[Math.max(0, Math.ceil(values.length * p) - 1)];
const summarize = rows => ({ samples: rows.length, p50Ms: percentile(rows.map(x => x.ms), .5), p95Ms: percentile(rows.map(x => x.ms), .95), maxMs: Math.max(...rows.map(x => x.ms)), codes: rows.reduce((a, x) => { const key = `${x.status}:${x.code}`; a[key] = (a[key] || 0) + 1; return a; }, {}) });
const result = { measuredAt: new Date().toISOString(), database: 'jiyu_test', base, mode, concurrency, rounds, batches, api: [], scenarios: [], comments: [], failures: [], resetCompleted: false };
const check = (ok, name) => { if (!ok) result.failures.push(name); };
const request = async (route, body, token) => {
  const start = performance.now();
  const response = await fetch(base + route, { method: body === undefined ? 'GET' : 'POST', headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) }, ...(body === undefined ? {} : { body: JSON.stringify(body) }), signal: AbortSignal.timeout(30000) });
  const json = await response.json();
  return { ms: performance.now() - start, status: response.status, code: json.code, data: json.data };
};
const ok = response => { if (response.status !== 200 || response.code !== 'OK') throw Error(`API returned ${response.status}:${response.code}`); return response.data; };
const compact = x => ({ ms: x.ms, status: x.status, code: x.code, liked: x.data?.liked, favorited: x.data?.favorited });
const parallel = async operation => {
  const rows = await Promise.allSettled(Array.from({ length: concurrency }, (_, i) => operation(i)));
  const rejected = rows.find(x => x.status === 'rejected');
  if (rejected) throw rejected.reason; // 全部请求结束后才进入 finally 复位，避免清理与在途写入交叉。
  return rows.map(x => x.value);
};
const targets = [];
const users = [];
const targetTable = target => ({ POST: 'post', ARTICLE: 'article', PRODUCT: 'product' })[target.type];
const observed = target => JSON.parse(sql(`SELECT json_build_object('likeCount',${target.type === 'PRODUCT' ? '0' : 'like_count'},'favoriteCount',favorite_count,'likeRows',(SELECT count(*) FROM content_like WHERE target_type='${target.type}' AND target_id=${target.id}),'favoriteRows',(SELECT count(*) FROM favorite WHERE target_type='${target.type}' AND target_id=${target.id}),'duplicateLikes',(SELECT count(*) FROM (SELECT user_id FROM content_like WHERE target_type='${target.type}' AND target_id=${target.id} GROUP BY user_id HAVING count(*)>1) d),'duplicateFavorites',(SELECT count(*) FROM (SELECT user_id FROM favorite WHERE target_type='${target.type}' AND target_id=${target.id} GROUP BY user_id HAVING count(*)>1) d)) FROM ${targetTable(target)} WHERE id=${target.id}`));
const clear = target => sql(`BEGIN; DELETE FROM content_like WHERE target_type='${target.type}' AND target_id=${target.id}; DELETE FROM favorite WHERE target_type='${target.type}' AND target_id=${target.id}; UPDATE ${targetTable(target)} SET ${target.type === 'PRODUCT' ? '' : 'like_count=0,'}favorite_count=0 WHERE id=${target.id}; COMMIT;`);
const toggle = (kind, target, user) => request(`/api/${kind}/toggle`, { targetType: target.type, targetId: target.id }, user.token);
try {
  const suffix = randomUUID().replaceAll('-', '').slice(0, 10);
  for (let i = 0; i < (mode === 'api' ? 1 : concurrency); i++) {
    const username = `perf27_${suffix}_${i}`, password = `Measure27!${suffix}`;
    ok(await request('/api/auth/register', { username, email: `${username}@example.invalid`, password, nickname: `perf27-${i}` }));
    const id = Number(sql(`UPDATE sys_user SET status='NORMAL',email_verified=TRUE WHERE username='${username}' RETURNING id`).split('\n')[0]);
    const token = ok(await request('/api/auth/login', { identifier: username, password })).accessToken;
    users.push({ id, token });
  }
  const post = ok(await request('/api/posts', { type: 'DEVLOG', text: 'perf27 可见动态', images: [] }, users[0].token));
  const article = ok(await request('/api/articles', { category: 'SOFTWARE', title: 'perf27 技术文章', summary: 'perf27 summary', content: 'perf27 article body' }, users[0].token));
  targets.push({ type: 'POST', id: post.id }, { type: 'ARTICLE', id: article.id });
  const productId = Number(sql("SELECT id FROM product WHERE status='ON_SALE' ORDER BY id LIMIT 1"));
  if (!Number.isSafeInteger(productId) || productId <= 0) throw Error('Missing seeded product fixture.');
  targets.push({ type: 'PRODUCT', id: productId });
  result.fixture = { postId: post.id, articleId: article.id, productId, userIds: users.map(x => x.id) };
  if (mode === 'all' || mode === 'api') {
    const routes = ['latest', 'hot', 'recommended'].map(sort => `/api/posts?page=1&size=12&sort=${sort}`).concat([`/api/posts/${post.id}`, '/api/articles?page=1&size=12', `/api/articles/${article.id}`]);
    for (const route of routes) {
      const roundResults = [];
      for (let round = 1; round <= rounds; round++) {
        for (let i = 0; i < 100; i++) ok(await request(route, undefined, users[0].token));
        const samples = [];
        for (let i = 0; i < 50; i++) { const response = await request(route, undefined, users[0].token); ok(response); samples.push(compact(response)); }
        roundResults.push({ round, ...summarize(samples), rawSamples: samples });
      }
      result.api.push({ route, warmupPerRound: 100, samplesPerRound: 50, roundResults, median: Object.fromEntries(['p50Ms', 'p95Ms', 'maxMs'].map(key => [key, percentile(roundResults.map(x => x[key]), .5)])) });
    }
  }
  if (mode === 'all' || mode === 'consistency') {
    for (let round = 1; round <= rounds; round++) for (let batch = 1; batch <= batches; batch++) for (const target of targets.filter(x => targetTypes.includes(x.type))) {
      const scenarios = target.type === 'PRODUCT' ? ['multi-user-favorite', 'same-user-burst-favorite'] : ['multi-user-like', 'same-user-burst-like', 'mixed-like-cancel', 'multi-user-favorite', 'same-user-burst-favorite'];
      for (const scenario of scenarios) {
        clear(target);
        const kind = scenario.includes('favorite') ? 'favorites' : 'likes';
        if (scenario === 'mixed-like-cancel') for (const user of users.slice(0, concurrency / 2)) ok(await toggle(kind, target, user));
        const samples = await parallel(async i => compact(await toggle(kind, target, scenario.startsWith('same-user') ? users[0] : users[i])));
        const state = observed(target), success = samples.filter(x => x.status === 200 && x.code === 'OK').length;
        const diff = { like: state.likeCount - state.likeRows, favorite: state.favoriteCount - state.favoriteRows };
        const expected = scenario.startsWith('same-user') ? 0 : scenario === 'mixed-like-cancel' ? concurrency / 2 : concurrency;
        const finalRows = kind === 'likes' ? state.likeRows : state.favoriteRows;
        const parityMismatch = finalRows !== expected;
        const item = { round, batch, target, scenario, expected, success, failed: concurrency - success, ...summarize(samples), state, diff, parityMismatch, rawSamples: samples };
        result.scenarios.push(item);
        check(success === concurrency, `${scenario} ${target.type}: request errors`);
        check(diff.like === 0 && diff.favorite === 0 && !state.duplicateLikes && !state.duplicateFavorites, `${scenario} ${target.type}: counter/row mismatch`);
        // toggle 每次切换，偶数次成功操作应回到初态；不是把重放当作“设置为已点赞”。
        check(!parityMismatch, `${scenario} ${target.type}: lost state transition`);
      }
    }
    for (const target of targets.filter(x => x.type !== 'PRODUCT' && targetTypes.includes(x.type))) {
      sql(`DELETE FROM comment WHERE target_type='${target.type}' AND target_id=${target.id}`);
      const visible = [];
      for (let i = 0; i < 3; i++) visible.push(ok(await request('/api/comments', { targetType: target.type, targetId: target.id, content: `perf27 visible ${i}` }, users[0].token)).id);
      const hiddenParent = ok(await request('/api/comments', { targetType: target.type, targetId: target.id, content: 'perf27 hidden parent' }, users[0].token));
      const reply = ok(await request('/api/comments', { targetType: target.type, targetId: target.id, parentId: hiddenParent.id, content: 'perf27 excluded reply' }, users[0].token));
      const hidden = ok(await request('/api/comments', { targetType: target.type, targetId: target.id, content: 'perf27 hidden standalone' }, users[0].token));
      sql(`UPDATE comment SET visibility_status='HIDDEN' WHERE id IN (${hiddenParent.id},${hidden.id})`);
      for (let round = 1; round <= rounds; round++) {
        const rows = [];
        for (let page = 1; page <= 2; page++) { const response = await request(`/api/comments?targetType=${target.type}&targetId=${target.id}&page=${page}&size=2`, undefined, users[0].token); rows.push({ ms: response.ms, data: ok(response) }); }
        const ids = rows.flatMap(x => x.data.items.map(x => x.id));
        const valid = JSON.stringify(ids) === JSON.stringify(visible) && rows.every(x => x.data.total === 3);
        result.comments.push({ target, round, hiddenIds: [hiddenParent.id, hidden.id], excludedReplyId: reply.id, expectedIds: visible, actualIds: ids, totals: rows.map(x => x.data.total), valid, p50Ms: percentile(rows.map(x => x.ms), .5), p95Ms: percentile(rows.map(x => x.ms), .95) });
        check(valid, `${target.type}: hidden comment filtering/order/count`);
      }
    }
  }
} catch (e) { result.error = e.message; process.exitCode = 1; }
finally {
  try { execFileSync(psql, ['-X', '--no-password', '-v', 'ON_ERROR_STOP=1', '-d', 'jiyu_test', '-f', path.join(backend, 'scripts/reset-jiyu-test.sql')], { env, stdio: ['ignore', 'pipe', 'pipe'] }); result.resetCompleted = true; }
  catch { result.resetError = 'jiyu_test reset failed'; process.exitCode = 1; }
  if (result.failures.length) process.exitCode = 1;
  if (output) { fs.mkdirSync(path.dirname(path.resolve(output)), { recursive: true }); fs.writeFileSync(output, JSON.stringify(result, null, 2)); }
  console.log(JSON.stringify({ output, mode, apiGroups: result.api.length, scenarios: result.scenarios.length, comments: result.comments.length, failures: result.failures, error: result.error, resetCompleted: result.resetCompleted }, null, 2));
}
