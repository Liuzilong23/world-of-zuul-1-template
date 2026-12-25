# 软件工程实践（一）个人实践报告

- 项目：World of Zuul 文本冒险游戏
- 个人仓库：<https://github.com/Liuzilong23/world-of-zuul-1-template>
- 基线提交：`9c68839`（继承自 `wutaise/world-of-zuul-1-template`）
- 实践日期：2026-12-25
- 开发语言与平台：Java 17 编译目标、JDK 21 运行与验证；Windows

## 摘要

本实践在保留 World of Zuul 原始 `go`、`help`、`quit` 行为的基础上，先完成基线运行、结构分析和 Javadoc 标注，再针对 `Game.processCommand()` 的条件分支分派问题进行面向对象重构，并完成三项功能扩充：房间物件与 `look` 命令、可连续回退的 `back` 命令、独立 `Player` 类及带负重限制的背包系统。新增 JUnit 5 自动化测试 46 项，最终全部通过；所有源代码、测试和文档均纳入 Git 版本管理并提交到个人 Fork。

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
| Javadoc 标注全部源码 | 10 个生产源文件全部有包/类/方法/字段说明，关键步骤有行内注释 | `javadoc -Xdoclint:all` 通过，§5 |
| 改进分派设计 | 新增 `CommandHandler` 函数式接口与处理器注册表 | §3.2、`Game.processCommand()` |
| 约三项功能扩充 | ① 房间物件与 `look`；② 多级 `back`；③ `Player`/负重背包/魔法饼干 | §4 |
| 编写并执行单元测试 | 6 个测试类 + 1 个集成测试类，共 46 个测试 | §6、[`docs/testing.md`](docs/testing.md) |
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

### 4.4 最终命令帮助

```text
help  go  quit  look  back  take  drop  items  eat
```

命令词和方向、物件名均不区分大小写。解析时统一转小写，多余第三个及以后单词按原样例逻辑忽略；空行是未知命令；输入到达 EOF 被当作 `quit`，避免测试或管道输入结束时抛出未捕获异常。

## 5. 代码注释与编码规范

- 包 `cn.edu.whut.sept.zuul` 增加 `package-info.java`，说明包职责与入口。
- 所有生产类、接口、字段、构造器、方法均补充中文 Javadoc；带参数、返回值的写明 `@param`、`@return`，异常契约写明 `@throws`，接口与扩展点标明 `@since 2.0`。
- 对关键数据流和分支编写“为什么”的注释：例如未知命令为何保留第二单词、拾取为何先加入玩家再移出房间、吃掉饼干为何先移除再扩容、浮点颜色如何避免误拒、EOF 为何视为退出。
- 统一 Allman 大括号、4 空格缩进、类型与方法 camelCase、常量 `UPPER_SNAKE_CASE`、包名全小写；`CommandWords` 用不可变 `List.contains` 取代显式数组循环，`Room` 的出口拼接由反复字符串相加改为 `StringBuilder`。
- `Command` 字段设为 `final`，`Item` 为 `final` 不可变类；`CommandWords` 使用不可变 `List.of`；返回列表采用不可变快照，避免外部绕过类方法篡改内部状态。
- 保留原有类的历史作者标注，并更新版本为 2.0；未删除 README 的原始任务说明，只在其后追加“本地运行与测试”说明。
- 使用 `javac -Xlint:all` 编译及 `javadoc -Xdoclint:all` 检查，最终无编译警告、无 Javadoc 警告。

## 6. 测试

### 6.1 测试工具与可重复性

项目原本无构建文件。新增 `pom.xml`：保留原模板 `src/` 布局，配置 Java 17 release、JUnit Jupiter 5.11.4 和 Surefire 3.5.2，并提供 Maven Wrapper（仅脚本模式，首次需联网下载 Maven 3.9.16 与测试依赖）。执行命令：

```powershell
.\mvnw.cmd clean test
```

### 6.2 测试组成与最终结果

| 测试类 | 用例数 | 重点 |
|---|---:|---|
| `CommandTest` | 3 | 命令值对象、未知命令、参数 |
| `CommandWordsTest` | 4 | 九命令词表、非法输入、不可变视图、输出 |
| `ParserTest` | 6 | 大小写 / 空白 / 多余词、未知 / 空行、EOF、注入输出 |
| `ItemTest` | 3 | 不可变属性、显示格式、空值与非法重量 |
| `RoomTest` | 6 | 出口、多物件 / 重名、重量、描述、非法参数 |
| `PlayerTest` | 8 | 容量边界、浮点误差、拾取 / 丢弃、扩容、回退 |
| `GameTest` | 16 | 真实命令流、房间 / 库存报告、超重一致性、吃饼干、随机注入、退出 |
| **合计** | **46** |  |

