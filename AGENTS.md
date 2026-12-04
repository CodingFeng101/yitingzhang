# AGENTS.md —— 后端开发任务说明（给 Codex）

你负责本项目的**后端**：基于 Spring Boot 的“大学生校园社团活动管理系统”。前端由另一位开发者（Claude）在 `club-web/` 中并行开发，双方通过 `docs/` 下的文档对接。

## 必读文档（开始前完整阅读）
1. `docs/01-总体方案.md`：角色、功能、业务流程
2. `docs/02-数据库设计.md`：表结构、枚举值、phase 计算规则、演示数据要求
3. `docs/03-接口文档.md`：**全部 89 个接口的契约，必须逐一实现，路径、方法、字段名、枚举值、返回结构与文档完全一致**

## 工作范围
- 只修改 `club-server/` 和 `sql/` 两个目录（以及 `docs/接口变更记录.md`）
- **不要修改 `club-web/`**
- 如果确实需要改接口，先在 `docs/接口变更记录.md` 登记，再改 `docs/03-接口文档.md`，不要悄悄偏离

## 技术要求
- Spring Boot 3.3.x，JDK 17，Maven，**必须带 Maven Wrapper（`mvnw` / `mvnw.cmd` / `.mvn/`）**，用户本机没有安装 Maven
- 包名 `com.club`，模块化分层：`controller` / `service`(+`impl`) / `mapper` / `entity` / `dto`（请求）/ `vo`（响应）/ `common`（Result、PageResult、BizException、全局异常处理）/ `config` / `interceptor` / `annotation` / `util`
- MyBatis-Plus 3.5.x（`mybatis-plus-spring-boot3-starter`）：分页插件、逻辑删除（`deleted`）、`create_time`/`update_time` 自动填充
- 数据库 MySQL 8.4，库名 `club_manage`；连接配置写在 `application.yml`，用户名密码用 `${DB_USERNAME:root}` / `${DB_PASSWORD:root}` 这样的环境变量加默认值
- 认证：jjwt 0.12 生成 JWT（7 天），`HandlerInterceptor` 解析 `Authorization: Bearer xxx`，当前用户放入 `ThreadLocal`（`UserContext`）；`@RequireRole({"ADMIN"})` 注解做角色校验；`/api/auth/login`、`/api/auth/register`、`/api/categories`、`/files/**` 放行
- 每次请求从数据库读取用户的最新角色与状态（被禁用的账号立即失效，被升级为负责人的立即生效），可以加短时缓存
- 密码使用 BCrypt（`spring-security-crypto`，不引入完整的 Spring Security）
- 参数校验使用 `jakarta.validation`，校验失败返回 `code=400`，`msg` 为第一条中文错误
- 全局异常：`BizException(code, msg)` → 对应 code；未知异常 → `500 "服务器开小差了"` 并打印日志
- 统一返回 `Result<T> { code, msg, data }`，HTTP 状态码始终为 200（导出接口直接写文件流）
- Jackson：时间格式 `yyyy-MM-dd HH:mm:ss`，时区 `GMT+8`；字段 camelCase；返回 null 字段保留
- 跨域：允许 `http://localhost:5173`，允许 `Authorization` 头，暴露 `Content-Disposition` 头
- 文件上传：存到可配置目录 `upload.dir`（默认项目根目录下的 `uploads/`），通过 `WebMvcConfigurer` 映射 `/files/**`；`spring.servlet.multipart.max-file-size=20MB`；按 bizType 校验扩展名和大小
- Excel 导出：EasyExcel，文件名用 URL 编码处理中文（`filename*=UTF-8''...`）
- 接口文档：引入 Knife4j（`knife4j-openapi3-jakarta-spring-boot-starter`），访问 `/doc.html`
- 端口 8080

## 业务实现重点（容易出错的地方）
1. **社团审核通过**必须在同一个事务内：改社团状态 → 申请人角色改为 LEADER → 插入社长成员记录 → 发消息
2. **负责人数据隔离**：所有 `/api/leader/**` 接口先查出“当前用户负责的社团”，操作的成员、活动、报名、公告、照片都要校验属于该社团，越权返回 `403 "无权操作"`；社团停用时写操作返回 `400 "社团已停用"`
3. **报名并发**：名额校验与插入要防止超卖（例如对活动行 `SELECT ... FOR UPDATE`，或使用条件计数），`uk_activity_user` 唯一键兜底重复报名，捕获 `DuplicateKeyException` 返回“您已报名该活动”
4. **phase** 是计算字段，在 VO 组装时根据当前时间计算，不入库
5. **ClubVO.myStatus / ActivityVO.mySignedUp/myCheckedIn/myCommented** 要按当前登录用户计算；列表接口要**批量查询**，不要在循环里逐条查询数据库（避免 N+1）
6. **统计接口**：按月统计时没有数据的月份要补 0；`checkinRate` 为 0–1 小数，保留 4 位
7. **签到场次**：查询时若 `expire_time < now` 则视为已结束（可顺手把 status 更新为 0）；`remainSeconds` 由后端计算
8. **消息**：审核、驳回、取消、移除等操作时按接口文档第 9 节自动插入 `message`
9. 所有删除操作都要考虑关联数据（例如删除活动时报名记录如何处理、删除社团时负责人角色回退），规则以接口文档为准，文档没写到的选择最合理的方式，并在 `docs/接口变更记录.md` 中说明

## 数据库脚本
- `sql/club_manage.sql`：建库 + 全部建表（与 `docs/02-数据库设计.md` 一致）
- `sql/data.sql`：演示数据，严格满足 `docs/02-数据库设计.md` 第 4 节的要求。密码 `123456` 的 BCrypt 密文要真实可用（建议写一个测试类生成后粘贴进去）。活动时间请**相对 2026-12 月**设计，保证演示时有“报名中”和“进行中”的活动；也可以在 data.sql 中用 `NOW() + INTERVAL ...` 计算时间，让任何时候导入都有合适的阶段分布（推荐）

## 交付标准（自测清单）
- [ ] `mvnw.cmd spring-boot:run` 能在 JDK 17 下启动，无报错
- [ ] 导入两个 sql 后，`/doc.html` 能看到全部接口分组
- [ ] 用 admin / leader1 / student1 登录各自走通：申请社团 → 审核 → 成为负责人；入社申请 → 审批；发布活动 → 审核 → 报名 → 发起签到 → 签到 → 评价；导出报名名单 Excel 能打开且中文正常
- [ ] 越权测试：student 调 `/api/admin/**` 返回 403；leader1 操作 leader2 社团的活动返回 403；未带 token 返回 401
- [ ] 所有统计接口在演示数据下返回非空、合理的数据
- [ ] 编写 `club-server/README.md`：环境要求、建库导入步骤、配置项、启动命令、演示账号
- [ ] 关键 Service 写单元测试或至少集成测试覆盖：报名规则、签到规则、社团审核事务

## 风格
- 代码注释和日志用中文；类、方法、变量用英文
- Controller 只做参数接收和返回，业务逻辑放在 Service
- 不要引入接口文档之外的框架（如 Redis、MQ），保持项目在只有 MySQL 的环境下可运行
