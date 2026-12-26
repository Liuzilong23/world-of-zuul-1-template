# 软件工程实践（一）个人实践报告

- 项目：World of Zuul 文本冒险游戏
- 个人仓库：<https://github.com/Liuzilong23/world-of-zuul-1-template>
- 基线提交：`9c68839`（继承自 `wutaise/world-of-zuul-1-template`）
- 实践日期：2026-12-25
- 开发语言与平台：Java 17 编译目标、JDK 21 运行与验证；Windows

## 摘要

本实践在保留 World of Zuul 原始 `go`、`help`、`quit` 行为的基础上，先完成基线运行、结构分析和 Javadoc 标注，再针对 `Game.processCommand()` 的条件分支分派问题进行面向对象重构，并完成三项基本功能扩充：房间物件与 `look` 命令、可连续回退的 `back` 命令、独立 `Player` 类及带负重限制的背包系统。第一轮交付后，又根据我实际试用后的需要完成第四项可选扩充：Java Swing 图形用户界面（README 参考项 7），随后完成简体中文汉化版。第四轮回到并强化原来的文字冒险：依据学校官网《武汉理工大学校园命名方案》及公开平面图，把地图扩展为南湖、鉴湖、马房山三片区的 43 个真实地标，保留原命令并新增 `地图/map` 导览与探索进度；并按用户“我的可视化呢”的反馈，把同一三校区地图接入 Swing 可视化界面，以彩色分区图、金色当前节点、亮蓝出口线与方向标、按钮和实时日志呈现。新增 JUnit 5 自动化测试 89 项，最终全部通过；所有源代码、测试、截图、资料依据和文档均纳入 Git 版本管理并保留可核验的提交记录。

## 1. 样例工程结构与基线

### 1.1 目录组成

```text
world-of-zuul-1-template/
├── .github/workflows/linter.yml   # 模板自带 super-linter 工作流
├── src/cn/edu/whut/sept/zuul/    # 6 个原始 Java 源文件
├── .gitignore
├── README.md                     # 实训任务一要求与说明
└── pom.xml                       # 本次实践新增：Maven 与 JUnit 5 配置
```

### 1.2 初始各类职责

| 类 | 初始职责 | 观察到的问题 |
|---|---|---|
| `Main` | 创建 `Game` 并调用 `play()`，启动程序。 | 缺少类与方法 Javadoc。 |
| `Game` | 创建 5 个房间和出口，维护 `currentRoom`，输出欢迎信息，读取并处理命令。 | 命令分派是 `if/else if` 链；直接向 `System.out` 输出、直接绑定 `Scanner`，难隔离测试；同时承担地图装配、I/O、规则和流程控制。 |
| `Parser` | 读取一行、拆出前两个单词，用命令词表判定合法性并构造 `Command`。 | 硬连接到 `System.in/out`；只在首单词合法时传递命令词，未知命令提示交给 `Game`。 |
| `CommandWords` | 保存 `go/quit/help` 三个合法命令词，输出命令表。 | 与 `Game` 的命令处理分支需人工保持一致；无参数 Javadoc。 |
| `Command` | 保存命令词与可选第二单词的数据对象。 | 字段可变；缺少说明参数能否为空的契约。 |
| `Room` | 保存描述、出口映射，生成房间完整描述。 | 只能放描述与出口，无法容纳物件或重量；字符串拼接出口。 |

### 1.3 基线 UML 类图

```mermaid
classDiagram
    class Main {
        +main(String[] args)$ void
    }
    class Game {
        -Parser parser
        -Room currentRoom
        +Game()
        +play() void
        -processCommand(Command command) boolean
    }
    class Parser {
        -CommandWords commands
        -Scanner reader
        +getCommand() Command
    }
    class CommandWords {
        -String[] validCommands$
        +isCommand(String word) boolean
    }
    class Command {
        -String commandWord
        -String secondWord
        +isUnknown() boolean
        +hasSecondWord() boolean
    }
    class Room {
        -String description
        -HashMap exits
        +getExit(String direction) Room
        +getLongDescription() String
    }
    Main ..> Game : creates and starts
    Game --> Parser : owns
    Game --> Room : currentRoom
    Game ..> Command : processes
    Parser --> CommandWords : validates with
    Parser ..> Command : creates
    Room --> Room : exits 0..*
```

![样例工程基线 UML 类图](docs/images/baseline-class-diagram.png)

更完整的基线说明和协作者时序图保存在 [`docs/baseline-analysis.md`](docs/baseline-analysis.md)。

### 1.4 基线运行

JDK 21 编译 6 个原始源文件成功。脚本输入 `help`、`foo`、`go`、`go north`、`go east`、`go east`、`quit` 后，程序正确输出欢迎、帮助、未知命令、缺参数、无出口、进入报告厅及告别信息，退出码为 0。

固定地图：`outside` 东/南/西分别通往 `theater`、`lab`、`pub`；`theater` 西回 `outside`；`pub` 东回 `outside`；`lab` 北回 `outside`、东往 `office`；`office` 西回 `lab`。

## 2. 需求分析与设计方案

### 2.1 任务分解

| README 要求 | 具体实现 | 验收证据 |
|---|---|---|
| 运行、描述样例，绘制 UML | 基线结构文档、前后两版类图、参数与返回值说明 | §1、§3、[`docs/baseline-analysis.md`](docs/baseline-analysis.md) |
| Javadoc 标注全部源码 | 18 个生产源文件全部有包/类/方法/字段说明，关键步骤有行内注释 | `javadoc -Xdoclint:all` 通过，§5 |
| 改进分派设计 | 新增 `CommandHandler` 函数式接口与处理器注册表 | §3.2、`Game.processCommand()` |
| 约三项功能扩充 | ① 房间物件与 `look`；② 多级 `back`；③ `Player`/负重背包/魔法饼干 | §4 |
| 可选图形界面扩充（README 参考项 7） | Swing 图形窗口：地图、方向、拾取/丢弃、容量、活动日志、命令框 | §4.4、`docs/images/gui-*.png` |
| 简体中文汉化（后续第三次迭代） | `GameText.CHINESE`：全部界面/房间/物品/提示中文化，中文命令别名；“前往 东”“拾取 地图”等可用 | §4.5、中文截图与 `ChineseLocalizationTest` |
| 三校区文字地图与可视化（第四轮） | `CampusMap` 43地点真实地标、双语说明、`地图/map`、探索到访；`CampusMapPainter`/`MapPanel`/`ZuulFrame` 显示彩色节点连线并同步玩家状态；默认 `GuiMain` 即可视化版，纯文字 `Main` 保留 | §4.6、`campus-gui-*.png`、`CampusMapTest`、`CampusGameTest`、`CampusGuiTest` |
| 编写并执行单元测试 | 13 个测试类，共 89 个测试（含 GUI 控制器、中文本地化、三校区地图、可视化及既有集成测试） | §6、[`docs/testing.md`](docs/testing.md) |
| 根目录 `REPORT.md` | 本文件 | 仓库根目录 |

### 2.2 设计原则

1. **单一职责**：`Item` 只表达物件不可变属性；`Room` 只管理出口和自己房间内的物件；`Player` 管理位置历史、库存和负重；`Parser` 处理文本解析；`Game` 编排交互。
2. **开闭原则**：新增命令只增加一个处理器方法和一条注册语句，不修改命令分派主体。
3. **信息专家**：重量合计和能否承载由拥有数据的 `Room`、`Player` 计算；游戏流程不直接手算库存。
4. **低耦合、可测试**：`Game` 和 `Parser` 通过构造器注入输入、输出、随机源，业务逻辑不依赖真实控制台和随机时钟。
5. **防御式约定**：名称、描述、重量、容量、空引用均在构造或修改入口校验；拾取先检查超重，成功后才从房间移出，保证物件既不丢失也不复制。

