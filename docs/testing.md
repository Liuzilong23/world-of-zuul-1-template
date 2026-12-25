# 测试计划、执行记录与缺陷分析

## 1. 测试策略

采用 JUnit 5 编写自动化测试，覆盖领域规则、控制台命令流程、图形界面控制器与简体中文本地化；另对真实 Swing 界面进行有窗口的冒烟验收。

- **实体 / 值对象单元测试**：直接构造 `Item`、`Room`、`Player`、`Command`、`CommandWords`、`Parser`，验证正常路径、边界值和异常输入。
- **游戏流程集成测试**：向 `Game` 注入脚本化 `Scanner`、内存 `PrintStream` 和固定种子 `Random`，驱动真实的 `processCommand()` / `play()`，检查输出文本、玩家状态、房间状态和随机放置结果。
- **图形界面控制器测试**：`GameSession` 不创建窗口，测试向它逐行提交文本，断言返回的显示文本、玩家状态、结束标志、非法输入处理和多会话独立性。
- **本地化集成测试**：以 `GameText.CHINESE` 创建固定种子的 `GameSession`，提交“查看”“前往 东”“拾取 地图”“丢弃 全部”等中文命令，断言中文房间、物品、提示、错误、超重数值、帮助与退出文本；同时验证默认英文测试全部保持通过。
- **图形界面冒烟 / 交互验收**：执行可执行 jar 确认 Swing 窗口启动并响应；另通过实际 Swing 组件的事件线程点击按钮，观察地图高亮、侧栏库存、容量进度条和活动记录同步变化。
- **控制台手工验收**：从真实 `Main` 入口输入脚本，确认终端交互与自动测试一致。

测试不访问网络业务服务；纯逻辑自动测试可重复，不依赖真实终端。首次全部逻辑测试为 46 项，增加 GUI 迭代后为 57 项，增加简体中文本地化测试后为 63 项。

## 2. 环境与命令

- 日期：2026-12-25（GUI 与汉化迭代于下午进行）
- 操作系统：Windows
- Java：Eclipse Temurin 21.0.13.1 LTS（Maven 编译 release 目标为 17）
- 构建：Maven 3.9.16；仓库自带 Maven Wrapper 3.4.0
- 测试框架：JUnit Jupiter 5.11.4、Maven Surefire 3.5.2
- GUI：Java 内置 Swing / AWT，无额外第三方依赖；Nimbus 外观；默认简体中文，原英文控制台保留

在项目根目录执行：

```powershell
.\mvnw.cmd clean verify
# 生成并启动可执行 GUI jar
java -jar target\world-of-zuul-1.0.0.jar
```

## 3. 用例设计概览

| 测试类 | 数量 | 主要覆盖内容 |
|---|---:|---|
| `CommandTest` | 3 | 命名命令与可选参数、未知命令、无参数判断 |
| `CommandWordsTest` | 4 | 九个合法命令、非法 / 空值、不可变列表、帮助输出 |
| `ParserTest` | 8 | 大小写与空白规范化、多余单词、未知 / 空行 / EOF、注入输出；GUI 调用的 `parseLine` 无提示解析及 null 拒绝 |
| `ItemTest` | 3 | 字段规范化、名称与描述校验、重量边界与非法浮点值 |
| `RoomTest` | 7 | 大小写不敏感出口、任意数量与同名物件、重量合计、查找与移出、完整描述、非法参数；有序只读出口方向供 GUI 使用 |
| `PlayerTest` | 8 | 初始状态、构造校验、负重上限、浮点边界、查找丢弃、全部丢弃、扩容、位置历史回退 |
| `GameTest` | 16 | 原命令回归、九个处理器输出、移动与多级回退、查看、房间 / 库存报告、拾取及超重、丢弃、魔法饼干、随机位置可注入、未知命令与退出 |
| `GameSessionTest` | 8 | 图形界面控制器的初始房间显示、命令规范化、错误文本与状态不变、拾取/丢弃/扩容/结束、结束后忽略输入、会话独立性、随机源注入 |
| `ChineseLocalizationTest` | 6 | 中文房间/物品/出口视图、中文指令流程、错误与边界提示、魔法饼干与超重、帮助/退出、中英文命令词兼容 |
| **合计** | **63** | 覆盖原功能、三项扩充、重构、GUI 控制层及中文本地化的主要正常、边界和失败路径 |

