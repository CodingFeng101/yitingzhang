# 校园社团活动管理系统后端

后端使用 Spring Boot 3.3、JDK 17、MyBatis-Plus 和 MySQL 8.4，通过项目内置的 Maven Wrapper 构建。

## 初始化数据库

启动本机 MySQL 8.4，在仓库根目录执行以下命令。演示数据应导入刚建好的空库，脚本中的活动和报名时间会随导入时间生成。

```powershell
mysql -u root -p --default-character-set=utf8mb4 -e "source sql/club_manage.sql"
mysql -u root -p --default-character-set=utf8mb4 -e "source sql/data.sql"
```

## 启动

```powershell
cd club-server
# 当 JDK 17 已安装但当前终端未配置 JAVA_HOME 时，设置为实际安装目录。
# $env:JAVA_HOME = "C:\path\to\jdk-17"
# 根据本机 MySQL 用户和密码配置。
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "root"
.\mvnw.cmd spring-boot:run
```

macOS 和 Linux 执行 `sh ./mvnw spring-boot:run`。首次执行会下载 Maven 和项目依赖。

- 服务地址为 [http://localhost:8080](http://localhost:8080)。
- 接口文档为 [Knife4j](http://localhost:8080/doc.html)，原始定义位于 [OpenAPI JSON](http://localhost:8080/v3/api-docs)。
- Vue 开发服务器 `http://localhost:5173` 可以通过 Vite 代理连接，也可以直接跨域请求。

| 环境变量 | 默认值 | 用途 |
|---|---|---|
| `DB_HOST` | `127.0.0.1` | MySQL 地址 |
| `DB_PORT` | `3306` | MySQL 端口 |
| `DB_USERNAME` | `root` | 数据库用户 |
| `DB_PASSWORD` | `root` | 数据库密码 |
| `UPLOAD_DIR` | `uploads` | 文件保存目录，相对路径以服务工作目录为基准 |
| `JWT_SECRET` | 启动时生成 | 可设置至少 32 字节的固定密钥，使重启前签发的令牌继续可用 |

## 演示账号

| 角色 | 账号 | 密码 |
|---|---|---|
| 管理员 | `admin` | `123456` |
| 负责人 | `leader1` 至 `leader4` | `123456` |
| 学生 | `student1` 至 `student12` | `123456` |

## 集成测试

测试读写 MySQL，并包含并发报名、签到、评价、Excel 导出、角色隔离、统计和审核回滚。先在独立的 MySQL 实例导入上述脚本，再把数据库环境变量指向该实例。

```powershell
$env:CLUB_INTEGRATION_TESTS = "true"
.\mvnw.cmd test
```