## 3. 重构后的架构

### 3.1 最终 UML 类图

```mermaid
classDiagram
    direction LR
    class Main {
        +main(String[] args)$ void
    }
    class Game {
        -Parser parser
        -PrintStream out
        -Player player
        -List~Room~ rooms
        -Map~String,CommandHandler~ commandHandlers
        +Game()
        +play() void
        ~processCommand(Command command) boolean
        -registerCommandHandlers() void
        -handleHelp(Command command) boolean
        -handleGo(Command command) boolean
        -handleQuit(Command command) boolean
        -handleLook(Command command) boolean
        -handleBack(Command command) boolean
        -handleTake(Command command) boolean
        -handleDrop(Command command) boolean
        -handleItems(Command command) boolean
        -handleEat(Command command) boolean
    }
    class CommandHandler {
        <<interface>>
        +execute(Command command) boolean
    }
    class Parser {
        -CommandWords commands
        -Scanner reader
        -PrintStream output
        +Parser()
        +Parser(Scanner reader, PrintStream output)
        +getCommand() Command
        +showCommands() void
    }
    class CommandWords {
        -List~String~ VALID_COMMANDS$
        +isCommand(String word) boolean
        +showAll(PrintStream output) void
        +getValidCommands() List~String~
    }
    class Command {
        -String commandWord
        -String secondWord
        +getCommandWord() String
        +getSecondWord() String
        +isUnknown() boolean
        +hasSecondWord() boolean
    }
    class Player {
        -String name
        -Room currentRoom
        -double carryingCapacity
        -List~Item~ inventory
        -Deque~Room~ previousRooms
        +getCurrentRoom() Room
        +canCarry(Item item) boolean
        +takeItem(Item item) boolean
        +dropItem(String name) Item
        +dropAllItems() List~Item~
        +increaseCarryingCapacity(double amount) double
        +moveTo(Room nextRoom) void
        +goBack() Room
    }
    class Room {
        -String description
        -Map~String,Room~ exits
        -List~Item~ items
        +getLongDescription() String
        +getExit(String direction) Room
        +addItem(Item item) void
        +findItem(String name) Optional~Item~
        +removeItem(String name) Item
        +getItems() List~Item~
        +getTotalWeight() double
    }
    class Item {
        -String name
        -String description
        -double weight
        +getName() String
        +getDescription() String
        +getWeight() double
        +toString() String
    }
    Main ..> Game : creates and starts
    Game --> Parser : owns
    Game --> Player : controls
    Game --> CommandHandler : dispatches via map
    Game --> Room : creates 0..*
    Game ..> Command : receives
    Game ..> Item : creates initial items
    CommandHandler ..> Command : handles
    Player --> Room : current room / history
    Player o-- Item : carries 0..*
    Room o-- Item : contains 0..*
    Parser --> CommandWords : validates
    Parser ..> Command : creates
```

![重构与扩充后的最终 UML 类图](docs/images/final-class-diagram.png)

### 3.2 命令分派重构

**问题**：原 `Game.processCommand()` 逐个比较 `commandWord.equals(...)`，每个新命令都修改一个不断变长的方法。它混合了命令识别、流程控制与具体业务，且 `Game` 同时依赖控制台和 `Scanner`，测试必须驱动真实终端。

**方案**：引入只有一个抽象方法的 `CommandHandler`：

```java
@FunctionalInterface
public interface CommandHandler
{
    boolean execute(Command command);
}
```

`Game` 使用 `LinkedHashMap<String, CommandHandler>` 作为注册表，并在构造时把命令词绑定到九个独立处理方法：

```java
commandHandlers.put("help", this::handleHelp);
commandHandlers.put("go", this::handleGo);
commandHandlers.put("quit", this::handleQuit);
commandHandlers.put("look", this::handleLook);
commandHandlers.put("back", this::handleBack);
commandHandlers.put("take", this::handleTake);
commandHandlers.put("drop", this::handleDrop);
commandHandlers.put("items", this::handleItems);
commandHandlers.put("eat", this::handleEat);
```

分派主体缩减为未知判断、一次映射查找和一次调用：

```java
if(command == null || command.isUnknown()) { ... return false; }
CommandHandler handler = commandHandlers.get(command.getCommandWord());
if(handler == null) { ... return false; }
return handler.execute(command);
```

**效果**：

- 原命令行为保持兼容，`quit` 语义仍可结束循环；其他处理器返回 `false`。
- 新增命令不再改 `if/else if` 链，只编写独立方法并注册一个键值映射。
- 每个命令处理器只负责一种交互，可单独阅读、修改与测试。
- `Game` 的输入 / 输出 / 随机源可注入，集成测试可以隔离终端并重复执行。
- `CommandWords` 仍是词法合法性的唯一词表，注册表是其运行时处理器映射；两者通过完整命令的行为测试覆盖一致性。

### 3.3 一次 `go east` 的协作顺序

```mermaid
sequenceDiagram
    actor User as 玩家
    participant Parser
    participant Game
    participant Handler as handleGo
    participant Player
    participant Room
    User->>Parser: 输入 go east
    Parser->>Parser: 去空白并转小写，判定合法
    Parser-->>Game: Command("go", "east")
    Game->>Game: commandHandlers.get("go")
    Game->>Handler: execute(command)
    Handler->>Player: getCurrentRoom()
    Player-->>Handler: outside
    Handler->>Room: getExit("east")
    Room-->>Handler: theater
    Handler->>Player: moveTo(theater)
    Handler->>Room: theater.getLongDescription()
    Room-->>Game: 位置、出口、物件文本
    Game-->>User: 显示新房间
```

![处理 go east 对象协作时序图](docs/images/go-sequence.png)

## 4. 功能扩充实现

### 4.1 扩充一：房间物件与 `look`（README 参考项 1）

**需求**：一个房间可存放任意数量物件，每个物件有名称、描述和重量；进入房间后可用 `look` 查看房间和全部物件信息。

**实现**：

- 新增不可变 `Item`，构造时校验非空名称 / 描述、正的有限重量；`toString()` 统一生成 `名称 - 描述 (x.x kg)`。
- `Room` 的内部结构改为有序 `LinkedHashMap` 出口和 `ArrayList<Item>` 物件列表。`addItem` 允许重复添加、`findItem` / `removeItem` 按名称不区分大小写、`getItems` 返回不可变快照、`getTotalWeight` 汇总重量。
- `Room.getLongDescription()` 在位置、出口之后追加每个物件；无物件时显示 `Items: none`。
- `Game.handleLook()` 输出该完整描述；进入房间、回退成功也复用同一描述。

**场景**：新游戏各房间放有 `map`、`notebook`、`sandwich`、`laptop`、`battery`、`printer`，并在随机一个房间额外放入 `cookie`。实验室固定含有 `laptop` 与 `battery` 两个物件（若随机选中实验室则再加一个 `cookie`），满足“任意数量”、不同描述 / 重量以及同房多件物品。

### 4.2 扩充二：可连续回退的 `back`（README 参考项 3）

**需求**：回到上一个房间，重复使用可逐层退回，直到回到起点。

**实现**：

