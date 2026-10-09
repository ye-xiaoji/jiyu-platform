// 抽取：端点清单 + DTO record 字段 + 枚举取值
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/';
function walk(dir, out = []) {
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    const p = path.join(dir, e.name);
    if (e.isDirectory()) walk(p, out);
    else if (e.name.endsWith('.java')) out.push(p.replace(/\\/g, '/'));
  }
  return out;
}
const files = walk(ROOT);

// ---- record 字段 ----
const records = {};
for (const f of files) {
  const s = fs.readFileSync(f, 'utf8');
  for (const head of s.matchAll(/public record (\w+)\(/g)) {
    // 括号配对取参数表（record 可能带方法体，参数里也可能有括号）
    let depth = 0, body = '', endI = -1;
    for (let ci = head.index + head[0].length - 1; ci < s.length; ci++) {
      const ch = s[ci];
      if (ch === '(') { depth++; if (depth === 1) continue; }
      if (ch === ')') { depth--; if (depth === 0) { endI = ci; break; } }
      body += ch;
    }
    if (endI < 0) continue;
    body = body.replace(/\s+/g, ' ').trim();
    const parts = [];
    {
      let d2 = 0, cur = '';
      for (const ch of body) {
        if ('(<'.includes(ch)) d2++;
        if (')>'.includes(ch)) d2--;
        if (ch === ',' && d2 === 0) { parts.push(cur); cur = ''; continue; }
        cur += ch;
      }
      if (cur.trim()) parts.push(cur);
    }
    records[head[1]] = parts.map((p) => {
      const t = p.trim();
      const anns = [...t.matchAll(/@(\w+)\s*(\([^)]*\))?/g)].map((a) => a[1] + (a[2] || ''));
      const rest = t.replace(/@\w+\s*(\([^)]*\))?/g, '').trim();
      const sp = rest.split(/\s+/);
      return { name: sp[sp.length - 1], type: sp.slice(0, -1).join(' '), ann: anns };
    });
  }
}

// ---- 枚举取值 ----
const enums = {};
for (const f of files.filter((x) => /domain\/\w+\.java$/.test(x))) {
  const s = fs.readFileSync(f, 'utf8');
  const m = s.match(/public enum (\w+)\s*\{([\s\S]*?)\n\}/);
  if (!m) continue;
  const vals = [...m[2].matchAll(/^\s*([A-Z][A-Z0-9_]*)\s*(?:[,(;]|$)/gm)].map((v) => v[1])
    .filter((v) => !['PUBLIC', 'PRIVATE', 'STATIC', 'FINAL', 'CLASS'].includes(v));
  if (vals.length) enums[m[1]] = vals;
}

// ---- 端点 ----
const endpoints = [];
for (const f of files.filter((x) => /Controller\.java$/.test(x))) {
  const s = fs.readFileSync(f, 'utf8');
  const cls = f.split('/').slice(-1)[0].replace('.java', '');
  const baseM = s.match(/@RequestMapping\("([^"]+)"\)/);
  const base = baseM ? baseM[1] : '';
  const marks = [];
  const mapRe = /@(Get|Post|Put|Patch|Delete)Mapping/g;
  let mm;
  while ((mm = mapRe.exec(s))) marks.push({ verb: mm[1].toUpperCase(), end: mapRe.lastIndex, idx: mm.index });
  for (let i = 0; i < marks.length; i++) {
    const mk = marks[i];
    const stop = i + 1 < marks.length ? marks[i + 1].idx : s.length;
    const chunk = s.slice(mk.end, stop);
    // 只在映射注解自身的括号内找路径：取从 '(' 到匹配 ')' 的那一段
    let spec = '';
    const head = chunk.slice(0, chunk.search(/\bpublic\b/) >= 0 ? chunk.search(/\bpublic\b/) : chunk.length);
    if (head.trim().startsWith('(')) {
      let depth = 0, endI = -1;
      for (let ci = 0; ci < head.length; ci++) {
        const ch = head[ci];
        if (ch === '(') depth++;
        else if (ch === ')') { depth--; if (depth === 0) { endI = ci; break; } }
      }
      if (endI >= 0) spec = head.slice(1, endI);
    }
    const pathM = spec.match(/"(\/[^"]*)"/);
    const sub = pathM ? pathM[1] : '';
    const sig = chunk.match(/public\s+([^(\n]+?)\s+(\w+)\s*\(([\s\S]*)\)\s*\{/);
    if (!sig) { console.log('!! 未解析签名:', cls, mk.verb, sub); continue; }
    const ret = sig[1].replace(/\s+/g, ' ').trim();
    const nm = sig[2];
    const paramsRaw = sig[3].replace(/\s+/g, ' ').trim();
    const anns = chunk.slice(0, sig.index);
    const reqTypes = [];
    for (const pm of paramsRaw.matchAll(/((?:@\w+(?:\([^)]*\))?\s*)+)([A-Za-z][\w<>,\.\[\]\s]*?)\s+(\w+)(?=,|$)/g)) {
      const a = pm[1], t = pm[2].trim();
      if (/@RequestBody|@ModelAttribute|@Valid/.test(a) || /Request$|Query$/.test(t)) reqTypes.push({ t: t.replace(/^\s+/, ''), a: a.trim() });
    }
    const rm = ret.match(/^ApiResponse<([\s\S]+)>$/);
    const respType = (rm ? rm[1] : ret).trim();
    endpoints.push({
      cls, base, verb: mk.verb, path: base + sub, name: nm,
      admin: /@PreAuthorize/.test(anns),
      reqTypes, respType,
      params: [...paramsRaw.matchAll(/@(\w+)/g)].map((x) => x[1]).filter((v, i2, arr) => arr.indexOf(v) === i2),
    });
  }
}

const out = { endpoints, records, enums };
fs.writeFileSync('C:/Users/a123/AppData/Local/Temp/jiyu-kb2/api-inventory.json', JSON.stringify(out, null, 1));
console.log('端点数:', endpoints.length, '| record:', Object.keys(records).length, '| 枚举:', Object.keys(enums).length);
console.log('按控制器:', Object.entries(endpoints.reduce((a, e) => (a[e.cls] = (a[e.cls] || 0) + 1, a), {})).map(([k, v]) => `${k}:${v}`).join(' '));
const missing = new Set();
const resolve = (t) => t.replace(/^PageResult<([\s\S]+)>$/, '$1').replace(/\[\]$/, '');
for (const e of endpoints) {
  for (const t of [resolve(e.respType), ...e.reqTypes.map((r) => resolve(r.t))]) {
    const leaf = t.split('.').pop().trim();
    if (/^[A-Z]\w*$/.test(leaf) && !records[leaf] && !enums[leaf] && !['Void', 'SseEmitter', 'PageQuery', 'ProductQuery', 'HealthResponse'].includes(leaf)) missing.add(leaf);
  }
}
console.log('未解析类型:', [...missing]);
