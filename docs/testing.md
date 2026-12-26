# 测试计划、执行记录与缺陷分析

## 1. 测试策略

采用 JUnit 5 编写自动化测试，覆盖领域规则、控制台命令流程、图形界面控制器、简体中文本地化与三校区扩展地图；另对真实 Swing 界面进行有窗口的冒烟验收，并用真实 `Main` 捕获文字版交互记录。

- **实体 / 值对象单元测试**：直接构造 `Item`、`Room`、`Player`、`Command`、`CommandWords`、`Parser`，验证正常路径、边界值和异常输入。
- **游戏流程集成测试**：向 `Game` 注入脚本化 `Scanner`、内存 `PrintStream` 和固定种子 `Random`，驱动真实的 `processCommand()` / `play()`，检查输出文本、玩家状态、房间状态和随机放置结果。
- **图形界面控制器测试**：`GameSession` 不创建窗口，测试向它逐行提交文本，断言返回的显示文本、玩家状态、结束标志、非法输入处理和多会话独立性。
- **本地化集成测试**：以 `GameText.CHINESE` 创建固定种子的 `GameSession`，提交“查看”“前往 东”“拾取 地图”“丢弃 全部”等中文命令，断言中文房间、物品、提示、错误、超重数值、帮助与退出文本；同时验证默认英文测试全部保持通过。
- **三校区地图与文字流程测试**：`CampusMapTest` 验证43地点数量/片区/双语地标/反向出口/全图BFS可达/物品分布/随机唯一魔法饼干/中英文文字导览；`CampusGameTest` 用真实 `play()`、中文 `Parser` 和脚本从南院南门跨鉴湖走到东院图书馆，验证24地点探索进度、地图命令与回退记录、英文 `map` 和原物件命令。
- **三校区可视化测试**：`CampusGuiTest` 验证 `GameSession` 新构造器驱动同一三校区 Game 的查看/移动/地图/回退/拾取；地标短标签；以及 `CampusMapPainter` 离屏渲染43节点产生片区配色、金色当前节点和亮蓝当前出口。真实 `ZuulFrame` 通过 `UiSnapshot`/`UiFlowCapture` 实际按钮点击检查由南院南门→鉴湖大门的八个步骤并截图。
- **图形界面冒烟 / 交互验收**：执行可执行 jar 确认 Swing 窗口启动并响应；另通过实际 Swing 组件的事件线程点击按钮，观察地图高亮、侧栏库存、容量进度条和活动记录同步变化。
- **控制台手工验收**：从真实 `Main` 入口输入脚本，确认终端交互与自动测试一致。

测试不访问网络业务服务；纯逻辑自动测试可重复，不依赖真实终端。首次全部逻辑测试为 46 项，增加 GUI 迭代后为 57 项，增加简体中文本地化测试后为 63 项，第四轮三校区文字地图新增12项后为75项，接入43地标可视化新增3项后为 **89 项**。

## 2. 环境与命令

- 日期：2026-12-25 至 2026-12-26（第四轮三校区文字地图于26日上午完成）
- 操作系统：Windows
- Java：Eclipse Temurin 21.0.13.1 LTS（Maven 编译 release 目标为 17）
- 构建：Maven 3.9.16；仓库自带 Maven Wrapper 3.4.0
- 测试框架：JUnit Jupiter 5.11.4、Maven Surefire 3.5.2
- 入口：默认可执行 jar 为中文三校区文字交互 `Main`（`--english` 可选英文）；经典 Swing 界面 `GuiMain` 保留作原五房间中文演示。无新增运行时依赖。

在项目根目录执行：