测试类位于项目根 `test/cn/edu/whut/sept/zuul/`。`GameSessionTest` 与生产类同包，可把受控 `Random` 注入包级构造器，并直接观察 `Player` 状态，但不创建任何 Swing 窗口。

## 4. 缺陷与测试预期修正记录

### 4.1 第一轮：控制台实现

首次运行 `mvn test`：共 46 项，**45 项通过、1 项失败**。

失败用例：`GameTest.takeRejectsOverweightAndKeepsBothLocationsConsistent`。

- 原测试先让玩家携带 `map`（0.5 kg）再携带 `laptop`（4.5 kg），此时背包已达 5.0 kg，剩余容量实际是 **0.0 kg**。
- 测试却错误地期待提示中的剩余容量为 0.5 kg。生产代码的容量计算与拒绝超重行为正确。
- 修正：该用例改为只携带 `laptop`（4.5 kg）后尝试拿 `battery`（1.0 kg），剩余 0.5 kg、预计超重 0.5 kg，与提示一致；保留库存、重量和物件位置一致性断言。重跑 46/46 通过。

这是**测试预期计算错误**，不是生产缺陷。

### 4.2 第二轮：增加图形界面

首次加入 GUI 测试运行 `mvnw.cmd clean test`：共 57 项，**56 项通过、1 项失败**。

失败用例：`GameSessionTest.honorsInjectedRandomSourceForMagicCookie`。

- 测试把魔法饼干放到第 5 个房间 `office`，却在新会话仍在 `outside` 时直接执行 `take cookie` 并期待成功；是测试的前置位置遗漏，不是拾取规则错误。
- 修正：对 `fixedLast` 会话只断言饼干确实位于 `office`、`outside` 没有饼干；另用种子 0 时饼干位于起始房间 `outside` 的 `defaultSeed` 会话，先 `take cookie` 再断言成功和库存 1 件。重跑 57/57 通过。

### 4.3 UI 布局调整记录

初次自渲染发现侧栏被 JViewport 按过长文本撑宽，导致出口按钮右侧和“Go West”下缘被裁剪。调整：显式约束侧栏首选宽度；出口改为纵向满宽布局；列表按钮统一 42 像素高度并按实际首选高度计算容器尺寸；位置富文本宽度改为 290 像素。重新自渲染及检查组件边界后，所有侧栏按钮位于可视区域内且不再重叠。

### 4.4 第三轮：中文汉化

`GameText` 初次加入后，`javadoc -Xdoclint:all -Werror` 报告 29 处单行 `/** @return ... */` 缺少描述，补充职责句后通过。英文 57 项回归测试先行全部通过，再加入 6 项中文本地化测试后一次运行 63/63 通过；实际中文界面自渲染确认微软雅黑字体、中文按钮、地图标签、日志与进度条正常显示。`GameText.CHINESE` 仅改变面向用户的文本与输入别名，领域命令、重量、随机、状态机均由原逻辑处理。

## 5. 最终自动测试结果

