# AGENT.md

本文件记录在本项目中工作的 AI 代理必须遵守的约定。

## 编码规范

- **禁止使用 `record` 语法**：所有数据类、DTO、VO、返回结果等一律使用普通 `class`。
- **使用 Lombok**：数据类统一用 Lombok 注解（`@Getter`、`@Setter`、`@Builder`、`@Data` 等）简化代码，不手写重复的 getter/setter/构造方法。