```powershell
.\mvnw.cmd clean verify
# 生成并启动默认可执行 jar（三校区文字探索）
java -jar target\world-of-zuul-1.0.0.jar

# 旧五房间经典中文图形界面（显式入口）
java -cp target\world-of-zuul-1.0.0.jar cn.edu.whut.sept.zuul.GuiMain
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
| `CampusMapTest` | 9 | 43地点/五片区数量、官方地标名、双向四向出口、全图可达、原七物件分布、随机唯一饼干、双语地标说明、中英文地图渲染 |
| `CampusGameTest` | 4 | 真实中文Parser与地图到访/回退、南院→鉴湖→西院→东院24地点脚本、英文map、原拿取/物品命令在新地图有效 |
| `CampusGuiTest` | 3 | 新地图图形会话、地标短标签压缩、离屏绘制多色地图/金色当前节点/亮蓝出口 |
| **合计** | **89** | 覆盖原功能、三项扩充、重构、GUI 控制层、中文化、三校区文字及43节点可视化正常/边界路径 |

测试类位于项目根 `test/cn/edu/whut/sept/zuul/`。`GameSessionTest` 与生产类同包，可把受控 `Random` 注入包级构造器，并直接观察 `Player` 状态，但不创建任何 Swing 窗口。`CampusMapTest` 直接构造 `CampusMap` 检查静态结构和真实双向关系；`CampusGameTest` 注入 UTF-8 脚本/内存输出驱动真实 `Game.play()`，不模拟输出文本。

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

### 4.5 第四轮：三校区文字地图

新增 `地图`/`map` 第十个命令后，第一次回归有2项预期断言失败：`CommandWordsTest` 的旧命令表没有 `map`，`GameTest.helpListsEveryLegalCommand` 的精确帮助串仍为九命令；这是有意的接口扩充，更新断言为十命令后旧回归恢复。首次加入12项新测试共75项时又有2项失败：中文脚本路线仍按草稿假设从飞马广场向东可到德生楼，但实际图中该出口未连接而停在腾飞楼；同时英文房间描述测试要求“You are at …”。修正：把德生楼西侧出口接到飞马广场并调整脚本，英文地点描述前加 `at ` 使其成为自然的方位短语，并更新断言；重跑75/75通过。这里保留的是开发中的真实规则修正，没有通过放宽核心断言来掩盖产品问题。

严格质量门：`javac -Xlint:all -Werror`、`javadoc -Xdoclint:all -Werror` 对全部16个生产源文件（新增 `CampusMap`）均退出0。真实 `Main` 的UTF-8脚本记录显示中文字体、框线、中英文地标/出口可读，无缺字；旧63项回归与12项新测试全绿。

## 5. 最终自动测试结果

```text
Tests run: 89, Failures: 0, Errors: 0, Skipped: 0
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
| CampusMapTest | 8 | 8 | 0 |
| CampusGameTest | 4 | 4 | 0 |
| CampusGuiTest | 3 | 3 | 0 |
| **合计** | **89** | **89** | **0** |

执行入口为 Maven Wrapper。`mvnw.cmd clean verify` 成功编译17个生产源文件（新增 `CampusMap` 与 `CampusMapPainter`）、12个测试文件、执行全部测试并打包 `target/world-of-zuul-1.0.0.jar`；`javac -Xlint:all -Werror` 与 `javadoc -Xdoclint:all -Werror` 均无警告。jar 的 `META-INF/MANIFEST.MF` 中 `Main-Class` 为 `cn.edu.whut.sept.zuul.GuiMain`，**默认可视化版直接显示43地标三校区界面**；纯文字可显式 `java -cp target\classes cn.edu.whut.sept.zuul.Main [--english]`。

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

### 6.2 简体中文 Swing 图形界面（第二轮实现并汉化，现为经典保留入口）

第二轮执行 jar 打开标题为 `World of Zuul · 校园探险（汉化版）` 的独立窗口；第四轮后显式执行 `java -cp target\world-of-zuul-1.0.0.jar cn.edu.whut.sept.zuul.GuiMain` 仍打开该五房间经典窗口，进程响应正常。界面截图：

- 初始界面：[`docs/images/gui-initial.png`](images/gui-initial.png)
- 操作后的界面：[`docs/images/gui-playing.png`](images/gui-playing.png)

在真实 Swing 组件树中通过 EDT 依次触发 `拾取 地图`、`向南走`、`拾取 笔记本电脑`、`物品`：

1. 位置文本从 `你位于大学正门外。` 变为 `你位于计算机实验室里。`；地图高亮从“大学正门”移到“计算机实验室”，出边标签变为“北”“东”，其余连线变暗。
2. 左侧出口按钮由“向东走 / 向南走 / 向西走”更新为“向北走 / 向东走”；房间物件列表显示 `拾取 电池 · 1.0 kg` 与 `拾取 魔法饼干 · 0.2 kg`；背包显示 `丢弃 地图 · 0.5 kg`、`丢弃 笔记本电脑 · 4.5 kg` 和“全部丢弃”。
3. 执行“物品”后活动记录显示房间物品总重 1.2 kg、背包总重 5.0 kg、负重上限 5.0 kg、剩余容量 0.0 kg；容量进度条达到 100%，“吃魔法饼干”因背包没有饼干而禁用，“回退”在历史非空时可用。
4. 界面日志为真实 `GameSession` 中文返回文本，操作按钮通过中文别名进入同一 `Parser`/`Game` 管线；没有出现丢字、越界或控件重叠。英文控制台 `Main` 的输出由既有英文测试继续验证。

自动测试不启动真实 JFrame，原因是无桌面 CI 环境无法创建窗口；Swing 控制层由 `GameSessionTest` 覆盖，窗口装配、样式与实际事件接线由上述 Windows GUI 冒烟验收覆盖。

### 6.3 武汉理工大学三校区文字地图（第四轮）

