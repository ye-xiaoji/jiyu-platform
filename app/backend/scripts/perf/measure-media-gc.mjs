import fs from 'node:fs';
import path from 'node:path';
import { execFileSync, spawn } from 'node:child_process';
import { randomUUID } from 'node:crypto';
import { fileURLToPath } from 'node:url';

// 仅测自行启动的 jiyu_test 实例；不输出口令/token；物理清理只限本轮上传的 TEMP 夹具。
const arg = (name, fallback) => process.argv.find(x => x.startsWith(`--${name}=`))?.slice(name.length + 3) ?? fallback;
const base = arg('base-url', 'http://127.0.0.1:18093');
const output = arg('output', '');
const mediaRoot = path.resolve(arg('media-root', path.join(process.env.TEMP, 'jiyu28', 'media')));
const logFile = arg('sql-log', '');
const psql = arg('psql-path', 'E:/PostgreSQL/18/bin/psql.exe');
const url = new URL(base);
if (url.protocol !== 'http:' || !['localhost', '127.0.0.1'].includes(url.hostname) || ['', '8084', '18080', '18084', '18085', '18086', '18087', '18090', '18091', '18092'].includes(url.port)) throw Error('Use an isolated localhost instance on an unused port.');
const permittedRoot = path.resolve(process.env.TEMP, 'jiyu28');
const relativeRoot = path.relative(permittedRoot, mediaRoot);
if (!relativeRoot || relativeRoot.startsWith('..') || path.isAbsolute(relativeRoot)) throw Error('Media root must be inside TEMP/jiyu28.');
if (!process.env.DB_PASSWORD) throw Error('Inject DB_PASSWORD through the environment.');
const env = { ...process.env, PGUSER: process.env.DB_USERNAME || 'postgres', PGPASSWORD: process.env.DB_PASSWORD, PGCLIENTENCODING: 'UTF8' };
const args = ['-X', '--no-password', '-v', 'ON_ERROR_STOP=1', '-A', '-t', '-d', 'jiyu_test', '-f', '-'];
const sql = query => execFileSync(psql, args, { env, input: query, encoding: 'utf8', maxBuffer: 16 * 1024 * 1024 }).trim();
if (sql('SELECT current_database()') !== 'jiyu_test') throw Error('Wrong database.');
const backend = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const result = { measuredAt: new Date().toISOString(), database: 'jiyu_test', base, mediaRoot, fixtures: [], listing: [], regular: {}, race: {}, findings: [], failures: [], resetCompleted: false, ownedFilesCleaned: false };
const ownedFiles = new Set();
const sleep = ms => new Promise(resolve => setTimeout(resolve, ms));
const wait = async (predicate, label) => { for (let i = 0; i < 100; i++) { if (await predicate()) return; await sleep(100); } throw Error('Timeout: ' + label); };
const request = async (method, route, body, token) => {
  const response = await fetch(base + route, { method, headers: { ...(body instanceof FormData ? {} : { 'Content-Type': 'application/json' }), ...(token ? { Authorization: 'Bearer ' + token } : {}) }, ...(body === undefined ? {} : { body: body instanceof FormData ? body : JSON.stringify(body) }), signal: AbortSignal.timeout(30000) });
  const json = response.headers.get('content-type')?.includes('application/json') ? await response.json() : { code: 'BINARY', data: { bytes: (await response.arrayBuffer()).byteLength } };
  return { status: response.status, code: json.code, data: json.data };
};
const ok = response => { if (response.status !== 200 || response.code !== 'OK') throw Error('Fixture API returned ' + response.status + ':' + response.code); return response.data; };
const assert = (valid, label) => { if (!valid) { result.failures.push(label); throw Error(label); } };
const filePath = storageKey => {
  const candidate = path.resolve(mediaRoot, storageKey), relative = path.relative(mediaRoot, candidate);
  if (!relative || relative.startsWith('..') || path.isAbsolute(relative)) throw Error('Unsafe storage path.');
  if (fs.existsSync(candidate) && path.relative(fs.realpathSync(mediaRoot), fs.realpathSync(candidate)).startsWith('..')) throw Error('Storage symlink escapes root.');
  return candidate;
};
const metadata = id => JSON.parse(sql(`SELECT json_build_object('id',id,'ownerId',owner_id,'storageKey',storage_key,'deleted',deleted_at IS NOT NULL) FROM media_file WHERE id=${id}`));
const state = fixture => { const row = metadata(fixture.id); return { ...row, fileExists: fs.existsSync(filePath(row.storageKey)), references: Number(sql(`SELECT count(*) FROM post WHERE images::text ~ ('/api/media/${fixture.id}([^0-9]|$)') OR video_url='/api/media/${fixture.id}'`)) + Number(sql(`SELECT count(*) FROM article WHERE cover_url='/api/media/${fixture.id}' OR content ~ ('/api/media/${fixture.id}([^0-9]|$)')`)) + Number(sql(`SELECT count(*) FROM sys_user WHERE avatar_url='/api/media/${fixture.id}'`)) }; };
let blocker, blockerExit, cleanupPending;
const release = async () => {
  if (!blocker) return;
  if (blocker.exitCode === null && !blocker.stdin.destroyed) blocker.stdin.end('COMMIT;\n');
  await blockerExit;
  blocker = undefined;
};
try {
  const suffix = randomUUID().replaceAll('-', '').slice(0, 10), username = 'gc28_' + suffix, password = 'Media28!' + suffix;
  ok(await request('POST', '/api/auth/register', { username, email: username + '@example.invalid', password }));
  const userId = Number(sql(`UPDATE sys_user SET status='NORMAL',email_verified=true WHERE username='${username}' RETURNING id`).split('\n')[0]);
  const user = ok(await request('POST', '/api/auth/login', { identifier: username, password }));
  assert(user.user.id === userId, 'Backend fixture must use jiyu_test.');
  const admin = ok(await request('POST', '/api/auth/login', { identifier: 'review_admin', password: 'NewReviewPass!2026' }));
  assert(admin.user.role === 'ADMIN' && !admin.user.mustChangePassword, 'Prepare non-forced administrator before measuring.');
  const upload = async label => {
    const form = new FormData();
    form.append('file', new Blob([Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=', 'base64')], { type: 'image/png' }), label + '.png');
    const view = ok(await request('POST', '/api/media', form, user.accessToken)), row = metadata(view.id);
    assert(row.ownerId === userId, 'Uploaded metadata must be in jiyu_test.');
    const fixture = { label, id: view.id, url: '/api/media/' + view.id, storageKey: row.storageKey };
    ownedFiles.add(filePath(row.storageKey));
    assert(fs.existsSync(filePath(row.storageKey)), 'Isolated backend MEDIA root does not match.');
    result.fixtures.push(fixture);
    return fixture;
  };
  const post = fixture => request('POST', '/api/posts', { type: 'DEVLOG', text: 'gc28 ' + fixture.label, images: [fixture.url] }, user.accessToken).then(ok);
  const fixtures = {};
  for (const label of ['referenced', 'orphan', 'multi-reference', 'deleted-content', 'preview-new-reference', 'recent-grace']) fixtures[label] = await upload(label);
  sql('UPDATE media_file SET created_at=CURRENT_TIMESTAMP-INTERVAL \'2 days\' WHERE id IN (' + Object.entries(fixtures).filter(([label]) => label !== 'recent-grace').map(([,x]) => x.id).join(',') + ')');
  await post(fixtures.referenced);
  await post(fixtures['multi-reference']);
  ok(await request('POST', '/api/articles', { category: 'SOFTWARE', title: 'gc28 multi reference', content: 'body', coverUrl: fixtures['multi-reference'].url }, user.accessToken));
  const removedPost = await post(fixtures['deleted-content']);
  ok(await request('DELETE', '/api/posts/' + removedPost.id, undefined, user.accessToken));
  for (const size of [1, 2, 6]) {
    const before = logFile ? fs.readFileSync(logFile, 'utf8').length : 0;
    const data = ok(await request('GET', '/api/admin/media?page=1&size=' + size, undefined, admin.accessToken));
    const trace = logFile ? fs.readFileSync(logFile, 'utf8').slice(before).split(/\r?\n/).filter(line => line.includes('==>  Preparing:')) : [];
    result.listing.push({ size, total: data.total, returned: data.items.length, sqlCount: logFile ? trace.length : null, sqlTrace: trace });
    assert(data.total === 6 && data.items.length === size, 'Media list fixture pagination mismatch.');
    if (logFile) assert(trace.length === 3, 'Media list SQL count must stay 3 across page sizes.');
  }
  result.regular.before = Object.values(fixtures).map(state);
  const preview = ok(await request('GET', '/api/admin/media/orphans/preview', undefined, admin.accessToken));
  result.regular.preview = preview;
  result.regular.expectedEligibleIds = ['orphan', 'deleted-content', 'preview-new-reference'].map(label => fixtures[label].id);
  assert(preview.count === 3, 'GC preview eligible orphan count mismatch.');
  await post(fixtures['preview-new-reference']);
  result.regular.afterReferencePreview = ok(await request('GET', '/api/admin/media/orphans/preview', undefined, admin.accessToken));
  assert(result.regular.afterReferencePreview.count === 2, 'Preview must observe newly committed reference.');
  result.regular.cleanup = ok(await request('POST', '/api/admin/media/orphans/cleanup', {}, admin.accessToken));
  result.regular.after = Object.values(fixtures).map(state);
  assert(result.regular.cleanup.count === 2, 'Regular cleanup count mismatch.');
  for (const fixture of Object.values(fixtures)) {
    const observed = state(fixture), deleted = ['orphan', 'deleted-content'].includes(fixture.label);
    assert(observed.deleted === deleted && observed.fileExists !== deleted, 'Physical/metadata state mismatch: ' + fixture.label);
  }
  result.regular.valid = true;

  // 将清理停在首个孤立文件的条件软删行锁，后一候选仍存在且可先提交新引用。
  // 只暂停本轮测试事务，不改变服务代码；以第二候选的实际删除验证陈旧候选列表竞态。
  const victim = await upload('during-cleanup-new-reference'), barrier = await upload('cleanup-barrier');
  sql(`UPDATE media_file SET created_at=CURRENT_TIMESTAMP-INTERVAL '3 days' WHERE id=${victim.id};UPDATE media_file SET created_at=CURRENT_TIMESTAMP-INTERVAL '2 days' WHERE id=${barrier.id}`);
  const applicationName = 'jiyu28_gc_' + suffix;
  blocker = spawn(psql, args, { env: { ...env, PGAPPNAME: applicationName }, windowsHide: true, stdio: ['pipe', 'pipe', 'pipe'] });
  let blockerError = '';
  blocker.stdout.resume();
  blocker.stderr.on('data', bytes => { blockerError += bytes.toString(); });
  blockerExit = new Promise((resolve, reject) => { blocker.once('error', reject); blocker.once('exit', code => code === 0 ? resolve() : reject(Error('GC blocker exited: ' + code + ':' + blockerError))); });
  blockerExit.catch(() => {});
  blocker.stdin.write(`BEGIN;SELECT id FROM media_file WHERE id=${barrier.id} FOR UPDATE;\n`);
  await wait(() => Number(sql(`SELECT count(*) FROM pg_stat_activity WHERE application_name='${applicationName}' AND state='idle in transaction'`)) === 1, 'Own fixture row lock');
  result.race.preview = ok(await request('GET', '/api/admin/media/orphans/preview', undefined, admin.accessToken));
  assert(result.race.preview.count === 2, 'Race fixture preview mismatch.');
  cleanupPending = request('POST', '/api/admin/media/orphans/cleanup', {}, admin.accessToken);
  cleanupPending.catch(() => {});
  await wait(() => Number(sql(`SELECT count(*) FROM pg_stat_activity a WHERE a.datname='jiyu_test' AND a.wait_event_type='Lock' AND EXISTS (SELECT 1 FROM pg_stat_activity b WHERE b.application_name='${applicationName}' AND b.pid=ANY(pg_blocking_pids(a.pid)))`)) === 1, 'Cleanup selected candidates and is blocked on conditional soft delete');
  result.race.barrierBeforeCommit = state(barrier);
  assert(result.race.barrierBeforeCommit.fileExists && !result.race.barrierBeforeCommit.deleted, 'Physical deletion must wait for soft-delete commit.');
  result.race.victimBeforeReference = state(victim);
  assert(result.race.victimBeforeReference.fileExists && !result.race.victimBeforeReference.deleted, 'Victim must still exist before its new reference.');
  const newPost = await post(victim);
  result.race.committedReferencePostId = newPost.id;
  result.race.victimAfterReferenceBeforeRelease = state(victim);
  assert(result.race.victimAfterReferenceBeforeRelease.references === 1 && result.race.victimAfterReferenceBeforeRelease.fileExists, 'New reference must commit before victim deletion.');
  await release();
  result.race.cleanup = ok(await cleanupPending);
  cleanupPending = undefined;
  result.race.victimAfterCleanup = state(victim);
  result.race.readAfterCleanup = await request('GET', victim.url);
  const lostReferencedFile = !result.race.victimAfterCleanup.fileExists || result.race.victimAfterCleanup.deleted;
  if (lostReferencedFile) {
    result.findings.push({ severity: 'DATA_SAFETY_STOP', kind: 'GC_DELETED_NEWLY_REFERENCED_MEDIA', mediaId: victim.id, postId: newPost.id, references: result.race.victimAfterCleanup.references, fileExists: result.race.victimAfterCleanup.fileExists, metadataDeleted: result.race.victimAfterCleanup.deleted });
    process.exitCode = 2; // 立即停下报告；不得继续做 GC 性能或内部消化成指标。
  } else {
    assert(result.race.cleanup.count === 1, 'Race-safe cleanup should only remove the barrier orphan.');
    assert(result.race.readAfterCleanup.status === 200 && result.race.readAfterCleanup.code === 'BINARY', 'Referenced media must remain readable.');
  }
} catch (error) { result.error = error.message; process.exitCode = 1; }
finally {
  try { await release(); } catch (error) { result.blockerReleaseError = error.message; process.exitCode = 1; }
  if (cleanupPending) try { await cleanupPending; } catch { result.cleanupRequestFailed = true; }
  try { execFileSync(psql, ['-X', '--no-password', '-v', 'ON_ERROR_STOP=1', '-d', 'jiyu_test', '-f', path.join(backend, 'scripts/reset-jiyu-test.sql')], { env, stdio: ['ignore', 'pipe', 'pipe'] }); result.resetCompleted = true; }
  catch { result.resetError = 'jiyu_test reset failed'; process.exitCode = 1; }
  try { for (const file of ownedFiles) { filePath(path.relative(mediaRoot, file)); if (fs.existsSync(file)) fs.unlinkSync(file); } result.ownedFilesCleaned = [...ownedFiles].every(file => !fs.existsSync(file)); }
  catch { result.physicalFixtureCleanupFailed = true; process.exitCode = 1; }
  if (output) fs.writeFileSync(output, JSON.stringify(result, null, 2));
  console.log(JSON.stringify({ output, findings: result.findings, failures: result.failures, error: result.error, resetCompleted: result.resetCompleted, ownedFilesCleaned: result.ownedFilesCleaned }));
}
