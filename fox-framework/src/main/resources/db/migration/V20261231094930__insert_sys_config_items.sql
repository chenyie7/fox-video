-- 系统配置初始配置项：默认值与迁移前的硬编码常量保持一致

INSERT INTO sys_config (id, config_key, config_value, value_type, config_group, config_name, remark) VALUES
(1, 'coin.register.bonus', '10.0', 2, 'coin', '注册赠送硬币数', '新用户注册时赠送的硬币数，最多 1 位小数，允许 0（不赠送）'),
(2, 'coin.daily-login.bonus', '1.0', 2, 'coin', '每日登录赠送硬币数', '用户每日首次登录赠送的硬币数，最多 1 位小数，允许 0（不赠送）'),
(3, 'coin.author.earn-rate', '0.1', 2, 'coin', '作者收益比例', '投币后作者获得的收益比例，取值 0~1，最多 4 位小数'),
(4, 'coin.give.min-amount', '1', 1, 'coin', '单次投币最少硬币数', '单次投币允许的最少硬币数，须不大于单次投币最多硬币数'),
(5, 'coin.give.max-amount', '2', 1, 'coin', '单次投币最多硬币数', '单次投币允许的最多硬币数，须不小于单次投币最少硬币数且不大于单目标累计投币上限'),
(6, 'coin.give.max-coins-per-target', '2', 1, 'coin', '单目标累计投币上限', '同一用户对同一目标累计最多可投的硬币数，须不小于单次投币最多硬币数'),
(7, 'comment.content.max-length', '1000', 1, 'comment', '评论内容最大长度', '评论/回复内容去除首尾空白后的最大字符数，取值 1~1000'),
(8, 'video.tag.max-count', '5', 1, 'video', '单稿件最大标签数', '单个视频稿件最多可添加的标签数量，取值 1~20'),
(9, 'video.tag.max-length', '20', 1, 'video', '单标签最大长度', '单个标签的最大字符数，取值 1~20（与 fox_video_tag.tag_name 列长度一致）');
