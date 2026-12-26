-- 仅开发环境（dev profile）加载：初始超级管理员种子
-- 生产环境不执行本脚本，管理员账号由运维创建并设置密码

-- 初始超级管理员（密码以 BCrypt 密文保存，默认明文 Admin@123456，仅限本地开发）
INSERT INTO sys_admin (id, username, password, nickname, avatar_url, status)
VALUES (1, 'admin', '$2a$10$/Ur0racUpsC60ZfU/LDcluObBYC9mzTceKlLFI/Soc1m87Fk0qnqO', '超级管理员', '${default_avatar_path}', 1);