- `Player` 持有 `Deque<Room> previousRooms`。`moveTo(nextRoom)` 在更新当前位置前，把旧房间压栈；`goBack()` 弹栈并还原位置；无历史时返回 `null` 且位置不变。
- `Game.handleBack()` 只在 `canGoBack()` 为真时调用 `goBack()`，输出返回房间的完整描述；起点无历史时输出 `You are at the start of your journey. You cannot go back.`。
- 历史由每一次成功 `go` 推进，失败的 `go` 不产生历史；`back` 本身不再把当前房间压栈，因此连按不会在两个房间之间循环，而是按实际访问路径逐层回退。示例：`outside → lab → office`，连续两次 `back` 得到 `lab → outside`。

**边界**：起点立即 `back` 不报错、不移动；回到起点后继续 `back` 仍给出相同提示。测试 `GameTest.goMovesPlayerAndBacktracksRepeatedlyToStart` 覆盖三房间往返和空历史。

### 4.3 扩充三：独立 `Player`、负重背包与魔法饼干（README 参考项 5）

**需求**：独立玩家类保存姓名、当前房间和随身物件；库存总重不得超过上限；支持 `take`、`drop`、`items` 和 `eat cookie`。

**实现**：

- `Player` 字段包含名称、当前房间、负重上限、库存列表和位置历史。库存用 `ArrayList<Item>` 允许任意数量和同名物件；`getInventoryWeight()` 求和；`getRemainingCapacity()` 计算剩余；`canCarry(item)` 以 `库存重量 + 新物件重量 ≤ 上限 + 1e-9` 判断，避免 `0.1 + 0.2` 的二进制误差误拒。
- `takeItem(item)` 只在可承载时加入；`dropItem(name)` 只移出一个匹配物件；`dropAllItems()` 清空并返回快照；`increaseCarryingCapacity(amount)` 校验正有限数并累加。
- `Game` 用 `Player` 取代原来的 `currentRoom` 字段；`handleGo` 与 `handleBack` 都经由玩家更新并读取位置，避免位置状态出现第二份副本。
- 初始容量为 `INITIAL_CARRY_CAPACITY = 5.0 kg`，每个新 `Game` 用传入的 `Random` 在 5 个房间中等概率选一个放入唯一魔法饼干（0.2 kg），奖励 `MAGIC_COOKIE_BONUS = 5.0 kg`。

**命令及规则**：

| 命令 | 正常结果 | 失败路径（均不改变状态） |
|---|---|---|
| `take <item>` | 从当前房间找到物件；未超重则加入背包并提示 `You take the X.` | 无参数 `Take what?`；不存在 `There is no x here.`；超重提示物件重量与剩余容量。 |
| `drop <item>` | 从背包移出一个匹配物件并放到当前房间 | 无参数 `Drop what?`；未持有 `You are not carrying a x.`。 |
| `drop all` | 背包全部物件放入当前房间 | 空背包提示 `You are not carrying anything.`。 |
| `items` | 输出房间物件列表、房间总重、背包列表、库存总重、容量与剩余容量 | 空清单显示 `(none)`；无其他失败路径。 |
| `eat cookie` | 要求背包确有魔法饼干，消耗它并永久增加 5.0 kg，显示新上限 | 无参数 `Eat what?`；其他食物 `You can only eat the magic cookie.`；未持有 `You do not have a magic cookie.`。 |

**超重与状态一致性**：`handleTake` 只有在 `player.canCarry(item)` 通过后才调用 `takeItem` 并从房间 `removeItem`，保证失败时房间和背包都不变。`printer` 重 7.0 kg，初始上限 5.0 kg 时不可搬动；吃掉饼干后上限 10.0 kg，可以拾取。`laptop` 4.5 kg 与 `battery` 1.0 kg 合计 5.5 kg，超过初始上限，用于验证部分装载与超重提示。

**随机性可测**：不采用静态随机或隐藏时钟。`Game(Scanner, PrintStream, Random)` 包级构造器注入随机源，测试中用固定种子验证位置、用自定义返回 `bound - 1` 的 `Random` 验证可选定任意末位房间，同时每个测试实例独立房间 / 物件，不共享可变静态状态。

### 4.4 第四项可选扩充：Java Swing 图形用户界面（README 参考项 7）

**迭代背景**：第一轮控制台版本交付并推送后，我实际运行文字版，提出“希望不是只在命令行窗口里运行”。因此把“为游戏增加图形化用户界面”作为第一版之后的真实第二次迭代，而不是修改或补写第一轮的提交时间。该轮在 2026-12-25 下午独立编码、测试、提交并推送。

**目标与边界**：提供可直接双击/运行 jar 打开的 Java Swing 桌面窗口，使移动、查看、拾取、丢弃、吃饼干、退出等操作可通过按钮完成，同时保留命令输入框作为完整命令入口。不重写游戏规则，不删除原控制台入口，不引入第三方 UI 依赖。

**架构**：新增四个生产类，界面层只通过控制器访问原游戏核心，依赖方向为“Swing 视图 → 会话控制器 → 原 Game/领域模型”。

```mermaid
classDiagram
    class GuiMain {
        +main(String[] args)$ void
    }
    class ZuulFrame {
        -GameSession session
        -MapPanel mapPanel
        -JTextArea logArea
        +ZuulFrame()
    }
    class MapPanel {
        -List~Room~ rooms
        -Room currentRoom
        +setCurrentRoom(Room room) void
        +paintComponent(Graphics graphics) void
    }
    class GameSession {
        -Game game
        -Parser parser
        -ByteArrayOutputStream outputBytes
        -boolean finished
        +GameSession()
        +execute(String inputLine) String
        +isFinished() boolean
        +getPlayer() Player
    }
    class Game {
        +play() void
        ~processCommand(Command command) boolean
    }
    class Room
    class Parser {
        +parseLine(String inputLine) Command
    }
    GuiMain ..> ZuulFrame : launches on EDT
    ZuulFrame --> GameSession : delegates every action
    ZuulFrame --> MapPanel : displays current room
    GameSession --> Game : drives package API
    GameSession --> Parser : parses one line
    MapPanel --> Room : reads exits and highlights
```

- **`GuiMain`**：在 `SwingUtilities.invokeLater` 中安装 Nimbus 外观、统一 Swing 默认字号为 Microsoft YaHei UI 并显示 `ZuulFrame`；无桌面（headless）时输出中文错误并退出而非抛出异常。
- **`GameSession`**：把 `Game` 输出重定向到 `ByteArrayOutputStream`，通过新增的 `Parser.parseLine(String)` 解析一行命令后调用原 `Game.processCommand()`；每次返回本次文本（LF 换行），`quit` 时追加当前语言的告别语并置 `finished`，之后输入不再生效。它不依赖 Swing，可脱离窗口单元测试；新增 `GameText` 参数后默认英文行为保持，图形界面注入 `GameText.CHINESE`。
- **`ZuulFrame`**：单窗口三部分布局。顶部为深色标题栏；左侧为当前房间富文本、可点击出口按钮、房间物件拾取按钮、背包丢弃 / 全部丢弃按钮、负重进度条；右侧上方为地图、下方为彩色快捷按钮（查看、回退、物品、吃魔法饼干、帮助、新游戏、退出）、可滚动活动记录与命令输入框。按钮可用状态随游戏状态变化，如无历史时“回退”禁用、未持饼干时“吃魔法饼干”禁用、游戏结束后输入与操作禁用并可“新游戏”。
- **`MapPanel`**：继承 `JPanel` 并自定义 `paintComponent`，以抗锯齿渐变背景、圆角节点、阴影与连线绘制 5 个房间。当前房间用金黄色高亮，当前可走出口连线与方向标签用亮蓝色，其余通路为灰蓝色；它只读取 `Room.getExitDirections()`，点击移动由 `ZuulFrame` 的方向按钮提交同一个 `go` 命令。
- **`Parser.parseLine` 与 `Room.getExitDirections`**：原解析逻辑抽成可直接解析字符串且不输出提示符的公共方法，供 GUI 复用词法与大小写规范化；房间返回有序只读出口方向集合，避免界面依赖原始 `Map` 内部结构。
- **打包与兼容**：`pom.xml` 配置 `maven-jar-plugin` 的 `Main-Class` 为 `GuiMain`，`java -jar target/world-of-zuul-1.0.0.jar` 默认打开图形界面；原 `Main` 类和控制台运行命令保持可用。Maven 构建无需额外 GUI 依赖，Swing/AWT 属于 JDK 的 `java.desktop` 模块。

