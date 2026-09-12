ALTER TABLE sys_user
    ADD COLUMN must_change_password BOOLEAN NOT NULL DEFAULT FALSE;

COMMENT ON COLUMN sys_user.must_change_password IS '是否必须首次登录修改密码；管理员初始账号为 TRUE，改密成功后为 FALSE';

UPDATE sys_user
SET must_change_password = TRUE
WHERE role = 'ADMIN';
