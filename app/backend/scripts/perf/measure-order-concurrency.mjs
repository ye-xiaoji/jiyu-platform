import { execFileSync } from 'node:child_process';
import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { performance } from 'node:perf_hooks';
import { randomUUID } from 'node:crypto';

// 仅在自建的本机 jiyu_test 实例运行；输出不包含令牌、密码或请求正文。
const arg = (name, fallback) => process.argv.find(x => x.startsWith(`--${name}=`))?.slice(name.length + 3) ?? fallback;
const baseUrl = arg('base-url', 'http://127.0.0.1:18090');
const psqlPath = arg('psql-path', 'E:/PostgreSQL/18/bin/psql.exe');
const output = arg('output', '');
const mode = arg('mode', 'all');
const concurrency = Number(arg('concurrency', '32'));
const rounds = Number(arg('rounds', '3'));
const batches = Number(arg('batches', '3'));
const maxAttempts = 64;
const url = new URL(baseUrl);
if (!['127.0.0.1', 'localhost'].includes(url.hostname) || ['8084', '18084', ''].includes(url.port) || url.protocol !== 'http:') throw Error('Use a separately started localhost test instance on an isolated port.');
if (![concurrency, rounds, batches].every(x => Number.isInteger(x) && x > 0) || concurrency > 64 || !['all', 'api', 'concurrency'].includes(mode)) throw Error('Invalid measurement arguments.');
if (!process.env.DB_PASSWORD) throw Error('Inject DB_PASSWORD before running; do not pass it on the command line.');
const env = { ...process.env, PGDATABASE: 'jiyu_test', PGUSER: process.env.DB_USERNAME || 'postgres', PGPASSWORD: process.env.DB_PASSWORD };
const backend = resolve(dirname(fileURLToPath(import.meta.url)), '../..');
const reset = resolve(backend, 'scripts/reset-jiyu-test.sql');
const sql = text => execFileSync(psqlPath, ['-X', '--no-password', '-v', 'ON_ERROR_STOP=1', '-A', '-t', '-d', 'jiyu_test', '-c', text], { env, encoding: 'utf8', stdio: ['ignore', 'pipe', 'pipe'] }).trim();
if (sql('SELECT current_database()') !== 'jiyu_test') throw Error('Database safety check failed.');
const percentile = (values, p) => [...values].sort((a, b) => a - b)[Math.max(0, Math.ceil(values.length * p) - 1)];
const summary = samples => ({ samples: samples.length, p50Ms: percentile(samples.map(s => s.ms), .5), p95Ms: percentile(samples.map(s => s.ms), .95), maxMs: Math.max(...samples.map(s => s.ms)), codes: samples.reduce((a, s) => { const k = `${s.status}:${s.code}`; a[k] = (a[k] || 0) + 1; return a; }, {}) });
const result = { measuredAt: new Date().toISOString(), database: 'jiyu_test', baseUrl, mode, concurrency, rounds, batches, maxAttempts, api: [], scenarios: [], resetCompleted: false, failures: [] };
let token;
let userId;
const request = async (path, body, authenticated = true) => {
  const started = performance.now();
  const response = await fetch(baseUrl + path, { method: body === undefined ? 'GET' : 'POST', headers: { 'Content-Type': 'application/json', ...(authenticated && token ? { Authorization: `Bearer ${token}` } : {}) }, ...(body === undefined ? {} : { body: JSON.stringify(body) }), signal: AbortSignal.timeout(30000) });
  const json = await response.json();
  return { ms: performance.now() - started, status: response.status, code: json.code, data: json.data };
};
const requireOk = response => { if (response.status !== 200 || response.code !== 'OK') throw Error(`Unexpected API result ${response.status}:${response.code}`); return response.data; };
const createBody = (key, quantity = 1) => ({ source: 'BUY_NOW', skuId: 1, quantity, idempotencyKey: key, contactName: 'perf', contactEmail: 'perf@example.invalid' });
const create = async (key, quantity = 1) => requireOk(await request('/api/orders', createBody(key, quantity)));
const sleep = ms => new Promise(resolve => setTimeout(resolve, ms));
const check = (condition, label) => { if (!condition) { result.failures.push(label); throw Error(label); } };
const compact = response => ({ ms: response.ms, status: response.status, code: response.code, orderId: response.data?.id });
const state = () => JSON.parse(sql(`SELECT json_build_object('stock',(SELECT stock FROM product_sku WHERE id=1),'orders',(SELECT count(*) FROM orders WHERE user_id=${userId}),'pending',(SELECT count(*) FROM orders WHERE user_id=${userId} AND status='PENDING_PAYMENT'),'paid',(SELECT count(*) FROM orders WHERE user_id=${userId} AND status='PAID'),'cancelled',(SELECT count(*) FROM orders WHERE user_id=${userId} AND status='CANCELLED'),'deducted',(SELECT COALESCE(sum(oi.quantity),0) FROM order_item oi JOIN orders o ON o.id=oi.order_id WHERE o.user_id=${userId} AND o.status<>'CANCELLED'),'duplicateKeys',(SELECT count(*) FROM (SELECT client_request_id FROM orders WHERE user_id=${userId} GROUP BY client_request_id HAVING count(*)>1) d))`));
const fixture = stock => sql(`BEGIN; DELETE FROM order_item WHERE order_id IN (SELECT id FROM orders WHERE user_id=${userId}); DELETE FROM orders WHERE user_id=${userId}; DELETE FROM cart_item WHERE user_id=${userId}; UPDATE product_sku SET stock=${stock},version=0 WHERE id=1; COMMIT;`);
const concurrent = operation => Promise.all(Array.from({ length: concurrency }, (_, i) => operation(i)));
const uniqueCreates = async (prefix, samples) => concurrent(async i => {
  const key = `${prefix}-${i}`;
  const start = performance.now();
  for (let attempt = 0; attempt < maxAttempts; attempt++) {
    const response = await request('/api/orders', createBody(key));
    samples.push({ ...compact(response), attempt });
    if (response.code !== 'ORDER_STOCK_CONFLICT') return { ...compact(response), ms: performance.now() - start, attempts: attempt + 1 };
    // 乐观锁冲突是已有业务契约；保留所有冲突样本，并分别报告首次请求与有界重试结果。
    await sleep(5 * (attempt + 1) + i % 7);
  }
  return { ms: performance.now() - start, status: 0, code: 'RETRY_LIMIT', attempts: maxAttempts };
});