最终 Maven 输出：`Tests run: 46, Failures: 0, Errors: 0, Skipped: 0`、`BUILD SUCCESS`。测试分布于 7 个测试类，既测试实体边界，也测试真实 `play()` 主循环兼容性。更多矩阵、日志摘要与手工验收记录见 [`docs/testing.md`](docs/testing.md)。

### 6.3 缺陷与修正

| 编号 | 发现阶段 | 现象 | 原因 | 修正 / 验证 |
|---|---|---|---|---|
| D1 | 首次 `mvn test` | 45/46 通过，`GameTest.takeRejectsOverweightAndKeepsBothLocationsConsistent` 期待“剩余 0.5 kg”失败 | 用例同时先带 `map` 0.5 kg 和 `laptop` 4.5 kg，负载已满，实际剩余 0.0 kg；是测试预期算错，不是程序超重逻辑错误 | 修改场景为只携带 `laptop` 4.5 kg 后尝试 `battery` 1.0 kg，剩余正好 0.5 kg；增加背包数量、重量、房间仍有 battery、背包无 battery 的断言。重跑 46/46 通过。 |
| D2 | Javadoc 校验 | 首次 `javadoc -Xdoclint:all` 报 `Game`、`Main` 缺注释；`Main` 还有隐式默认构造器警告 | 原模板把 `Game` 类注释写在 `package` 之前导致不附着；`Main` 未显式声明构造器 | 将类注释移到 package 之后、补充 `Main` 类与构造器注释，并把入口构造器设为 private；最终 Javadoc 检查通过。 |
| D3 | 初始结构分析 | 初始 5 个房间均无物件，但要求“无物件时显示 `Items: none`”的界面分支没有自然触发点 | 每个房间都放入普通物件或随机饼干，集成路径永远不空 | 在 `RoomTest.emptyRoomDescriptionSaysItemsNone` 直接测试空房间，并让 `printItems` 覆盖空库存 `(none)`；区分展示层状态与预设地图。 |

## 7. 版本管理与个人软件过程

### 7.1 Git 提交记录

所有实现提交均位于个人 Fork 的 `master` 分支，提交作者为仓库本地配置的 GitHub 身份 `Liuzilong23`，不改全局 Git 配置。实际提交顺序：

| 提交 | 时间（+08:00） | 类型 | 内容 |
|---|---|---|---|
| `da7e936` | 2026-12-25 12:12:40 | docs | 记录基线分析、初始 UML、开发计划与约定 |
| `e4f066d` | 2026-12-25 12:17:52 | build | 增加 Maven、JUnit 5 配置与构建产物忽略规则 |
| `afb5f30` | 2026-12-25 12:18:20 | docs | 为基线全部源代码补充 Javadoc 与包说明 |
| `6109447` | 2026-12-25 12:19:17 | feat | 命令处理器注册表重构 + 三项功能扩充的完整实现 |
| `afa8312` | 2026-12-25 12:20:48 | test | 领域单元测试和游戏流程集成测试 |
| `ca254d5` | 2026-12-25 12:21:27 | build | Maven Wrapper 与跨平台行尾约定 |

此后文档更新（README、REPORT、测试记录、最终报告）单独提交并推送。提交前核对 `git status` 工作区无遗漏的未跟踪源文件；`target/`、`.idea/`、`out/` 等构建 / IDE 产物均在 `.gitignore` 中，不进入历史。

### 7.2 PSP 式活动时间线

本次实践使用 Git 提交时间作为客观里程碑。开发集中在 2026-12-25 的一次会话中：

| 活动 | 实际观察 / 记录 |
|---|---|
| 环境与基线 | GitHub 注册、Fork 纠正为真实 Fork、安装 GitHub Desktop / JDK 21 / IntelliJ IDEA；12:11 左右编译运行原始项目，基线输出保存于分析记录。 |
| 需求、计划与结构 | `da7e936` 12:12:40 固化计划与基线 UML；计划按三轮读题→标注→设计→编码→测试→报告推进。 |
| 构建、标注、实现、测试 | 12:17:52 建 Maven；12:18:20 Javadoc 里程碑；12:19:17 完成重构与三项功能；12:20:48 固化 46 项测试；12:21:27 加分发包装。 |
| 验收与总结 | 手工脚本确认九个命令、报告厅 / 实验室物件、背包总重与回退；整理测试文档、项目报告与最终报告模板。 |

实际集中在很短的会话内完成，未把计划中的百分比估算伪造成详细工时；记录精确到可核验的提交时间。开发计划与约定见 [`docs/development-plan.md`](docs/development-plan.md)。

