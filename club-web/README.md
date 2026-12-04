# 校园社团活动管理系统 · 前端（club-web）

Vue 3 + Vite 6 + Element Plus + Pinia + ECharts。门户端（学生 / 负责人）使用顶部导航，管理端（管理员 / 负责人后台）使用侧边栏 + 标签页，支持暗色主题。

## 环境要求

- Node.js 18+（推荐 20 LTS）
- 联调真实后端时需要 `club-server` 已在 `http://localhost:8080` 启动（见 `club-server/README.md`）

## 安装依赖

```powershell
cd club-web
npm install
```

如果默认镜像下载卡住（如 `ECONNRESET`），可临时指定官方源，不会修改全局配置：

```powershell
npm install --registry=https://registry.npmjs.org
```

## 运行模式

| 命令 | 模式 | 说明 |
|---|---|---|
| `npm run dev` | Mock 模式 | 不需要后端。浏览器内置模拟后端，实现了接口文档中的全部接口，数据保存在 localStorage |
| `npm run dev:real` | 真实后端 | 通过 Vite 代理把 `/api`、`/files` 转发到 `http://localhost:8080` |
| `npm run build` | 生产构建 | 输出到 `dist/`，默认请求真实后端 |

访问地址：http://localhost:5173

开关由 `.env.development`（`VITE_USE_MOCK=true`）与 `.env.real` / `.env.production`（`VITE_USE_MOCK=false`）控制。

### Mock 模式小贴士

- 演示数据的活动时间相对“当前时间”生成，任何时候打开都有「报名中」「进行中」「已结束」的活动。
- 想恢复初始数据：在浏览器控制台执行 `__resetMock()` 后刷新页面。

## 演示账号（密码均为 `123456`）

| 角色 | 账号 |
|---|---|
| 管理员 | `admin` |
| 社团负责人 | `leader1` ~ `leader4`（Mock 模式额外有 leader5、leader6） |
| 学生 | `student1` ~ `student12` |

登录页底部提供三个角色的一键登录按钮。

## 目录结构

```
src/
├─ api/            接口封装（与 docs/03-接口文档.md 一一对应）
├─ components/     通用组件（图表、上传、富文本、审核弹窗、卡片等）
├─ composables/    useTable / useCountdown / useClubJoin
├─ constants/      枚举字典
├─ layouts/        PortalLayout（门户）、AdminLayout（管理端）
├─ mock/           浏览器内模拟后端
├─ router/         路由与权限守卫（meta.roles）
├─ stores/         user（token、当前用户）、app（主题、标签页、未读数）
├─ styles/         设计变量、暗色主题、Element Plus 覆盖
├─ utils/          request（axios 封装、下载）、格式化、占位图
└─ views/          auth / portal / admin / leader / common / error
```

## 主要页面

- 门户：首页、社团广场、社团详情、申请创建社团、活动广场、活动详情（报名 / 签到 / 评价）、扫码签到、公告、个人中心
- 管理员：数据看板、用户管理、社团分类、社团审核、社团列表、活动审核、活动列表、公告管理
- 负责人：社团看板、社团资料、成员管理、活动管理、报名名单（导出 Excel）、活动照片、签到大屏（二维码 + 签到码）、社团公告
