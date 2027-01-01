# 低碳校园资源循环流转桌面系统

> 《软件构造》课程分组实验项目 —— 基于 Java 21 + Swing + SQLite 的校园闲置物品流转桌面应用

[![Java](https://img.shields.io/badge/Java-21_LTS-orange)]()
[![Swing](https://img.shields.io/badge/GUI-Swing-blue)]()
[![SQLite](https://img.shields.io/badge/Database-SQLite_3.x-003B57)]()
[![JUnit](https://img.shields.io/badge/Tests-363_passed-brightgreen)]()
[![Maven](https://img.shields.io/badge/Build-Maven_3.9+-C71A36)]()

---

## 一、项目简介

面向高校校园场景的闲置物品流转桌面系统。学生可以发布、检索、收藏闲置物品，发起流转意向并完成交易，互相评价并累积信用分；管理员可以管理用户、下架违规物品、维护物品分类并导出全平台统计；系统同时统计物品流转数量与低碳减排估算，量化二手资源循环的环保贡献。

- 纯本地离线运行，单文件 SQLite 数据库，零配置启动
- Swing 事件驱动 GUI，所有耗时数据库/文件操作均在 `SwingWorker` 中异步执行
- 分层架构：`entity → dao → service → gui`，配合工厂 / 单例 / 策略 / 观察者设计模式
- 完整 JUnit 4 测试：**363 个测试全部通过**

---

## 二、功能特性

| 模块 | 功能 |
|------|------|
| 用户账号 | 注册、登录、SHA-256 加盐密码存储、普通用户 / 管理员角色、顶栏修改密码 |
| 闲置物品 | 发布与编辑（名称、分类、描述、价格、交易类型、物品状态、标签、图片）、下架、状态流转 |
| 物品状态 | 用户在发布/编辑时可直接选择"在售 / 已下架"；"已预订 / 已成交"由流转流程产生 |
| 物品检索 | 按分类、关键词（模糊搜索）、价格区间及组合条件筛选，表格展示 |
| 物品收藏 | 大厅收藏 / 取消收藏，侧边栏"我的收藏"列表，可查看详情或取消收藏 |
| 物品图片 | 每个物品可选上传一张图片（JPG/PNG/BMP，≤ 5MB），自动压缩后存本地目录，大厅可查看图片 |
| 流转记录 | 发起意向、卖家同意 / 拒绝、标记完成、买家取消；历史记录持久化 |
| 评价与信用 | 流转完成后双方互评（1~5 星），自动调整信用分并在界面展示 |
| 数据统计 | 物品/流转状态分布、分类分布、低碳减排估算、Top N 排行，支持一键导出 CSV |
| 管理员后台 | 用户管理（重置密码/角色/信用分/删除）、强制下架/重新上架、分类管理（新增/编辑/删除）、统计导出 |

---

## 三、技术栈

| 分类 | 技术 | 版本 | 说明 |
|------|------|------|------|
| 语言 | Java | 21 LTS | 使用 `switch` 表达式、`record` 风格数据类等现代语法 |
| 构建 | Maven | 3.9+ | 标准目录结构，assembly 插件打 fat-jar |
| GUI | Swing | JDK 内置 | 事件驱动，不依赖第三方 GUI 库 |
| 数据库 | SQLite | 3.x | `org.xerial:sqlite-jdbc:3.45.1.0`，嵌入式单文件 |
| 图片处理 | Thumbnailator | 0.4.20 | 纯 Java（MIT），物品图片缩放与 JPEG 质量压缩 |
| 测试 | JUnit | 4.13.2 | DAO / Service / Util 单元测试 + 集成测试 |
| 加密 | JDK `MessageDigest` | — | 密码 SHA-256 + 随机盐值存储 |
| 日志 | JDK `java.util.logging` | — | 不引入 Logback / Log4j |

---

## 四、环境要求

| 项 | 要求 |
|----|------|
| 操作系统 | Windows 10 / 11（主要在 Windows 11 上测试，Swing 跨平台） |
| JDK | **21 或更高**（编译目标 class file version 65） |
| Maven | 3.9+（仅从源码构建 / 运行测试时需要） |
| 磁盘空间 | ≥ 50 MB（fat-jar 约 13.3 MB + 数据库 + 本地图片） |
| 网络 | 运行不需要；首次 Maven 构建需下载依赖 |

确认版本：

```powershell
java -version     # 需为 21+
mvn -version      # 从源码构建时需 3.9+
```

> 如果系统 `java` 仍指向旧版本（如 Java 8），可设置 `JAVA_HOME` 指向 JDK 21 后使用 `run.bat` 或 `mvn`，它们都通过 `JAVA_HOME` 选择 JDK。

---

## 五、快速开始

### 5.1 直接运行交付包（无需构建）

```powershell
# 在项目根目录双击或在终端执行
.\run.bat
```

`run.bat` 会自动寻找 JDK 21+，定位 `target\dist\lowcarbon-system.jar` 并启动 GUI。
首次启动会在 jar 同级目录（`target\dist\`）创建 `lowcarbon.db` 并初始化 7 张表与 4 个预置分类。

> 如果只拿到交付包，可把 `target/dist/` 整个目录拷贝到任意位置，双击其中的 `run.bat` 即可。

### 5.2 从源码构建并运行

```powershell
# 打包（生成 target/lowcarbon-system-jar-with-dependencies.jar 及目标目录交付 jar）
mvn package -DskipTests

# 从项目根目录运行刚构建的 fat-jar（使用根目录 schema.sql 与 lowcarbon.db）
java -jar target/lowcarbon-system-jar-with-dependencies.jar
```

> 注意：`mvn clean` 会删除 `target/` 下已提交的 `target/dist/` 交付包。需要保留交付包时请使用 `mvn package`（不带 `clean`），或执行 `git restore target/dist` 恢复。
> 更新交付包：把 `target/lowcarbon-system-jar-with-dependencies.jar` 复制为 `target/dist/lowcarbon-system.jar`，并把根目录 `schema.sql` 复制到 `target/dist/schema.sql`。

### 5.3 运行测试

```powershell
mvn test
```

预期结果：

```
Tests run: 363, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

测试分布：DAO 99 + Service 212 + Util 35 + 集成测试 17。

---

## 六、使用说明

### 6.1 首次使用

1. 启动后进入登录界面，点击"注册新账号"创建普通用户（用户名首字母为字母，3~20 位；密码 6~32 位）。
2. 登录后通过侧边栏访问：物品大厅、发布物品、我的物品、我的收藏、流转记录、统计报表。
3. 登录后的顶栏显示当前用户、角色、信用分，并提供"修改密码"与"退出登录"。

### 6.2 管理员账号

系统**不预置**管理员账号。需要管理员权限时二选一：

```sql
-- 方式一：注册普通账号后，手动在 lowcarbon.db 中提升为管理员
UPDATE user SET role = 'ADMIN' WHERE username = '你的用户名';
```

- 方式二：由已有管理员登录后，在"管理员后台 → 用户管理"中选中用户，点击"变更角色"提升为管理员。
- 提升后需**退出登录并重新登录**，侧边栏才会出现"管理员后台"入口。

### 6.3 流程概览

```
发布物品(ON_SALE) → 买家发起意向(RESERVED / PENDING)
   → 卖家同意(APPROVED) → 完成交易(SOLD / COMPLETED) → 双方互评 → 信用分更新
   → 卖家拒绝(REJECTED) / 买家取消(CANCELLED) → 物品回到 ON_SALE
```

- 物品下架（主动或管理员强制）会触发观察者自动扣减发布者信用分。
- 信用分范围 0 ~ 200，新用户默认 100。

### 6.4 物品图片

| 项 | 说明 |
|----|------|
| 存储位置 | 默认运行目录下 `images/items/`，可用 `-Dlowcarbon.image.dir=D:\myimages` 覆盖 |
| 文件命名 | 保存时重命名为 32 位随机 UUID + 扩展名；原始文件名仅作展示 |
| 支持格式 | JPG / JPEG / PNG / BMP，单张原图 ≤ 5 MB，像素总数 ≤ 4000 万 |
| 自动压缩 | Thumbnailator 等比缩放至最长边 800px；JPG/BMP 输出为 JPEG（质量 0.85），PNG 保持 PNG |
| 数据库 | `item_image` 表只保存相对文件名与元数据，不存 BLOB |
| 入口 | 发布/编辑表单"选择图片 / 移除图片"+ 缩略预览；物品大厅"查看图片" |

---

## 七、项目结构

```
lowcarbon-campus-resource-flow/
├── pom.xml                       # Maven 构建配置
├── schema.sql                    # 数据库初始化脚本（7 表 + 4 预置分类）
├── run.bat                       # Windows 一键启动脚本（自动定位 JDK 21+ 与 jar）
├── AGENTS.md                     # 项目开发规范
├── README.md                     # 本文件
├── docs/                         # 需求、设计、报告等文档
│   ├── 需求规格说明书.md
│   ├── UML类图.puml
│   ├── 时序图.puml
│   ├── 数据库设计.md
│   ├── 模块化划分.md
│   ├── 课程设计报告.md
│   └── 部署使用说明书.md
├── src/
│   ├── main/java/com/lowcarbon/
│   │   ├── Main.java             # 程序入口（先初始化数据库，再在 EDT 启动 MainFrame）
│   │   ├── config/               # DatabaseManager 单例连接管理 + schema 初始化
│   │   ├── entity/               # 11 个实体类（User/Item/Category/Transaction/Review/Favorite/ItemImage + 4 枚举）
│   │   ├── dao/                  # 7 个 DAO 接口 + impl/ JDBC 实现
│   │   ├── service/              # 8 个业务 Service（用户/物品/收藏/图片/流转/评价/统计/管理员）
│   │   ├── factory/              # DaoFactory + ServiceFactory（工厂模式 + 单例）
│   │   ├── observer/             # ItemStatusSubject + CreditAdjustObserver（观察者模式）
│   │   ├── strategy/             # 分类/关键词/价格区间/组合筛选策略（策略模式）
│   │   ├── gui/                  # MainFrame + panel/（9 个面板 + 2 个对话框）
│   │   ├── util/                 # PasswordUtil / Validator / CsvExporter
│   │   └── exception/            # BusinessException / DaoException
│   └── test/java/com/lowcarbon/  # DAO / Service / Util 单元测试 + integration 集成测试
└── target/dist/                  # 交付包（fat-jar + run.bat + run.ps1 + schema.sql）
```

运行时生成（已在 `.gitignore` 中忽略）：

- `lowcarbon.db`（以及可能的 `-shm` / `-wal` 文件）：SQLite 数据库
- `images/items/`：物品图片本地存储目录

---

## 八、数据库设计

共 7 张表，全部使用 `INTEGER PRIMARY KEY AUTOINCREMENT` 主键，外键强制开启，时间为 Unix 毫秒时间戳：

| 表名 | 说明 | 关键字段 |
|------|------|----------|
| `user` | 用户表 | user_id, username (UNIQUE), password_hash, salt, role, credit_score, create_time |
| `category` | 物品分类表 | category_id, name (UNIQUE), description |
| `item` | 闲置物品表 | item_id, publisher_id, name, category_id, description, price, trade_type, status, tags, publish_time |
| `transaction_record` | 流转记录表 | record_id, item_id, initiator_id, status, create_time, complete_time, remark |
| `review` | 评价表 | review_id, record_id, reviewer_id, reviewee_id, rating (1~5), comment, create_time |
| `favorite` | 物品收藏表 | favorite_id, user_id, item_id, create_time；`UNIQUE(user_id, item_id)` |
| `item_image` | 物品图片表 | image_id, item_id (UNIQUE), file_path, original_name, size_bytes, create_time |

预置数据：4 个物品分类（教材、数码配件、文体用品、生活物资）。

完整字段与约束见 [docs/数据库设计.md](docs/数据库设计.md)。

---

## 九、架构与设计模式

```
GUI Layer      MainFrame(CardLayout) + 9 Panel + 2 Dialog，全部经 Service 访问数据
Service Layer  8 个业务 Service，事务边界 + 业务规则 + 防御性校验 + 日志
DAO Layer      7 × (接口 + JDBC 实现)，全部 PreparedStatement + try-with-resources
Entity Layer   11 个实体类（7 POJO + 4 枚举）
Cross-Cutting  DaoFactory / ServiceFactory / DatabaseManager(单例) / Validator / 异常体系
```

| 设计模式 | 落地位置 | 用途 |
|----------|----------|------|
| 单例 Singleton | `DatabaseManager`、`ServiceFactory` | 全局唯一数据库管理与 Service 实例缓存 |
| 工厂 Factory | `DaoFactory`、`ServiceFactory` | 集中创建 DAO/Service，解耦调用方与实现 |
| 策略 Strategy | `ItemService.searchOnSale` + `strategy/` | 分类 / 关键词 / 价格区间 / 组合筛选自由组合 |
| 观察者 Observer | `ItemService` ↔ `CreditAdjustObserver` | 物品下架时自动扣减发布者信用分 |

其他实践：三层异常包装（`SQLException → DaoException → BusinessException → GUI 友好提示`）、输入校验（`Validator`）、全部 SQL 参数化防注入、DAO/Service 统一日志、Maven 打包交付、JUnit 单元测试与集成测试。

---

## 十、文档

| 文档 | 说明 |
|------|------|
| [docs/需求规格说明书.md](docs/需求规格说明书.md) | 角色、功能需求、非功能需求 |
| [docs/数据库设计.md](docs/数据库设计.md) | 表结构、ER 关系、完整建表 SQL |
| [docs/模块化划分.md](docs/模块化划分.md) | 各包与类的职责划分 |
| [docs/UML类图.puml](docs/UML类图.puml) | PlantUML 类图源码 |
| [docs/时序图.puml](docs/时序图.puml) | PlantUML 核心流程时序图源码 |
| [docs/课程设计报告.md](docs/课程设计报告.md) | 完整课程设计报告（架构、实现、测试、总结） |
| [docs/部署使用说明书.md](docs/部署使用说明书.md) | 部署、使用与常见问题排查 |
| [AGENTS.md](AGENTS.md) | 项目开发规范（代码风格、命名、提交规范等） |

---

## 十一、常见问题

| 问题 | 现象 | 解决方法 |
|------|------|----------|
| Java 版本过低 | `UnsupportedClassVersionError`（class file version 65.0） | 安装 JDK 21+，设置 `JAVA_HOME` 后运行 `run.bat` |
| 找不到 `schema.sql` | 启动报"schema.sql 文件未找到" | 确保 `schema.sql` 与 jar（或 `lowcarbon.db`）在同一目录 |
| 数据库被锁定 | `SQLiteException: database is locked` | 关闭所有 LowCarbon 窗口 / 结束残留 `java.exe` 后重启 |
| 想重置数据 | — | 删除运行目录下的 `lowcarbon.db`（及 `-shm`/`-wal`）后重启，会自动重新建表并恢复预置分类 |
| 想更换数据库位置 | — | `java -Dlowcarbon.db.path=D:\data\lowcarbon.db -jar ...` |
| 图片目录清理 | — | 删除 `images/items/` 下对应 UUID 文件即可；数据库记录与界面展示随之失效，可在编辑页重新上传或移除 |
| 忘记管理员入口 | 侧边栏不显示"管理员后台" | 将账号 `role` 改为 `ADMIN` 后重新登录 |

更多排查见 [docs/部署使用说明书.md](docs/部署使用说明书.md)。

---

## 十二、版本信息

- 当前版本：v1.0.0（fat-jar 约 13.29 MB）
- JDK 目标版本：21 LTS
- SQLite JDBC：3.45.1.0
- Thumbnailator：0.4.20
- JUnit：4.13.2
- 最后更新：2027-01-02