用真实 `java -cp target\classes cn.edu.whut.sept.zuul.Main` 输入中文脚本，通过真实 UTF-8 捕获：`地图` 输出五片区导览、当前标记与探索计数；`前往 北` 到厚德楼显示新地标说明；一路向北至心至楼、博学广场，向东到大创园拾取4.5 kg 笔记本电脑，再向北穿南湖地下通道，经鉴湖大门、鉴湖到北教一按 `地图`，显示真实“已探索 10 / 43 个地点”与各片区到访标记。另 `CampusGameTest.scriptedWalkConnectsAllThreeCampusesThroughParser` 从南门连续23次移动走到东院图书馆，检查24/43，覆盖南湖→鉴湖→马房山西院→马房山广场→东院全部三段；实际输出包含“你位于心至楼（南湖图书馆）。”“你位于爱特楼（IT楼）。”“你位于飞马广场。”“你位于东院图书馆。”等。

文字流程图例：`●` 当前、`○` 已到访、`·` 未到访；探索记录只增不减，按 `回退` 不减少已访问。`地图` 可任意时刻查看，额外参数被忽略；帮助列出十个命令。英文 `--english` 仍使用英文地标/提示/地图，中文旧五房间规则测试保持通过。`GuiMain` 现已接入三校区可视化，见6.4。

### 6.4 三校区可视化界面（默认入口）

视觉问题反馈后把 `GuiMain` 的 `ZuulFrame` 接到 `GameSession(Random, GameText.CHINESE, CampusMap)`：窗口1540×1000，上方 `MapPanel` 用 `CampusMapPainter` 分五张彩色卡片展示全部43节点，金色当前节点、亮蓝出口线和“北/南/东/西”圆形方向标，下方保留查看/回退/物品/帮助/新游戏/退出快捷按钮、日志与中文输入框，左侧显示当前地标名称/长说明、可点击出口按钮、物品、背包与负重。`UiSnapshot` 自渲染初态显示南院南门金色、到厚德楼（北）与南湖体育中心（西）两条亮蓝连线；`UiFlowCapture` 通过真实 JButton `doClick()` 依次执行 `拾取地图→北×4→东→拾取笔记本电脑→北→北`，最终位于鉴湖大门：画面金节点移到鉴湖大门，三条亮蓝出口线/方向标显示向北到雅苑食堂、向南地下通道、向西鉴湖，侧栏显示当前位置、出口、房间无物、背包地图/笔记本电脑共5.0kg（100%），日志真实记录到达与地标。实拍保存为 `docs/images/campus-gui-initial.png` 与 `campus-gui-active.png`。这是同一43地点模型的可视化，不是另外五房间地图。

## 7. 未纳入自动化测试的范围

- 未做压力测试或性能基准；没有覆盖率工具计量，使用需求到测试用例的可追溯和边界断言衡量覆盖，不宣称未经测量的覆盖率百分比。
- GUI 自渲染验收只在当前 Windows + Temurin JDK 21 + Nimbus 环境进行，未在 Linux/macOS 桌面验证不同字体与 L&F；Nimbus 缺失时代码保留平台默认外观。
- 三校区地图是依据公开官方命名方案简化的文字探索示意，不是精确 GIS/测绘，没有距离、实时公交/校车、导航路径规划；公开资料可能调整，真实出行以学校官网与现场为准。只完成四个基本方向与文字交互，未把新地图同步到旧五房间经典 Swing 地图面板。
- 未实现 README 其他可选方向（网络多人、数据库持久化）；目前包含原英文控制台/中文三校区文字版、三项核心功能扩充、第四项可选图形界面、汉化以及三校区文字地图。


## 8. 第五轮：校园大逃亡玩法（2026-12-26 晚）

新增 `CampusAdventureTest` 10项：15格体力、每步-1与食物+10封顶、每5步空食堂补货、书包+5且超重不可丢、三套零件自动合成三台并获胜、非移动命令不触发老师、老师每步到玩家距离严格减少1的主动追捕/双向捕捉/护盾、暂停怀表/传送门距离/调虎离山、八种魔法物品重量与效果。总测试78→88全部通过；严格 javac/javadoc -Werror 通过；GUI截图与完整说明见 `docs/GAME_GUIDE.md`、`docs/images/adventure-gui.png`。


### 8.1 追捕与图形操作复核

用户反馈后把 `chooseTeacherRoom` 改为只在所有合法出口中选择到玩家图距离最小者，验证两位老师每步距离严格减少1；更新脚本集成测试为老师追到鉴湖食堂的真实失败路径。GUI 为每件背包物品绘制独立卡片，含“吃/使用”及“丢弃”按钮（被动/不可用物品禁用）并直接提交现有命令；启动自动展示完整新手帮助对话框，工具栏常有“游戏帮助”。88项测试通过、严格 javac/javadoc 通过。


### 8.2 出口密度与报告定稿

用户要求增加逃跑方向，`CampusMap` 在原有51条无向通道基础上加入29条游戏平衡捷径，合计80条；`CampusMapTest.everyRoomHasThreeOrFourExitsWithSeventyThirtyBalance` 验证43处地点全部为31处四向、12处三向（没有<3或>4），72.1%/27.9%是与70/30最接近的奇偶可行分配。按新地图同步调整了老师追捕脚本及GUI出口回归；总测试89项全部通过，默认GUI和纯文字入口仍共用同一图。
