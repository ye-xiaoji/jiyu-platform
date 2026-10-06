-- 管理端 AI 错误码分组：仅枚举失败且有错误码的日志，
-- 100k 受控实测从 Seq Scan（100000 行）变为 Index Only Scan（10000 行）。
CREATE INDEX idx_ai_call_log_failed_error_v25
    ON ai_call_log (error_code)
    WHERE status = 'FAILED' AND error_code IS NOT NULL;

-- 管理端 AI 近期趋势：created_at 范围过滤，并在索引中读取 status 进行分组计数；
-- 预期 Bitmap Heap Scan 转为 Index Only Scan，避免回表读取近期日志。
-- 该索引不解决全历史 AVG/SUM 或会话精确总数随数据量增长的问题。
CREATE INDEX idx_ai_call_log_created_status_v25
    ON ai_call_log (created_at) INCLUDE (status);

-- 管理端用户最近/最早创建分页：按 created_at/id 有序读取，避免全表扫描后排序。
CREATE INDEX idx_sys_user_created_id_v25
    ON sys_user (created_at DESC, id DESC);

-- 管理端用户状态筛选及 status/created_at/id 排序分页：
-- 预期 Bitmap Heap Scan/Seq Scan + Sort 转为 Index Scan + Limit。
CREATE INDEX idx_sys_user_status_created_id_v25
    ON sys_user (status, created_at DESC, id DESC);
