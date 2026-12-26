-- 仅开发环境（dev profile）加载：开发管理员绑定超级管理员角色

INSERT INTO sys_admin_role (id, admin_id, role_id)
VALUES (1, 1, 1)
ON CONFLICT DO NOTHING;
