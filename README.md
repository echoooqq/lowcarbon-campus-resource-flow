# 低碳校园资源循环流转桌面系统交付材料

按课程要求第 1—6 项整理。提交时使用根目录的 `提交材料.zip`，或选择以下六个编号目录。

| 序号 | 交付物 | 具体位置 |
|---|---|---|
| 1 | 课程设计报告及 UML | [01_课程设计报告/课程设计报告.md](01_课程设计报告/课程设计报告.md) |
| 2 | 完整 Maven 源码工程 | [02_完整源代码工程/](02_完整源代码工程/)；入口为 pom.xml |
| 3 | JUnit 测试用例与结果 | [03_JUnit测试用例/](03_JUnit测试用例/) |
| 4 | SQLite 初始化脚本 | [04_数据库初始化脚本/schema.sql](04_数据库初始化脚本/schema.sql) |
| 5 | 可执行 Jar 和启动脚本 | [05_Jar交付包/](05_Jar交付包/)；Windows 运行 run.bat |
| 6 | 用户部署使用说明书 | [06_用户部署使用说明书/用户部署使用说明书.md](06_用户部署使用说明书/用户部署使用说明书.md) |

报告同时附有需求、模块、数据库和设计模式说明，UML 提供 `.puml` 源文件与 `.png` 图片。
JUnit 源码同时保留在 Maven 标准目录 `02_完整源代码工程/src/test/java/`，第 3 项是便于检查的副本。
运行需要 Java 21 与桌面环境，交付包不包含 Java 运行环境或业务数据库。

## 当前文件的绝对路径

```text
/root/operating_system/lowcarbon-campus-resource-flow-main/01_课程设计报告/课程设计报告.md
/root/operating_system/lowcarbon-campus-resource-flow-main/02_完整源代码工程/pom.xml
/root/operating_system/lowcarbon-campus-resource-flow-main/03_JUnit测试用例/src/test/java/
/root/operating_system/lowcarbon-campus-resource-flow-main/04_数据库初始化脚本/schema.sql
/root/operating_system/lowcarbon-campus-resource-flow-main/05_Jar交付包/lowcarbon-system.jar
/root/operating_system/lowcarbon-campus-resource-flow-main/06_用户部署使用说明书/用户部署使用说明书.md
```

## 维护

在第 2 项执行 `mvn test` 和 `mvn package`，再执行
`python3 scripts/package-delivery.py` 同步测试副本、运行包及提交 ZIP。
本地 `.archive/` 保存整理前备份、原型、旧运行数据和开发工具；该目录不属于提交材料。
