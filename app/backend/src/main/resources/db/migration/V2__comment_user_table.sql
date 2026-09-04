COMMENT ON TABLE sys_user IS '系统用户表，保存普通用户和管理员账户信息';

COMMENT ON COLUMN sys_user.id IS '用户主键';
COMMENT ON COLUMN sys_user.username IS '用户名，大小写不敏感且唯一';
COMMENT ON COLUMN sys_user.email IS '邮箱地址，大小写不敏感且唯一';
COMMENT ON COLUMN sys_user.password_hash IS '密码哈希，不保存明文密码';
COMMENT ON COLUMN sys_user.nickname IS '用户昵称';
COMMENT ON COLUMN sys_user.role IS '用户角色：USER 普通用户，ADMIN 管理员';
COMMENT ON COLUMN sys_user.status IS '用户状态：UNVERIFIED 未验证，NORMAL 正常，DISABLED 禁用，DELETED 删除';
COMMENT ON COLUMN sys_user.email_verified IS '邮箱是否已验证';
COMMENT ON COLUMN sys_user.version IS '乐观锁版本号';
COMMENT ON COLUMN sys_user.created_at IS '创建时间';
COMMENT ON COLUMN sys_user.updated_at IS '最后更新时间';