### 7.3 过程中的问题与处理

1. **从一开始错误使用 Use this template**：初次创建的仓库是 `Generated from ...` 的独立副本而非 Fork，没有上游分叉关系与原提交历史。纠正为从模板页点击 Fork，Web 页面显示 `forked from wutaise/world-of-zuul-1-template`，GitHub API 返回 `fork=true`，远端 `origin` 为个人 Fork、`upstream` 为原模板。教训：实训过程痕迹与正确仓库关系必须从第一步保持，不能只看文件是否相似。
2. **工具链从零补齐**：开始时只有 GitHub Desktop。安装 JDK 后旧终端 PATH 未更新；新终端从系统环境读取到 Temurin 21 并成功运行 `java/javac`。为不污染系统环境并便于复现，使用 Maven Wrapper 把构建入口纳入仓库。
3. **推送认证交互**：命令行 Git 使用系统 Git Credential Manager 时进入交互授权提示，不是仓库权限或提交失败；保留已创建的本地提交，待通过已授权的 GitHub 客户端 / 交互登录完成推送后核对远端。此过程说明本地 commit 与远端可见成果是两件事，最终以远端分支指针为准。
4. **测试先失败再转绿**：见 D1。保留首次失败记录而非只写通过结果，是对测试有效性和过程真实性的验证。
5. **随机性导致测试不稳定**：直接 `new Random()` 或静态随机使“饼干在哪”不可重复。通过依赖注入随机源，让生产默认真随机、测试可固定或完全控制，同时校验不变量（始终恰好一个）。

## 8. 任务总结

### 8.1 功能完成情况

- 原 `help`、`go`、`quit` 三命令兼容，九个合法命令均可执行。
- 房间可存任意数量物件；`look` 显示位置、出口、物件详情及重量。
- `back` 可按真实访问历史多级回退，无历史时不移动且友好提示。
- 独立 `Player` 统一维护当前位置、背包、容量与历史；拾取 / 超重 / 单件丢弃 / 全部丢弃 / 整理报告 / 魔法饼干扩容均可用，失败路径不破坏状态。
- 源码 Javadoc 覆盖完整，JUnit 46 项通过，可重复的 Maven Wrapper 构建已生效。

### 8.2 不足与可继续改进点

- 当前交互为控制台英文界面，属于“基本实现”；未实现 README 的可选网络多人、图形界面、数据库持久化。
- 物件名称按单词交互，不支持带空格的名称；若要支持可扩展解析器引号词法，但这超出基本要求。
- 属性（容量、初始物品、奖励）定义为常量 / 初始化代码，后续可外置为配置文件。
- 可继续添加 JaCoCo 覆盖率、Checkstyle、持续集成构建；本实践只声称执行了已记录的测试，不宣称覆盖率数字。
- 未进行 Java 8 实机兼容性验证；Maven 以 release 17 编译，在 JDK 21 成功运行。README 中原始样例未限定具体 JDK。

### 8.3 体会

这次实践最直接的收获是把“能工作”与“易演进、可验证”区分开。原代码只有五个房间也能运行，但新增一个命令要修改中央分支、无法给房间放物件，逻辑和 I/O 绑死。通过把小而明确的职责交给 `Item`、`Room`、`Player`，用处理器注册表承担扩展点，再用注入依赖和边界断言验证，才能在扩展功能时仍保持原始行为可回归。同时，版本历史、测试失败和修正记录本身就是软件过程的重要部分，应与最终代码一起保留。

## 9. 参考资料

1. 课程仓库模板. `README.md`: 软件工程实训任务一：代码规范与标注. 继承自 wutaise/world-of-zuul-1-template.
2. 课程资料. 《软件工程实践课程说明（2026 秋季）》及《c7-样例工程结构基本说明》.
3. JUnit Team. JUnit 5 User Guide (v5.11.4). <https://junit.org/junit5/docs/5.11.4/user-guide/>.
4. Oracle. *Java Platform, Standard Edition 21 API Specification*. <https://docs.oracle.com/en/java/javase/21/docs/api/>.
5. Oracle. *Javadoc Tool* 与 *How to Write Doc Comments for the Javadoc Tool*. <https://www.oracle.com/technical-resources/articles/java/javadoc-tool.html>.
6. Apache Maven Project. *Maven – Introduction to the POM* / *Maven Wrapper*. <https://maven.apache.org/guides/introduction/introduction-to-the-pom.html>.
7. Gamma E., Helm R., Johnson R., Vlissides J. *Design Patterns: Elements of Reusable Object-Oriented Software*. Addison-Wesley, 1994（命令模式、策略与组合复用思想）.