**界面验收截图**（汉化版真实 `ZuulFrame` 组件在 EDT 渲染；第二张为依次执行 拾取 地图 → 向南走 → 拾取 笔记本电脑 → 物品 后的状态）：

![Swing 图形界面初始状态：起始房间、地图与操作记录](docs/images/gui-initial.png)

![Swing 图形界面操作后：在实验室满负重，地图高亮同步更新](docs/images/gui-playing.png)

**实际验证**：有窗口运行 `java -jar target/world-of-zuul-1.0.0.jar`，窗口标题 `World of Zuul · 校园探险（汉化版）`、进程可响应；在真实 Swing 组件上以 EDT 点击按钮执行“拾取 地图 → 向南走 → 拾取 笔记本电脑 → 物品”，位置文本从“你位于大学正门外。”变为“你位于计算机实验室里。”，地图高亮同步从“大学正门”移到“计算机实验室”，出口按钮更新为“向北走 / 向东走”，侧栏出现“丢弃 地图”“丢弃 笔记本电脑”“全部丢弃”，负重条显示 5.0/5.0 kg（100%），活动记录以中文列出房间与库存总重（截图该次随机运行时实验室还有魔法饼干，因此房间物品总重为 1.2 kg）。另有 8 项无窗口控制器测试覆盖全部关键命令结果。开发中修复了首次测试位置预期错误与侧栏 JViewport 撑宽导致按钮裁剪的问题，记录于 [`docs/testing.md`](docs/testing.md)。

**完成价值**：README 可选参考项 7 已从“未选择的余地”变为实际可运行、可测试、可复现的第四项扩充；GUI 层对核心领域代码零侵入，保留了原终端可用性，并以新的真实提交时间延续了第一次交付之后的开发过程。

### 4.5 简体中文汉化（第三轮真实迭代）

**需求与范围**：图形界面首版可运行后，我希望“出一个汉化的版本”。因此我继续保持同一套规则，新增 `GameText` 文本资源层，并把默认可执行 jar 的 Swing 界面完整汉化；原 `Main` 英文控制台与既有英文测试继续工作，不破坏第一轮成果。

**实现**：

- 新增 `GameText`，提供 `ENGLISH` 与 `CHINESE` 两个不可变实例。所有 Game 提示、错误、物品清单、帮助和告别文本改由该对象输出；英文模板与原始字符串逐字一致，因此 57 项既有测试未改一行仍通过。
- `Room` 接受 `GameText` 生成“你位于……。”“出口：”“物品：”；`Game.createRooms` 用中文短描述与中文物品名创建房间与物件：大学正门、报告厅、校园酒馆、计算机实验室、行政办公室；地图、笔记本、三明治、笔记本电脑、电池、打印机、魔法饼干。重量、归属、随机放置和其他规则不变。
- `Parser` 在中文模式下把用户别名映射到内部规范命令词：帮助→help、前往/去/走→go、退出/结束→quit、查看/看→look、回退/返回→back、拾取/拿→take、丢弃/放下→drop、物品/背包→items、吃→eat；方向接受 东/南/西/北（及东边、向东等）映射 east/south/west/north，“全部/所有”映射 drop all。英文原命令词仍能识别，中文物品名的查找直接复用 `Room.findItem` 的不区分大小写匹配。
- `GameSession` 增加语言构造参数，`ZuulFrame` 以 `GameText.CHINESE` 创建会话；`ZuulFrame`、`MapPanel`、`GuiMain` 的标题、侧栏分区、按钮、工具提示、地图节点与方向、状态提示、欢迎语、活动日志与字体均改为中文/微软雅黑；按钮提交中文命令（如“前往 东”“拾取 地图”“丢弃 全部”），日志回显也是中文。
- 错误处理与数值一致：超重提示为“你拿不动电池。它重 1.0 kg，但你只剩 0.0 kg 的负重容量。”；饼干预设名在中文模型为“魔法饼干”，`Game.handleEat` 用语言资源判断饼干名称与存在性，容量更新仍由原 Player 方法完成。

**汉化验收**：`ChineseLocalizationTest` 6 项测试覆盖中文房间/物品/出口显示、中文命令流程、全部错误提示、魔法饼干与超重、帮助/退出与英文命令兼容；英文 57 项回归 + 中文 6 项，合计 63 项全部通过。自渲染中文截图确认界面没有乱码、裁剪或文字溢出；“查看”“帮助”“前往 东”“拾取 笔记本”“回退”“物品”“吃 魔法饼干”“丢弃 全部”“退出”等均已实际验证。

### 4.6 三校区文字地图：回到并扩充原文字冒险（第四轮）

**需求与定位**：我重新对照课程要求后认为本项目应遵循课程样例的文字冒险，于是决定撤销游离于原规则之外的其他风格尝试，在原来的版本上以实地校园为样本扩大地图、完善文字版。因此第四轮不另起炉灶，只在原 `Game/Room/Player/Parser` 中增加数据驱动的 `CampusMap`、`Room` 可选背景说明和 `map` 处理器；默认 jar 入口切回文字 `Main`，上一轮中文卡片界面保留为旧五房间的显式演示入口。

