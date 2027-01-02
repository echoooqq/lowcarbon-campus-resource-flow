# 低碳校园资源循环流转系统

Java 21 + Swing + SQLite 桌面应用，版本 1.1.0。

## 目录

```text
pom.xml                   Maven 配置与打包入口
schema.sql                SQLite 初始化脚本，同时嵌入 Jar
src/main/java/            主程序
src/test/java/            JUnit 4 用例
src/assembly/dist.xml     运行包定义
docs/                     部署说明
scripts/                  构建、交付同步和 Jar 启动检查
run.bat / run.ps1 / run.sh 启动脚本
```

## 构建

准备 JDK 21 和 Maven 3.9+，在当前目录执行：

```sh
mvn test
mvn package
```

首次下载依赖需要网络。构建输出为 `target/lowcarbon-system-jar-with-dependencies.jar`、
`target/dist/` 和 `target/dist.zip`。Jar 包含主程序、依赖与内置数据库脚本。

当前工作区还可用 `./scripts/build.sh package`，脚本会优先寻找上级归档区的本机工具；
复制工程到其他电脑后使用标准 Maven 命令即可，无需归档区。

## 运行

Windows 运行 `run.bat`，Linux/macOS 执行 `./run.sh`。
也可进入 `target/dist/` 后执行 `java -jar lowcarbon-system.jar`。
运行需要 Java 21 和桌面环境，不需要 Maven。首次运行自动建库，不预置业务账号。

正式使用时将 `target/dist/` 复制到其他可写目录，避免 `mvn clean` 删除其中的运行数据。
备份需要同时保留数据库和图片目录。具体操作见 `docs/部署使用说明书.md`。

## 测试与交付

JUnit 用例在 `src/test/java/`，真实 SQLite 测试和集成测试使用独立测试库。
`target/surefire-reports/` 保存运行结果。可在 Linux + Xvfb 环境运行
`python3 scripts/verify-jar.py` 检查 Jar 脱离源码目录启动与内置脚本初始化。

在本次六项交付目录中运行 `python3 scripts/package-delivery.py`，可将最终构建、测试结果、
初始化脚本和使用说明同步到第 3—6 项，并生成完整提交 ZIP。
该同步脚本针对本次交付目录布局，不是编译或运行程序的前提。