```text
Tests run: 63, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

| 测试类 | 执行数 | 通过 | 失败 / 错误 / 跳过 |
|---|---:|---:|---:|
| CommandTest | 3 | 3 | 0 |
| CommandWordsTest | 4 | 4 | 0 |
| ParserTest | 8 | 8 | 0 |
| ItemTest | 3 | 3 | 0 |
| RoomTest | 7 | 7 | 0 |
| PlayerTest | 8 | 8 | 0 |
| GameTest | 16 | 16 | 0 |
| GameSessionTest | 8 | 8 | 0 |
| ChineseLocalizationTest | 6 | 6 | 0 |
| **合计** | **63** | **63** | **0** |

执行入口为 Maven Wrapper。`mvnw.cmd clean verify` 成功编译 15 个生产源文件（新增 `GameText`）、9 个测试文件、执行全部测试并打包 `target/world-of-zuul-1.0.0.jar`；`javac -Xlint:all -Werror` 与 `javadoc -Xdoclint:all -Werror` 均无警告。jar 的 `META-INF/MANIFEST.MF` 中 `Main-Class` 为 `cn.edu.whut.sept.zuul.GuiMain`，默认启动简体中文图形界面；原 `Main` 仍为英文控制台入口。

## 6. 手工验收记录

### 6.1 控制台版本（第一轮）

通过真实 `Main` 入口输入：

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

观察结果：欢迎与起始 `outside` 物件正确；help 列出九命令；`go east`、`take notebook`、`back`、`drop notebook`、`go south`、`take laptop`、`items` 的房间与库存总重同步正确；输入 quit 后退出码 0。该次随机运行中魔法饼干出现在报告厅，说明随机放置真实生效；自动测试另用固定种子和可注入随机源验证数量与位置可重复。

### 6.2 简体中文 Swing 图形界面（第二轮实现并汉化）

构建并执行 `java -jar target\world-of-zuul-1.0.0.jar` 后出现标题为 `World of Zuul · 校园探险（汉化版）` 的独立窗口，进程响应正常。界面截图：

- 初始界面：[`docs/images/gui-initial.png`](images/gui-initial.png)
- 操作后的界面：[`docs/images/gui-playing.png`](images/gui-playing.png)

在真实 Swing 组件树中通过 EDT 依次触发 `拾取 地图`、`向南走`、`拾取 笔记本电脑`、`物品`：

1. 位置文本从 `你位于大学正门外。` 变为 `你位于计算机实验室里。`；地图高亮从“大学正门”移到“计算机实验室”，出边标签变为“北”“东”，其余连线变暗。
2. 左侧出口按钮由“向东走 / 向南走 / 向西走”更新为“向北走 / 向东走”；房间物件列表显示 `拾取 电池 · 1.0 kg` 与 `拾取 魔法饼干 · 0.2 kg`；背包显示 `丢弃 地图 · 0.5 kg`、`丢弃 笔记本电脑 · 4.5 kg` 和“全部丢弃”。
3. 执行“物品”后活动记录显示房间物品总重 1.2 kg、背包总重 5.0 kg、负重上限 5.0 kg、剩余容量 0.0 kg；容量进度条达到 100%，“吃魔法饼干”因背包没有饼干而禁用，“回退”在历史非空时可用。
4. 界面日志为真实 `GameSession` 中文返回文本，操作按钮通过中文别名进入同一 `Parser`/`Game` 管线；没有出现丢字、越界或控件重叠。英文控制台 `Main` 的输出由既有英文测试继续验证。

自动测试不启动真实 JFrame，原因是无桌面 CI 环境无法创建窗口；Swing 控制层由 `GameSessionTest` 覆盖，窗口装配、样式与实际事件接线由上述 Windows GUI 冒烟验收覆盖。

## 7. 未纳入自动化测试的范围

- 未做压力测试或性能基准；没有覆盖率工具计量，使用需求到测试用例的可追溯和边界断言衡量覆盖，不宣称未经测量的覆盖率百分比。
- GUI 自渲染验收只在当前 Windows + Temurin JDK 21 + Nimbus 环境进行，未在 Linux/macOS 桌面验证不同字体与 L&F；Nimbus 缺失时代码保留平台默认外观。
- 未实现 README 其他可选方向（网络多人、数据库持久化）；目前包含原英文控制台、三项核心功能扩充、第四项可选图形界面以及其简体中文版本。