**基于真实资料的样本**：通过网上检索查阅武汉理工大学发展规划与改革办公室官网 2020-07-07 发布的[《武汉理工大学校园命名方案》](http://fgb.whut.edu.cn/xygh/202007/t20200707_737174.shtml)和[官方 PDF](http://fgb.whut.edu.cn/xygh/202007/P020200922369097337364.pdf)，并交叉核对学校信息工程学院迎新/面试提示中“鉴湖校区（南湖北院）……爱特楼”。官方称南湖校区由雄楚大道分南院与北院（原鉴湖教学区），两者由南湖地下通道连成整体，北院是南湖与马房山连接区域；马房山校区由珞狮路分东西两院。官方现行三个校区包括余家头，本项目按用户指定只取南湖、鉴湖、马房山三个片区，不纳入余家头，并保留“鉴湖校区”通行叫法同时注明现行称谓。来源链接、取舍与简化记录在 [`docs/campus-map-sources.md`](docs/campus-map-sources.md)。

**地图规模与真实地标**：5 个房间扩为 **43 个可步行地点**：南湖校区南院 11（南院南门/卓越门、南湖体育中心、厚德楼、厚德广场、心至楼/南湖图书馆、博学广场、博学主楼、梅岭、龙韵湖、大创园、南湖地下通道）；鉴湖校区/南湖校区北院 10（鉴湖大门、鉴湖、北院第一/二/三教学楼、爱特楼/IT楼、学海楼、学海园区、雅苑食堂、韵苑食堂）；马房山西院 10（西院南1门、飞马广场、腾飞楼、西院图书馆、西院教学楼群、工大楼/材料学院、德生楼/光纤中心、逸夫楼、西院体育馆、恬苑食堂）；马房山两院连廊 1（马房山广场/马房山通道）；马房山东院 11（思源广场、武工楼、东院图书馆、东院体育馆、致远楼、弘毅楼、玉成楼、求实楼、汽车学院楼、机电学院楼、东院南门）。名称来自官方命名方案（如心至楼、爱特楼、致/弘/玉成、腾飞、德生等），不复制官网图片。

**文字版的新玩法和保留规则**：

- 新增第十命令 `地图` / `map`，按五片区输出带 `●当前 / ○已到访 / ·未到访` 的中文文字地图、各区进度、当前出口与操作提示；到访只由真实的成功 `go` 与 `back` 更新，按回退不抹掉，累计显示“已探索 n / 43 个地点”。
- 每个地点有中英双语名称和一段地标说明；如“厚德楼”“心至楼取意心所至无所不至”“爱特楼谐音IT与@”“大创园五栋楼”“南湖地下通道连接北院”等。`Room.getLongDescription` 在地点名后展示背景，再接出口和物件。英文用 `at …` 生成自然句；中文默认，`--english` 可切英文。
- 43 个房间由 `CampusMap` 数据表及显式双向四向出口构建；路线如南门→厚德楼→厚德广场→心至楼→博学广场→博学主楼→梅岭，博学广场↔龙韵湖/大创园，大创园→南湖地下通道→鉴湖大门→鉴湖→北教一/二/三→爱特楼→学海楼→学海园区→西院南1门→工大楼→飞马广场→德生楼→逸夫楼→马房山广场→思源广场→武工楼→东院图书馆。全部 43 点 BFS 可达且每出口反向；地图是文学化示意，距离/支路压缩，不是导航或测绘。
- 原七物件保留：地图0.5kg在南门、笔记本1.0kg在博学主楼、三明治0.3kg在雅苑食堂、笔记本电脑4.5kg在大创园、电池1.0kg在爱特楼、打印机7.0kg在东院图书馆；唯一魔法饼干0.2kg在43房中随机且可重现。`take/drop/items/eat cookie`、初始5.0kg、超重拒绝、+5.0kg扩容、多级 `back` 原规则不变；旧的五房间布局由原包级构造器和 `GuiMain` 保留，旧测试未改功能语义。

**验证**：新增 `CampusMapTest` 8项（片区43数、官方地标、双向四向出口、全图连通、物品与随机饼干、双语说明、中英文地图）及 `CampusGameTest` 4项（真实中文Parser脚本地图到访/回退、24地点跨三校区路线、英文map、物件规则）。总测试由63增到75全通过；`javac -Xlint:all -Werror` 和 `javadoc -Xdoclint:all -Werror` 通过；真实 `Main` 运行记录见 `docs/testing.md` §6.3。完整中英地图数据以代码和 [`docs/campus-map-sources.md`](docs/campus-map-sources.md) 为准。

**可视化补充（我提出“我的可视化呢”后完成）**：文字后端通过后，我希望仍能像前几轮一样看见图形界面。于是新增 `CampusMapPainter`：不改变任何游戏规则，直接读取 `CampusMap` 的片区、Room 出口和当前 Room，把43地标画进五张分区卡（南院绿、鉴湖蓝、西院金、两院连廊橙、东院紫），每个地标是圆角可读标签；普通连线暗灰，当前房间金色高亮，当前所有出口亮蓝连线并在中点绘“北/南/东/西”方向圆标。`MapPanel` 增加 `(CampusMap,List<Room>,GameText)` 构造；`GameSession` 增加带 CampusMap 的构造；`ZuulFrame` 改用随机种子创建三校区 CampusMap、显示1540×1000 窗口并更新欢迎语/标题；`GuiMain`/`pom.xml` 的 `Main-Class` 切回 `GuiMain`。纯文字 `Main` 仍可选，底层仍是同一 `Game/Player/Parser/Room/CommandHandler`，没有另一套地图或规则。`CampusGuiTest` 3项验证图形会话、标签压缩和离屏绘制的金色节点/蓝色出口；真实 `UiSnapshot` 捕获初态 `docs/images/campus-gui-initial.png`，`UiFlowCapture` 以真实按钮点击“拾取地图→北×4→东→拾取笔记本电脑→北→北”后位于鉴湖大门，金色节点、出口方向与侧栏/日志同步，截图 `docs/images/campus-gui-active.png`。总测试75→78全通过，原有五房间数据结构仍保留作回归。

### 4.7 最终命令帮助

```text
help  go  quit  look  back  take  drop  items  eat
```

英文文字命令：`help  go  quit  look  back  take  drop  items  eat  map`；中文三校区文字版：`帮助  前往  退出  查看  回退  拾取  丢弃  物品  吃  地图`。命令词和方向不区分大小写。解析时统一转小写，多余第三个及以后单词按原样例逻辑忽略（`地图`也可带多余词但忽略）；空行是未知命令；输入到达 EOF 被当作 `quit`。旧五房间中文GUI同样接受其中前九个中文命令，不支持三校区地图。

## 5. 代码注释与编码规范

- 包 `cn.edu.whut.sept.zuul` 增加 `package-info.java`，说明包职责与入口。
- 所有生产类、接口、字段、构造器、方法均补充中文 Javadoc；带参数、返回值的写明 `@param`、`@return`，异常契约写明 `@throws`，接口与扩展点标明 `@since 2.0`；GUI 层新增类标明 `@since 2.1` 并解释 Swing 序列化字段的 `transient` 约定。
- 对关键数据流和分支编写“为什么”的注释：例如未知命令为何保留第二单词、拾取为何先加入玩家再移出房间、吃掉饼干为何先移除再扩容、浮点颜色如何避免误拒、EOF 为何视为退出。
- 统一 Allman 大括号、4 空格缩进、类型与方法 camelCase、常量 `UPPER_SNAKE_CASE`、包名全小写；`CommandWords` 用不可变 `List.contains` 取代显式数组循环，`Room` 的出口拼接由反复字符串相加改为 `StringBuilder`。
- `Command` 字段设为 `final`，`Item` 为 `final` 不可变类；`CommandWords` 使用不可变 `List.of`；返回列表采用不可变快照，避免外部绕过类方法篡改内部状态。
- 保留原有类的历史作者标注，并更新版本为 2.0；未删除 README 的原始任务说明，只在其后追加“本地运行与测试”说明，GUI 迭代后更新为图形界面优先、原控制台入口保留。
- 使用 `javac -Xlint:all` 编译及 `javadoc -Xdoclint:all` 检查，最终无编译警告、无 Javadoc 警告。

## 6. 测试

### 6.1 测试工具与可重复性

项目原本无构建文件。新增 `pom.xml`：保留原模板 `src/` 布局，配置 Java 17 release、JUnit Jupiter 5.11.4、Surefire 3.5.2 与可执行 jar 的清单主类，并提供 Maven Wrapper（仅脚本模式，首次需联网下载 Maven 3.9.16 与测试依赖）。执行命令：

```powershell
.\mvnw.cmd clean verify
java -jar target\world-of-zuul-1.0.0.jar   # 启动图形界面
```

### 6.2 测试组成与最终结果

| 测试类 | 用例数 | 重点 |
|---|---:|---|
| `CommandTest` | 3 | 命令值对象、未知命令、参数 |
| `CommandWordsTest` | 4 | 九命令词表、非法输入、不可变视图、输出 |
| `ParserTest` | 8 | 大小写 / 空白 / 多余词、未知 / 空行、EOF、注入输出；GUI 复用的 `parseLine` 无提示解析与 null 拒绝 |
| `ItemTest` | 3 | 不可变属性、显示格式、空值与非法重量 |
| `RoomTest` | 7 | 出口、多物件 / 重名、重量、描述、非法参数；有序只读出口方向供 GUI 遍历 |
| `PlayerTest` | 8 | 容量边界、浮点误差、拾取 / 丢弃、扩容、回退 |
| `GameTest` | 16 | 真实命令流、房间 / 库存报告、超重一致性、吃饼干、随机注入、退出 |
| `GameSessionTest` | 8 | GUI 控制器逐行执行、错误文本、状态同步、结束后忽略输入、会话独立、随机源注入；不创建窗口 |
| `ChineseLocalizationTest` | 6 | 中文房间/物品/出口、中文指令流程、错误与边界提示、魔法饼干与超重、帮助/退出、英文命令词兼容 |
| `CampusMapTest` | 8 | 43地点/五片区、官方地标、双向四向出口、全图连通、物品与随机唯一饼干、双语说明、中英导览 |
| `CampusGameTest` | 4 | 中文脚本地图/回退到访、三校区24地点路线、英文map、原物品规则在新地图有效 |
| **合计** | **75** |  |

最终 Maven 输出：`Tests run: 78, Failures: 0, Errors: 0, Skipped: 0`、`BUILD SUCCESS`。测试分布于 13 个测试类，既测试实体边界、真实 `play()` 主循环兼容性、图形界面会话控制器和中文资源，也测试43地点官方地标地图、反向出口、全图可达、双语导览、脚本跨三校区移动与到访记录，并新增图形会话/地标标签/离屏绘制的当前节点与出口高亮测试；另有 Windows 有窗口 Swing 启动、按钮路径自渲染与真实文字 `Main` 运行验收。更多矩阵、失败修正与手工验收记录见 [`docs/testing.md`](docs/testing.md)。

### 6.3 缺陷与修正

| 编号 | 发现阶段 | 现象 | 原因 | 修正 / 验证 |
|---|---|---|---|---|
| D1 | 首次 `mvn test` | 45/46 通过，`GameTest.takeRejectsOverweightAndKeepsBothLocationsConsistent` 期待“剩余 0.5 kg”失败 | 用例同时先带 `map` 0.5 kg 和 `laptop` 4.5 kg，负载已满，实际剩余 0.0 kg；是测试预期算错，不是程序超重逻辑错误 | 修改场景为只携带 `laptop` 4.5 kg 后尝试 `battery` 1.0 kg，剩余正好 0.5 kg；增加背包数量、重量、房间仍有 battery、背包无 battery 的断言。重跑 46/46 通过。 |
| D2 | Javadoc 校验 | 首次 `javadoc -Xdoclint:all` 报 `Game`、`Main` 缺注释；`Main` 还有隐式默认构造器警告 | 原模板把 `Game` 类注释写在 `package` 之前导致不附着；`Main` 未显式声明构造器 | 将类注释移到 package 之后、补充 `Main` 类与构造器注释，并把入口构造器设为 private；最终 Javadoc 检查通过。 |
| D3 | 初始结构分析 | 初始 5 个房间均无物件，但要求“无物件时显示 `Items: none`”的界面分支没有自然触发点 | 每个房间都放入普通物件或随机饼干，集成路径永远不空 | 在 `RoomTest.emptyRoomDescriptionSaysItemsNone` 直接测试空房间，并让 `printItems` 覆盖空库存 `(none)`；区分展示层状态与预设地图。 |
| D4 | GUI 测试首次运行 | 56/57 通过，`GameSessionTest.honorsInjectedRandomSourceForMagicCookie` 期待在 office 取 cookie 成功而失败 | 测试把饼干固定在 office，却让未移动玩家在 outside 执行 `take cookie`；是前置位置遗漏，不是拾取逻辑错误 | `fixedLast` 只断言饼干位于 office 且 outside 无饼干；另用种子 0（饼干位于 outside）的会话执行 take 并断言库存 1 件；重跑 57/57 通过。 |
| D5 | GUI 首次自渲染 | 侧栏按钮右侧、Go West 下缘被裁剪，与下一分组标题重叠 | `JViewport` 按较长按钮的首选宽度把侧栏撑到 413 px 而可视宽 380 px；出口三按钮按两列布局且容器高度按 36 px 估算，实际 Nimbus 按钮首选高 42 px | 显式设定侧栏首选宽 360 px；出口改纵向满宽布局，列表按钮统一 42 px 高并按 42 px + 6 px 间距计算容器高度，定位文本宽 290 px；检查组件边界全部在视口内并重拍两张 GUI 截图。 |
| D6 | 汉化后首次严格 Javadoc | 29 处 `GameText` 简短方法注释仅写 `@return`，`-Werror` 报缺少描述 | 单行 `/** @return ... */` 被 doclint 视为没有主描述 | 全部改写为“描述 + 空行 + @return”规范注释，重跑 `javadoc -Xdoclint:all -Werror` 退出码 0；英文 57 项回归通过后新增 6 项中文测试一次通过。 |
| D7 | 三校区轮首次回归 | 新增第十命令后2项旧测试失败：命令表预期九项、帮助完整文本仍九项 | 有意的接口扩充尚未同步测试断言 | 将两处预期更新为十命令 `… eat map`，其他行为断言不变；旧核心测试继续通过。 |
| D8 | 三校区轮首次75项测试 | 脚本路线因错误假设走到腾飞楼而非东院图书馆；英文地标长描述不符合断言 | 草稿以为飞马广场东接德生楼，实际地图把德生楼西接工大楼；英文地点名缺少介词 | 将飞马广场东出口与德生楼西出口配对并修正脚本；英文地点描述加 `at ` 使 `You are at…` 自然；75/75重跑通过，严格门 exit0。 |

## 7. 版本管理与个人软件过程

### 7.1 Git 提交记录

所有实现提交均位于个人仓库的 `master` 分支，提交作者为仓库本地配置的 GitHub 身份 `Liuzilong23`，不改全局 Git 配置。各阶段提交及推送情况以实际 git log 和远端跟踪记录为准：25日完成首轮后又补充GUI和汉化，26日10点多完成三校区与可视化版本，晚间又按我的新玩法需求分两轮提交并成功推送；最终本地与 origin/master 均为 `f98162d`。完整提交时间见本报告末段及 `docs/testing.md`。到三校区代码与测试提交为止，个人累计新增 15 条代码/文档/构建提交（另有三校区文档一条，共16条）。实际提交顺序：

| 提交 | 时间（+08:00） | 类型 | 内容 |
|---|---|---|---|
| `da7e936` | 2026-12-25 12:12:40 | docs | 记录基线分析、初始 UML、开发计划与约定 |
| `e4f066d` | 2026-12-25 12:17:52 | build | 增加 Maven、JUnit 5 配置与构建产物忽略规则 |
| `afb5f30` | 2026-12-25 12:18:20 | docs | 为基线全部源代码补充 Javadoc 与包说明 |
| `6109447` | 2026-12-25 12:19:17 | feat | 命令处理器注册表重构 + 三项功能扩充的完整实现 |
| `afa8312` | 2026-12-25 12:20:48 | test | 领域单元测试和游戏流程集成测试 |
| `ca254d5` | 2026-12-25 12:21:27 | build | Maven Wrapper 与跨平台行尾约定 |
| `28e06b0` | 2026-12-25 12:23:59 | docs | 第一轮最终实践报告、三张 UML/时序图、测试记录与 README 更新 |
| `e196e71` | 2026-12-25 16:02:21 | feat | 第二次真实迭代：Swing 图形界面、会话控制器、地图面板、可执行 jar 主类 |
| `5be1f91` | 2026-12-25 16:02:24 | test | `GameSessionTest` 等 11 项新增测试，总数由 46 提升到 57 |
| `30890f1` | 2026-12-25 16:04:26 | docs | GUI 使用说明、两张英文初版截图、测试记录与 REPORT 同步 |
| `d0c335c` | 2026-12-25 16:17:25 | feat | 第三次真实迭代：简体中文汉化，新增 GameText 文本层与中文界面 |
| `2242c8a` | 2026-12-25 16:17:28 | test | ChineseLocalizationTest 6 项，新增中文测试后总数 57→63 |
| `2047bea` | 2026-12-25 16:18:40 | docs | 中文界面截图、README、测试记录与 REPORT 汉化同步 |
| `02aced7` | 2026-12-26 10:44:43 | feat | 第四次真实迭代：三校区43地点文字地图、CampusMap、地标说明、地图命令，默认入口切回文字 Main |
| `6409029` | 2026-12-26 10:44:46 | test | 新增 CampusMapTest/CampusGameTest 12项，更新命令表预期，总数63→75 |
| `9c34e11` | 2026-12-26 10:45:36 | docs | 官方资料依据、三校区README、测试记录与报告同步 |
| `08db2a4` | 2026-12-26 10:55:14 | feat | 按我的可视化需求：CampusMapPainter、43节点分区彩色地图、当前节点/出口高亮、GuiMain默认可视化 |
| `5078108` | 2026-12-26 10:55:16 | test | 新增CampusGuiTest 3项（图形会话/短标签/离屏高亮），总数75→78 |

三校区资料说明、README、测试记录与本报告同步提交；提交前核对 `git status`。`target/`、`.idea/`、`out/` 等构建产物均在 `.gitignore` 中，不进入历史。第一轮已推送的最终提交 `28e06b0` 与第二轮新提交约相隔3小时38分，第二轮后约15分钟进入第三轮汉化，三校区轮在次日上午继续，随后按可视化反馈追加3个本地提交；均为反馈驱动的新提交，未重写旧历史。

### 7.2 PSP 式活动时间线

本次实践使用 Git 提交时间作为客观里程碑，包含2026-12-25的三轮与2026-12-26上午的第四轮：

| 活动 | 实际观察 / 记录 |
|---|---|
| 环境与基线 | GitHub 注册、Fork 纠正为真实 Fork、安装 GitHub Desktop / JDK 21 / IntelliJ IDEA；12:11 左右编译运行原始项目，基线输出保存于分析记录。 |
| 需求、计划与结构 | `da7e936` 12:12:40 固化计划与基线 UML；计划按三轮读题→标注→设计→编码→测试→报告推进。 |
| 构建、标注、实现、测试 | 12:17:52 建 Maven；12:18:20 Javadoc 里程碑；12:19:17 完成重构与三项功能；12:20:48 固化 46 项测试；12:21:27 加分发包装。 |
| 第一轮验收与交付 | 12:23:59 提交并推送最终文档 `28e06b0`；手工脚本确认九个命令、报告厅 / 实验室物件、背包总重与回退；Word/PDF 报告生成。 |
| 第二轮 GUI 实现 | 15:55 左右开始分析 Swing 接入点；15:58 控制器与既有测试增至 57 项通过；16:02:21 提交 `e196e71`。界面冒烟发现侧栏布局裁剪并调整；随后完成截图与文档。 |
| 第二轮测试与交付 | 16:02:24 提交 `5be1f91`；57/57 自动测试通过，严格 javac/javadoc 通过；可执行 jar 启动真实窗口；16:04:26 提交 `30890f1` 更新说明、英文截图与报告。 |
| 第三轮汉化 | 16:11左右我提出汉化；新增 GameText（ENGLISH/CHINESE）、中文房间与物品文本、中文命令别名及中文字体；16:15 英文 57 项回归通过、新增中文 6 项后 63/63 通过；修正 Javadoc 后严格检查通过；16:17:25 提交 `d0c335c`、16:17:28 提交 `2242c8a`，随后更新中文截图与文档。 |
| 第四轮三校区文字地图 | 12-26 10:36左右我反思后决定撤销脱离原文字冒险的尝试，回到文字版并按南湖、鉴湖、马房山三校区扩大地图；检索官方命名页面、PDF及公开平面图，整理43个地标/双语说明/资料边界；实现CampusMap、地图命令、到访进度，默认入口Main；调试路径与测试，10:44:43提交`02aced7`、10:44:46提交`6409029`，随后同步证据与报告。 |

四轮实现分布在两个真实工作时段；未把计划中的百分比估算伪造成详细工时，也未修改作者日期或提交时间；记录精确到可核验的提交时间。开发计划与约定见 [`docs/development-plan.md`](docs/development-plan.md)。

### 7.3 过程中的问题与处理

1. **从一开始错误使用 Use this template**：初次创建的仓库是 `Generated from ...` 的独立副本而非 Fork，没有上游分叉关系与原提交历史。纠正为从模板页点击 Fork，Web 页面显示 `forked from wutaise/world-of-zuul-1-template`，GitHub API 返回 `fork=true`，远端 `origin` 为个人 Fork、`upstream` 为原模板。教训：实训过程痕迹与正确仓库关系必须从第一步保持，不能只看文件是否相似。
2. **工具链从零补齐**：开始时只有 GitHub Desktop。安装 JDK 后旧终端 PATH 未更新；新终端从系统环境读取到 Temurin 21 并成功运行 `java/javac`。为不污染系统环境并便于复现，使用 Maven Wrapper 把构建入口纳入仓库。
3. **推送认证交互**：命令行 Git 使用系统 Git Credential Manager 时进入交互授权提示，不是仓库权限或提交失败；保留已创建的本地提交，待通过已授权的 GitHub 客户端 / 交互登录完成推送后核对远端。此过程说明本地 commit 与远端可见成果是两件事，最终以远端分支指针为准。
4. **测试先失败再转绿**：见 D1。保留首次失败记录而非只写通过结果，是对测试有效性和过程真实性的验证。
5. **随机性导致测试不稳定**：直接 `new Random()` 或静态随机使“饼干在哪”不可重复。通过依赖注入随机源，让生产默认真随机、测试可固定或完全控制，同时校验不变量（始终恰好一个）。
6. **GUI 线程与可测试性**：Swing 组件只能在事件调度线程访问，若把游戏规则写进按钮监听器将无法无窗口测试。通过 `GameSession` 纯控制层复用 `Game.processCommand()`，窗口只做展示与事件转发；既避免逻辑重复，也让 8 项控制器测试无显示环境即可执行。
7. **GUI 布局裁剪**：见 D5。边界数据表明侧栏首选宽被内容撑大且出口按钮高度小于 Nimbus 实际高度；通过显式宽度、满宽纵向布局和统一高度修复，而非仅凭截图目测。最终自渲染截图来自真实组件绘制，不伪造界面外观。
8. **汉化不破坏英文回归**：若直接把原 Game 英文文本替换成中文，会破坏 57 项回归测试及原控制台行为。采用 `GameText` 双语资源并让默认构造器仍用 ENGLISH、GUI 显式注入 CHINESE，实现领域规则零复制、英文回归全部通过，再新增 6 项中文测试验证；`javadoc` 首次报 29 处简短注释缺描述也已规范修复。
9. **按真实校园扩大文字地图**：官方地图资料丰富但没有直接可用的房间图；采用“官方命名方案+公开平面关系→43地点抽象图+可核验反向出口+全图BFS+真实脚本走通三校区”的方法，将研究变成可运行代码。新增命令仍只注册处理器不写分派if链；地标背景通过Room可选字段对旧房间零影响；英文文字自然度与测试中的路线错误均按D7/D8修正。资料边界、示意属性与不复制官网图件均明示，未把估算距离说成实测。

## 8. 任务总结

### 8.1 功能完成情况

- 原 `help`、`go`、`quit` 三命令兼容，九个合法命令均可执行。
- 房间可存任意数量物件；`look` 显示位置、出口、物件详情及重量。
- `back` 可按真实访问历史多级回退，无历史时不移动且友好提示。
- 独立 `Player` 统一维护当前位置、背包、容量与历史；拾取 / 超重 / 单件丢弃 / 全部丢弃 / 整理报告 / 魔法饼干扩容均可用，失败路径不破坏状态。
- 第二轮新增 Java Swing 图形窗口与可执行 jar 默认入口：地图高亮、方向 / 拾取 / 丢弃 / 快捷按钮、容量进度条、活动记录和命令框均实际可用；原控制台入口保留。
- 第三轮新增简体中文完整汉化：当轮默认 GUI 的标题、菜单、按钮、房间、物品、提示、日志、地图与方向均为中文，支持“查看/前往 东/拾取 地图/丢弃 全部/吃 魔法饼干”等中文命令；英文原命令词与原英文控制台保留可用；第四轮后该窗口为显式经典入口。
- 第四轮按武汉理工大学南湖、鉴湖、马房山三片区扩大文字版：5→43个可步行地点，每处真实地标名、双语背景说明，新增`地图/map`文字地图/探索进度，全部双向四向连通；原七件物件/随机唯一魔法饼干/全部旧命令规则不变。默认jar用中文 `GuiMain` 打开43节点可视化三校区界面，金色当前节点、亮蓝出口线、按钮/输入框/日志与真实模型同步；`CampusMapPainter`只读领域对象；纯文字 `Main` 与 `--english` 仍可显式运行。真实脚本23次移动穿越三校区到东院图书馆验证24/43已探；GUI按钮点击到鉴湖大门截图与离屏测试验证高亮。
- 源码 Javadoc 覆盖完整，JUnit 89 项通过；`javac -Xlint:all -Werror`、`javadoc -Xdoclint:all -Werror` 通过；可重复的 Maven Wrapper 构建、真实 `GuiMain` 可视化窗口与纯文字 `Main` 均已验证。

### 8.2 不足与可继续改进点

- 三校区地图是依据公开命名方案和示意平面整理的43地点简化图，不是实时GPS/导航或测绘：道路距离、未列入的建筑、宿舍细分和部分支路被压缩，只支持四向图移动；三校区路线为示意，不应作为现实出行依据。未验证其它操作系统/字体，未实现联网多人或数据库持久化。
- 物件名称按单词交互，不支持带空格的名称；若要支持可扩展解析器引号词法，但这超出基本要求。
- 属性（容量、初始物品、奖励）定义为常量 / 初始化代码，后续可外置为配置文件。
- 可继续添加 JaCoCo 覆盖率、Checkstyle、持续集成构建；本实践只声称执行了已记录的测试，不宣称覆盖率数字。
- 未进行 Java 8 实机兼容性验证；Maven 以 release 17 编译，在 JDK 21 成功运行。README 中原始样例未限定具体 JDK。

### 8.3 体会

这次实践最直接的收获是把“能工作”与“易演进、可验证”区分开。原代码只有五个房间也能运行，但新增一个命令要修改中央分支、无法给房间放物件，逻辑和 I/O 绑死。通过把小而明确的职责交给 `Item`、`Room`、`Player`，用处理器注册表承担扩展点，再用注入依赖和边界断言验证，才能在扩展功能时仍保持原始行为可回归。增加 GUI、汉化和三校区文字地图时沿用同一原则：界面/语言/地图数据是不同关注点，`Game` 负责编排；第四轮新增 `CampusMap`、Room 可选说明与 map 处理器即可把地图从5房扩到真实校园43地标，核心规则与旧测试不复制、不破坏。四次迭代也说明资料研究、来源记录和诚实说明简化边界与代码测试同样重要。同时，版本历史、测试失败和修正记录本身就是软件过程的重要部分，应与最终代码一起保留。

## 9. 参考资料

1. 课程仓库模板. `README.md`: 软件工程实训任务一：代码规范与标注. 继承自 wutaise/world-of-zuul-1-template.
2. 课程资料. 《软件工程实践课程说明（2026 秋季）》及《c7-样例工程结构基本说明》.
3. JUnit Team. JUnit 5 User Guide (v5.11.4). <https://junit.org/junit5/docs/5.11.4/user-guide/>.
4. Oracle. *Java Platform, Standard Edition 21 API Specification*. <https://docs.oracle.com/en/java/javase/21/docs/api/>.
5. Oracle. *Javadoc Tool* 与 *How to Write Doc Comments for the Javadoc Tool*. <https://www.oracle.com/technical-resources/articles/java/javadoc-tool.html>.
6. Apache Maven Project. *Maven – Introduction to the POM* / *Maven Wrapper*. <https://maven.apache.org/guides/introduction/introduction-to-the-pom.html>.
7. Gamma E., Helm R., Johnson R., Vlissides J. *Design Patterns: Elements of Reusable Object-Oriented Software*. Addison-Wesley, 1994（命令模式、策略与组合复用思想）.
8. Oracle. *Creating a GUI With Swing — The Java Tutorials* [EB/OL]. <https://docs.oracle.com/javase/tutorial/uiswing/>.


## 第五轮及终稿补充（2026-12-26 晚）

按我最后提出的需求，游戏追加15格体力、三食堂/三种普通食物与每5步空食堂补货、随机书包与最大15kg容量、3组电池/主板/显示器自动合成3台电脑及彩带动画、每局随机两位老师和8种随机魔法物品（传送门1.5kg、护盾1.0kg、暂停怀表0.7kg、调虎离山铃1.1kg、寻物罗盘0.5kg、百宝零件盒1.2kg、回神香囊0.4kg、轻身羽毛0.3kg）、被抓/获胜结束与重开。老师AI最终改为主动追捕：每步只选到玩家最短路径减1的出口。GUI每个背包物品卡有一键“吃/使用”和“丢弃”按钮，启动自动弹出滚动游戏帮助且“游戏帮助”常驻工具栏。最后按用户要求扩充路线：原51条边+29条游戏平衡捷径=80条无向边，43个地点的度数全部为3或4；31处四向（31/43=72.09%）与12处三向（12/43=27.91%）是最接近70/30且满足奇偶性的分配（30×4+13×3=159为奇数不可实现）。新增连边只是游戏示意，不是实际道路。最终18个生产源文件、13个测试类、89项JUnit测试全部通过，严格javac/javadoc通过；最终Word/PDF报告已按以上内容重生成并核验目录。