try {
  const suffix = randomUUID().replaceAll('-', '').slice(0, 10);
  const username = `perf26_${suffix}`;
  const password = `Measure26!${suffix}`;
  requireOk(await request('/api/auth/register', { username, email: `${username}@example.invalid`, password, nickname: 'perf26' }, false));
  userId = Number(sql(`UPDATE sys_user SET status='NORMAL',email_verified=TRUE WHERE username='${username}' RETURNING id;`).split('\n')[0]);
  check(Number.isSafeInteger(userId) && userId > 0, 'Fixture user ID');
  token = requireOk(await request('/api/auth/login', { identifier: username, password }, false)).accessToken;

  if (mode !== 'concurrency') {
    fixture(96);
    await create(`api-${suffix}-order1`);
    await create(`api-${suffix}-order2`);
    requireOk(await request('/api/cart/items', { skuId: 1, quantity: 1 }));
    for (const path of ['/api/products?page=1&size=12', '/api/products/1', '/api/orders?page=1&size=10', '/api/cart']) {
      const rows = [];
      for (let round = 1; round <= rounds; round++) {
        for (let i = 0; i < 100; i++) requireOk(await request(path));
        const samples = [];
        for (let i = 0; i < 50; i++) { const response = await request(path); requireOk(response); samples.push(compact(response)); }
        rows.push({ round, ...summary(samples), rawSamples: samples });
      }
      result.api.push({ path, warmupPerRound: 100, samplesPerRound: 50, roundResults: rows, median: { p50Ms: percentile(rows.map(r => r.p50Ms), .5), p95Ms: percentile(rows.map(r => r.p95Ms), .5), maxMs: percentile(rows.map(r => r.maxMs), .5) } });
    }
  }

  if (mode !== 'api') {
    for (let round = 1; round <= rounds; round++) for (let batch = 1; batch <= batches; batch++) {
      const prefix = `${suffix}-${round}-${batch}`;
      for (const scenario of ['idempotent-replay', 'distinct-create', 'oversell-create', 'same-cancel', 'same-pay', 'pay-cancel-race', 'parallel-cancel']) {
        const initialStock = scenario === 'oversell-create' ? 8 : Math.max(96, concurrency);
        fixture(initialStock);
        const requestSamples = [];
        let operations;
        if (scenario === 'idempotent-replay') {
          operations = await concurrent(async () => compact(await request('/api/orders', createBody(`${prefix}-same-key`, 2))));
          requestSamples.push(...operations);
        } else if (scenario === 'distinct-create' || scenario === 'oversell-create') {
          operations = await uniqueCreates(`${prefix}-${scenario}`, requestSamples);
        } else if (scenario === 'parallel-cancel') {
          const orders = [];
          for (let i = 0; i < concurrency; i++) orders.push(await create(`${prefix}-cancel-${i}`));
          operations = await concurrent(async i => compact(await request(`/api/orders/${orders[i].id}/cancel`, {})));
          requestSamples.push(...operations);
        } else {
          const order = await create(`${prefix}-${scenario}`, 2);
          operations = await concurrent(async i => compact(await request(`/api/orders/${order.id}/${scenario === 'same-cancel' || (scenario === 'pay-cancel-race' && i % 2) ? 'cancel' : 'pay'}`, scenario === 'same-cancel' || (scenario === 'pay-cancel-race' && i % 2) ? {} : { mockResult: 'SUCCESS' })));
          requestSamples.push(...operations);
        }
        const observed = state();
        const successful = operations.filter(x => x.status === 200 && x.code === 'OK');
        const firstAttempts = requestSamples.filter(x => x.attempt === undefined || x.attempt === 0);
        const invariants = { duplicateOrders: observed.duplicateKeys, oversoldUnits: Math.max(0, -observed.stock), stockMismatchUnits: Math.abs(initialStock - observed.stock - observed.deducted) };
        const measurement = { round, batch, scenario, concurrency, initialStock, successful: successful.length, failed: operations.length - successful.length, firstAttempts: summary(firstAttempts), attempts: summary(requestSamples), logicalOperations: summary(operations), observed, invariants, rawSamples: requestSamples };
        result.scenarios.push(measurement);
        check(Object.values(invariants).every(x => x === 0), `${scenario}: stock/duplicate invariant`);
        check(requestSamples.every(x => x.status === 200 && ['OK', 'ORDER_STOCK_CONFLICT', 'INSUFFICIENT_STOCK', 'ORDER_STATE_INVALID'].includes(x.code)), `${scenario}: unexpected errors`);
        if (scenario === 'idempotent-replay') check(successful.length === concurrency && observed.orders === 1 && observed.stock === initialStock - 2 && new Set(successful.map(x => x.orderId)).size === 1, 'Replay must return the same single order');
        if (scenario === 'distinct-create') check(successful.length === concurrency && observed.orders === concurrency && observed.stock === initialStock - concurrency, 'Unique keys must all complete after bounded conflict retries');
        if (scenario === 'oversell-create') check(successful.length === 8 && observed.orders === 8 && observed.stock === 0 && operations.every(x => ['OK', 'INSUFFICIENT_STOCK'].includes(x.code)), 'Limited stock must sell exactly eight units');
        if (scenario === 'same-cancel') check(successful.length === 1 && observed.cancelled === 1 && observed.stock === initialStock, 'Duplicate cancellation must restore stock once');
        if (scenario === 'same-pay') check(successful.length === 1 && observed.paid === 1 && observed.stock === initialStock - 2, 'Duplicate payment must transition once');
        if (scenario === 'pay-cancel-race') check(successful.length === 1 && observed.paid + observed.cancelled === 1 && observed.pending === 0, 'Payment/cancellation race must have one terminal transition');
        if (scenario === 'parallel-cancel') check(successful.length === concurrency && observed.cancelled === concurrency && observed.stock === initialStock, 'Parallel stock restoration must preserve all increments');
      }
    }
  }
} catch (error) {
  result.error = error.message;
  process.exitCode = 1;
} finally {
  // 重置脚本自身再次检查 current_database；无论测试成败都清除合成数据，不触碰 schema_history。
  try {
    execFileSync(psqlPath, ['-X', '--no-password', '-v', 'ON_ERROR_STOP=1', '-d', 'jiyu_test', '-f', reset], { env, stdio: ['ignore', 'pipe', 'pipe'] });
    result.resetCompleted = true;
  } catch { result.resetError = 'jiyu_test reset failed'; process.exitCode = 1; }
  const json = JSON.stringify(result, null, 2);
  if (output) { mkdirSync(dirname(resolve(output)), { recursive: true }); writeFileSync(output, json); }
  console.log(JSON.stringify({ output, resetCompleted: result.resetCompleted, api: result.api.map(x => ({ path: x.path, median: x.median })), scenarioMeasurements: result.scenarios.length, failures: result.failures, error: result.error }, null, 2));
}
