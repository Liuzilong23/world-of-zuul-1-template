# 基线分析与结构说明

## 1. 分析范围

- 分析日期：2026-12-25
- 分析对象：个人 Fork 仓库 `Liuzilong23/world-of-zuul-1-template`，初始提交 `9c68839`（上游最后修改 README 的提交）。
- 样例性质：Java 控制台文字冒险游戏，玩家在校园的 5 个房间之间按方向移动。
- 运行环境：Windows、Eclipse Temurin JDK 21.0.13.1、Git 2.54.0。

## 2. 基线运行结果

使用 JDK 21 将 `src` 下全部 Java 源文件编译到独立临时目录，未修改仓库内容，编译成功。以脚本输入依次执行 `help`、`foo`、`go`、`go north`、`go east`、`go east`、`quit`，程序正常输出欢迎信息、帮助、错误提示、移动后的房间描述并正常退出。

基线已经具备的能力：

1. 从标准输入循环读取命令；支持 `go`、`help`、`quit`。
2. 固定地图：`outside` 与 `theater`、`pub`、`lab` 相连，`lab` 与 `office` 相连。
3. 支持查看房间名称与出口、按方向移动、结束游戏。

基线存在的主要问题：

1. `Game.processCommand()` 使用连续的 `if/else if` 分派命令。每增加一个命令都要修改该方法，职责会持续膨胀，不符合开闭原则。
2. `Game` 直接依赖控制台和 `Scanner`，输入输出难以在单元测试中隔离。
3. `Room` 只能保存描述与出口，无法承载物件；没有玩家对象与物品 / 负重模型。
4. 没有回退移动能力，也没有库存查看和物件交互能力。
5. 除 `Game` 外大多数类缺少类级和方法级 Javadoc；没有单元测试和可重复的测试构建配置。

## 3. 初始类图

```mermaid
classDiagram
    class Main {
        <<entry point>>
        +main(String[] args)$ void
    }
    class Game {
        -Parser parser
        -Room currentRoom
        +Game()
        +play() void
        -createRooms() void
        -printWelcome() void
        -processCommand(Command command) boolean
        -printHelp() void
        -goRoom(Command command) void
        -quit(Command command) boolean
    }
    class Parser {
        -CommandWords commands
        -Scanner reader
        +Parser()
        +getCommand() Command
        +showCommands() void
    }
    class CommandWords {
        -String[] validCommands$
        +CommandWords()
        +isCommand(String aString) boolean
        +showAll() void
    }
    class Command {
        -String commandWord
        -String secondWord
        +Command(String firstWord, String secondWord)
        +getCommandWord() String
        +getSecondWord() String
        +isUnknown() boolean
        +hasSecondWord() boolean
    }
    class Room {
        -String description
        -HashMap~String,Room~ exits
        +Room(String description)
        +setExit(String direction, Room neighbor) void
        +getShortDescription() String
        +getLongDescription() String
        -getExitString() String
        +getExit(String direction) Room
    }

    Main ..> Game : creates and starts
    Game --> Parser : owns
    Game --> Room : current room
    Game ..> Command : processes
    Parser --> CommandWords : validates with
    Parser ..> Command : creates
    CommandWords --> Command : supplies command words
    Room --> Room : exits 0..*
```

## 4. 各类职责

| 类 | 初始职责 |
|---|---|
| `Main` | 创建 `Game` 实例并调用 `play()`，是唯一入口。 |
| `Game` | 初始化 5 个房间及其出口，控制欢迎、输入循环、命令处理和游戏结束；承担了过多职责。 |
| `Parser` | 从 `Scanner` 读取一行并拆分前两个单词，用 `CommandWords` 判断第一个单词是否合法，返回 `Command`。 |
| `CommandWords` | 保存合法命令词数组，提供合法性判断与帮助列表输出。 |
| `Command` | 不可变命令值对象的雏形，保存命令词与可选的第二单词，支持判断未知命令和是否有参数。当前字段未声明为 `final`。 |
| `Room` | 保存房间短描述及方向到相邻房间的映射，生成长描述和出口说明。 |

## 5. 初始对象协作者

```mermaid
sequenceDiagram
    actor User as 玩家
    participant Main
    participant Game
    participant Parser
    participant CommandWords
    participant Room
    Main->>Game: new Game()
    Game->>Room: 创建并连接 5 个房间
    Game->>Parser: new Parser()
    Main->>Game: play()
    loop 直到 quit
        Game->>Parser: getCommand()
        Parser->>CommandWords: isCommand(word1)
        Parser-->>Game: Command
        Game->>Game: processCommand(command)
        opt go 且有出口
            Game->>Room: getExit(direction)
            Game->>Room: getLongDescription()
        end
    end
```

## 6. 改进与扩充选题

在保持原命令行为兼容的基础上，计划完成三项功能扩充，并单独完成命令分派重构：

| 编号 | 来源 | 选题 | 验收要点 |
|---|---|---|---|
| 改进 1 | README 任务要求 3 | 用命令处理器注册表替换 `processCommand()` 的 `if/else if` 链 | 每个命令有独立处理方法；主分派只做一次查表；原 `go/help/quit` 行为不回归；新增命令无需改动分派链。 |
| 扩充 1 | README 功能扩充参考 1 | 房间可存放任意数量物件，新增描述 / 重量值及 `look` 命令 | 一个房间可放多个物件；`look` 展示房间、出口、所有物件描述和重量；物件可被移动。 |
| 扩充 2 | README 功能扩充参考 3 | 支持连续回退的 `back` 命令 | 每次 `back` 回到此前访问的房间；重复使用可沿访问历史退回起点；无历史时给出提示。 |
| 扩充 3 | README 功能扩充参考 5 | 独立 `Player` 类、负重背包及 `take` / `drop` / `items` / `eat cookie` | 玩家保存姓名、当前位置、所持物件；总重不超过上限；超重拒绝并提示；可按名或全部丢弃；`items` 同时列出房间与背包及总重；可以找到并吃掉魔法饼干增加负重上限。 |

## 7. 约束与设计原则

- 使用 JDK 21 开发和验证，另加 Maven / JUnit 5 作为可重复的测试入口。
- 保留原有控制台英文交互风格与基础命令语义，新增命令沿用统一提示方式。
- 面向对象职责划分：`Item` 表示物件值对象，`Room` 管理房间物件，`Player` 管理位置、历史、库存和负重，`Game` 负责游戏流程与输出，`Parser` 只负责输入解析。
- 所有源代码文件补充 Javadoc 与必要的关键语句注释，注释说明意图而不复述语法。
- 每次可独立验证的改动单独提交并推送到个人 Fork；不直接向模板上游提交。

