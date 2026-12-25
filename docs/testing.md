# 测试计划、执行记录与缺陷分析

## 1. 测试策略

采用 JUnit 5 编写自动化测试，分为实体 / 值对象单元测试和带真实命令流程的集成测试两层。

- **单元测试**：直接构造 `Item`、`Room`、`Player`、`Command`、`CommandWords`、`Parser`，验证正常路径、边界值和异常输入。
- **集成测试**：通过包级构造器向 `Game` 注入脚本化 `Scanner`、内存 `PrintStream` 和固定种子的 `Random`，执行真实的 `processCommand()` / `play()` 流程，并检查输出文本、玩家状态、房间状态和随机放置结果。
- **手工验收**：通过 Maven 编译项目后以真实 `Main` 入口运行交互脚本，确认控制台体验与自动测试一致。

测试不读取控制台、不写在线仓库、不访问网络业务服务；运行结果可重复。

## 2. 环境与命令

- 日期：2026-12-25
- 操作系统：Windows
- Java：Eclipse Temurin 21.0.13.1 LTS（Maven 编译 release 目标为 17）
- 构建：Maven 3.9.16；仓库自带 Maven Wrapper 3.4.0
- 测试框架：JUnit Jupiter 5.11.4、Maven Surefire 3.5.2

在项目根目录执行：

```powershell
.\mvnw.cmd clean test
```

## 3. 用例设计概览

| 测试类 | 数量 | 主要覆盖内容 |
|---|---:|---|
| `CommandTest` | 3 | 命名命令与可选参数、未知命令、无参数判断 |
| `CommandWordsTest` | 4 | 九个合法命令、非法 / 空值、不可变列表、帮助输出 |
| `ParserTest` | 6 | 大小写与空白规范化、多余单词忽略、未知 / 空行 / EOF、注入输出 |
| `ItemTest` | 3 | 字段规范化、名称与描述校验、重量边界与非法浮点值 |
| `RoomTest` | 6 | 大小写不敏感出口、任意数量与同名物件、重量合计、查找与移出、完整描述、非法参数 |
| `PlayerTest` | 8 | 初始状态、构造校验、负重上限、浮点边界、查找丢弃、全部丢弃、扩容、位置历史回退 |
| `GameTest` | 16 | 原命令回归、九个处理器输出、移动与多级回退、查看、房间 / 库存报告、拾取及超重、丢弃及全部丢弃、吃饼干与永久扩容、随机位置可注入、未知命令与退出 |
| **合计** | **46** | 覆盖新增功能的主要正常、边界和失败路径 |

各测试类位于项目根 `test/cn/edu/whut/sept/zuul/`，测试方法与生产类方法同名分层，便于按功能追踪。

## 4. 首次执行：发现测试预期错误

首次运行 `mvn test`：共执行 46 项，**45 项通过、1 项失败**。

失败用例：`GameTest.takeRejectsOverweightAndKeepsBothLocationsConsistent`。

- 原测试先让玩家携带 `map`（0.5 kg）再携带 `laptop`（4.5 kg），此时背包已达到 5.0 kg，剩余容量实际是 **0.0 kg**。
- 测试却错误地期待提示中的剩余容量为 0.5 kg。生产代码的容量计算与拒绝超重行为均正确。
- 修正方式：该用例改为不先拿 `map`，只携带 `laptop`（4.5 kg）后尝试拿 `battery`（1.0 kg），此时剩余 0.5 kg、预计超重 0.5 kg，与提示一致；同时保留原库存、重量和物件位置一致性断言。

这次失败属于**测试预期计算错误**，不是生产缺陷；失败日志和修正依据保留在此，避免把首次失败记录为“从未出错”。

## 5. 最终自动测试结果

```text
Tests run: 46, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

| 测试类 | 执行数 | 通过 | 失败 / 错误 / 跳过 |
|---|---:|---:|---:|
| CommandTest | 3 | 3 | 0 |
| CommandWordsTest | 4 | 4 | 0 |
| GameTest | 16 | 16 | 0 |
| ItemTest | 3 | 3 | 0 |
| ParserTest | 6 | 6 | 0 |
| PlayerTest | 8 | 8 | 0 |
| RoomTest | 6 | 6 | 0 |
| **合计** | **46** | **46** | **0** |

执行入口包含 Maven Wrapper；除自动化测试外，构建还成功将源码按 Java 17 目标编译。

## 6. 手工验收记录

通过真实 `Main` 入口输入以下脚本：

```text
help
look
go east
take notebook
items
back
drop notebook
go south
take laptop
items
quit
```

观察结果：

1. 欢迎信息及起始房间 `outside` 的位置、出口、`map` 的重量正确显示。
2. `help` 列出全部九个命令；`look` 单独重显当前位置与物件。
3. `go east` 进入报告厅；`take notebook` 后报告厅剩余物件和背包中 `notebook` 同时正确显示；`items` 给出房间总重与库存总重。
4. `back` 返回 `outside`；`drop notebook` 将笔记本放回当前房间，库存恢复为空。
5. 从 `outside` 执行 `go south` 到达实验室，`take laptop` 成功，背包总重 4.500 kg、剩余容量 0.5 kg。
6. 输入 `quit` 后程序正常输出告别语并以退出码 0 结束。

随机种子未固定的这一次手工运行中，魔法饼干出现在报告厅，说明随机放置真实生效；自动测试另用固定种子和可注入随机源验证其位置分布与数量确定性。

## 7. 未纳入自动化测试的范围

- 未做压力测试、性能基准测试或图形界面测试：本任务为基本控制台实现，没有相关验收要求。
- 未在每个操作系统上实际运行：仅验证当前 Windows 环境；Maven 编译目标为 Java 17 字节码，POSIX 启动脚本 `mvnw` 未在本机执行。
- 没有覆盖率工具计量；使用需求到测试用例的可追溯矩阵和关键边界断言衡量覆盖，不声称达到某个未经测量的覆盖率百分比。
