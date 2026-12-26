package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Scanner;
import java.util.Set;

/**
 * World of Zuul 文本冒险游戏的流程控制器与对象组装入口。
 *
 * <p>{@code Game} 负责创建并连接房间、放置初始物件、创建玩家、注册命令处理器，
 * 以及在 {@link #play()} 中反复读取并执行命令。具体领域规则分别由
 * {@link Room}、{@link Item} 和 {@link Player} 封装；本类主要负责交互编排，
 * 并通过 {@link CommandHandler} 注册表把命令词映射到独立处理函数。</p>
 *
 * <p>默认构造器启动依据武汉理工大学三校区资料整理的 43 地点文字世界；包级构造器
 * 为既有五房间规则保留，并允许测试注入输入输出流和 {@link Random}。</p>
 *
 * @author Michael Kölling and David J. Barnes
 * @author Liuzilong23
 * @version 2.0
 */
public class Game
{
    /** 新玩家的初始负重上限，单位为千克。 */
    public static final double INITIAL_CARRY_CAPACITY = 5.0;

    /** 吃掉一个魔法饼干后永久增加的负重上限，单位为千克。 */
    public static final double MAGIC_COOKIE_BONUS = 5.0;

    /** 魔法饼干在命令与物件模型中的名称。 */
    public static final String MAGIC_COOKIE_NAME = "cookie";

    /** 读取并解释用户输入的命令解析器。 */
    private final Parser parser;

    /** 全部游戏提示和结果的输出目标。 */
    private final PrintStream out;

    /** 当前玩家，集中保存位置、历史、库存和负重。 */
    private final Player player;

    /** 游戏初始化时创建的全部房间，仅用于状态查询与测试。 */
    private final List<Room> rooms;

    /** 命令词到处理函数的注册表；保持插入顺序便于调试。 */
    private final Map<String, CommandHandler> commandHandlers;

    /** 当前游戏实例使用的界面语言。 */
    private final GameText text;

    /** 扩展三校区地图；旧五房间模式为 {@code null}。 */
    private final CampusMap campus;

    /** 本次游戏中至少到访过一次的房间，用于“地图”探索进度。 */
    private final Set<Room> visitedRooms;

    /** 三校区模式的随机源：生成老师、老师移动、传送目的地。 */
    private final Random random;
    /** 当前巡逻老师；旧五房间模式为空。 */
    private final List<Teacher> teachers = new ArrayList<>();
    /** 玩家累计成功普通移动步数，用于食堂每五步补货。 */
    private int stepsTaken;
    /** 暂停怀表剩余的免老师移动回合数。 */
    private int pausedTeacherTurns;
    /** 是否已使用寻物罗盘。 */
    private boolean compassActive;
    /** 是否成功拼装三台电脑。 */
    private boolean won;
    /** 是否被老师抓住。 */
    private boolean caught;
    /** 本局最大普通移动步数、以及结束时停留的步数供GUI动画使用由会话读取。 */

    /**
     * 创建使用标准输入输出、普通随机源和中文的三校区文字游戏。
     */
    public Game()
    {
        this(new Scanner(System.in), System.out, new Random(), GameText.CHINESE, true);
    }

    /**
     * 创建使用指定输入、输出和随机源的完整游戏，供自动化测试注入依赖。
     *
     * @param input 提供命令文本的扫描器，不能为 {@code null}
     * @param output 接收全部游戏输出的打印流，不能为 {@code null}
     * @param random 决定魔法饼干初始房间的随机源，不能为 {@code null}
     * @throws NullPointerException 当任一参数为 {@code null} 时抛出
     */
    Game(Scanner input, PrintStream output, Random random)
    {
        this(input, output, random, GameText.ENGLISH, false);
    }

    /**
     * 创建使用指定输入、输出、随机源和界面语言的完整游戏。
     *
     * @param input 提供命令文本的扫描器，不能为 {@code null}
     * @param output 接收全部游戏输出的打印流，不能为 {@code null}
     * @param random 决定魔法饼干初始房间的随机源，不能为 {@code null}
     * @param text 提示、房间与物品文本的语言，不能为 {@code null}
     * @throws NullPointerException 当任一参数为 {@code null} 时抛出
     */
    Game(Scanner input, PrintStream output, Random random, GameText text)
    {
        this(input, output, random, text, false);
    }

    /**
     * 创建指定语言的三校区文字游戏或旧五房间游戏。
     *
     * @param input 输入扫描器
     * @param output 输出流
     * @param random 随机源
     * @param text 语言资源
     * @param campusMode 为 {@code true} 使用 43 地点三校区地图，否则使用旧五房间布局
     */
    private Game(Scanner input, PrintStream output, Random random, GameText text, boolean campusMode)
    {
        this(input, output, random, text,
                campusMode ? new CampusMap(text, random) : null);
    }

    /**
     * 创建使用给定三校区地图的文字游戏；{@code campus} 为 {@code null} 时使用旧五房间布局。
     *
     * @param input 提供命令文本的扫描器，不能为 {@code null}
     * @param output 接收全部游戏输出的打印流，不能为 {@code null}
     * @param random 随机源，不能为 {@code null}
     * @param text 提示、房间与物品文本的语言，不能为 {@code null}
     * @param campus 三校区地图；{@code null} 表示旧五房间兼容模式
     * @throws NullPointerException 当必需参数为 {@code null} 时抛出
     */
    Game(Scanner input, PrintStream output, Random random, GameText text, CampusMap campus)
    {
        Objects.requireNonNull(input, "input must not be null");
        this.out = Objects.requireNonNull(output, "output must not be null");
        Objects.requireNonNull(random, "random must not be null");
        this.text = Objects.requireNonNull(text, "text must not be null");
        this.random = Objects.requireNonNull(random, "random must not be null");

        this.campus = campus;
        this.rooms = campus == null ? createRooms(random) : campus.rooms();
        this.player = new Player(text.playerName(), rooms.get(0), INITIAL_CARRY_CAPACITY);
        this.visitedRooms = Collections.newSetFromMap(new IdentityHashMap<>());
        visitedRooms.add(player.getCurrentRoom());
        this.parser = new Parser(input, out, text);
        this.commandHandlers = new LinkedHashMap<>();
        registerCommandHandlers();
        if(campus != null)
        {
            spawnTeachers();
        }
    }

    /**
     * 创建 5 个房间、设置双向出口并放置普通物件与随机位置的魔法饼干。
     *
     * @param random 用于从等概率候选房间中选择魔法饼干位置的随机源
     * @return 按创建顺序保存的全部房间
     */
    private List<Room> createRooms(Random random)
    {
        Room outside = new Room(text.roomDescription("outside"), text);
        Room theater = new Room(text.roomDescription("theater"), text);
        Room pub = new Room(text.roomDescription("pub"), text);
        Room lab = new Room(text.roomDescription("lab"), text);
        Room office = new Room(text.roomDescription("office"), text);

        // 保持原模板的房间拓扑：outside 连接 theater、pub、lab，lab 连接 office。
        outside.setExit("east", theater);
        outside.setExit("south", lab);
        outside.setExit("west", pub);
        theater.setExit("west", outside);
        pub.setExit("east", outside);
        lab.setExit("north", outside);
        lab.setExit("east", office);
        office.setExit("west", lab);

        // 每个房间可存放任意数量物件；总重和组合用于展示、拾取与超重场景。
        outside.addItem(new Item(text.itemName("map"), text.itemDescription("map"), 0.5));
        theater.addItem(new Item(text.itemName("notebook"), text.itemDescription("notebook"), 1.0));
        pub.addItem(new Item(text.itemName("sandwich"), text.itemDescription("sandwich"), 0.3));
        lab.addItem(new Item(text.itemName("laptop"), text.itemDescription("laptop"), 4.5));
        lab.addItem(new Item(text.itemName("battery"), text.itemDescription("battery"), 1.0));
        office.addItem(new Item(text.itemName("printer"), text.itemDescription("printer"), 7.0));

        List<Room> createdRooms = List.of(outside, theater, pub, lab, office);
        // 每次新游戏从 5 个房间中等概率选一个位置放入唯一的魔法饼干。
        int cookieRoomIndex = random.nextInt(createdRooms.size());
        createdRooms.get(cookieRoomIndex).addItem(new Item(
                text.magicCookieName(),
                text.itemDescription("cookie"),
                0.2));
        return createdRooms;
    }

    /**
     * 把所有合法命令词绑定到各自独立的处理方法。
     *
     * <p>该方法是命令分派唯一的集中配置点；{@link #processCommand(Command)}
     * 只查表调用，不再关心具体命令数量。</p>
     */
    private void registerCommandHandlers()
    {
        commandHandlers.put("help", this::handleHelp);
        commandHandlers.put("go", this::handleGo);
        commandHandlers.put("quit", this::handleQuit);
        commandHandlers.put("look", this::handleLook);
        commandHandlers.put("back", this::handleBack);
        commandHandlers.put("take", this::handleTake);
        commandHandlers.put("drop", this::handleDrop);
        commandHandlers.put("items", this::handleItems);
        commandHandlers.put("eat", this::handleEat);
        commandHandlers.put("map", this::handleMap);
        commandHandlers.put("use", this::handleUse);
    }

    /**
     * 游戏主控循环：输出欢迎信息并持续读取、执行命令，直到退出命令或输入结束。
     */
    public void play()
    {
        printWelcome();

        boolean finished = false;
        while(!finished)
        {
            Command command = parser.getCommand();
            finished = processCommand(command);
        }
        out.println(text.farewell());
    }

    /**
     * 向玩家输出欢迎信息与起始房间说明。
     */
    private void printWelcome()
    {
        out.println();
        out.println(text.welcomeTitle());
        out.println(text.welcomeSubtitle());
        out.println(text.welcomeHint());
        if(campus != null)
        {
            out.println(campus.welcome(text));
            out.println(text.isChinese()
                    ? "目标：躲开两位老师，凑齐3套电池+主板+显示器自动拼装3台电脑。初始体力15，每走一步-1；吃食堂食物+10，每5步空食堂补货一次。"
                    : "Goal: avoid two teachers and collect 3 sets of battery + mainboard + monitor to build 3 computers. Start with 15 stamina; each move costs 1; food restores 10.");
        }
        out.println();
        out.println(player.getCurrentRoom().getLongDescription());
    }

    /**
     * 分派并执行一条命令。
     *
     * <p>未知命令由解析器保留为 {@code commandWord == null}；本方法先用一次
     * 映射查找取得处理器，再统一调用。命令扩展不会修改本方法的条件分支。</p>
     *
     * @param command 待处理的命令，可以为 {@code null}
     * @return 处理器要求结束游戏时返回 {@code true}，否则返回 {@code false}
     */
    boolean processCommand(Command command)
    {
        if(command == null || command.isUnknown())
        {
            out.println(text.unknownCommand());
            return false;
        }
        if(campus != null && (won || caught) && !"quit".equals(command.getCommandWord()))
        {
            out.println(text.isChinese() ? "本局已结束，请开始新游戏。" : "This game is over. Start a new game.");
            return false;
        }

        CommandHandler handler = commandHandlers.get(command.getCommandWord());
        if(handler == null)
        {
            // 正常解析流程不会进入此分支；保留以保护直接构造 Command 的调用者。
            out.println(text.unknownCommand());
            return false;
        }
        return handler.execute(command);
    }

    /**
     * 处理 {@code help}：打印游戏背景和合法命令列表。
     *
     * @param command 用户命令，本处理器不使用其参数
     * @return 总是返回 {@code false}，游戏继续
     */
    private boolean handleHelp(Command command)
    {
        out.println(text.helpStory());
        out.println();
        out.println(text.helpCommandsHeading());
        parser.showCommands();
        return false;
    }

    /**
     * 处理 {@code go <direction>}：沿指定出口移动并输出新房间说明。
     *
     * @param command 带有目标方向参数的移动命令
     * @return 总是返回 {@code false}，无论移动是否成功游戏都继续
     */
    private boolean handleGo(Command command)
    {
        if(!command.hasSecondWord())
        {
            out.println(text.goWhere());
            return false;
        }

        String direction = command.getSecondWord();
        Room nextRoom = player.getCurrentRoom().getExit(direction);
        if(nextRoom == null)
        {
            out.println(text.noDoor());
            return false;
        }

        if(campus != null)
        {
            if(teacherAt(nextRoom) != null)
            {
                if(player.consumeShield())
                {
                    out.println(text.isChinese() ? "护盾挡下了老师！你被拦在原地，护盾已消耗。" : "A shield blocks the teacher! Your move is cancelled and the shield is consumed.");
                }
                else
                {
                    caught = true;
                    out.println(text.isChinese() ? "你撞见了" + teacherAt(nextRoom).getName() + "，被老师抓住了！游戏结束。" : "You ran into " + teacherAt(nextRoom).getName() + " and were caught. Game over.");
                }
                return false;
            }
            if(!player.consumeMoveStamina())
            {
                out.println(text.isChinese() ? "体力耗尽，走不动了。先吃点东西恢复体力吧。" : "You are out of stamina. Eat something before moving.");
                return false;
            }
            player.moveTo(nextRoom);
            visitedRooms.add(nextRoom);
            out.println(player.getCurrentRoom().getLongDescription());
            afterNormalMove();
            return false;
        }
        // 先记录访问历史并更新玩家位置，再展示新房间（含其物件）。
        player.moveTo(nextRoom);
        visitedRooms.add(nextRoom);
        out.println(player.getCurrentRoom().getLongDescription());
        return false;
    }

    /**
     * 处理 {@code quit}：无参数时请求退出；带参数时提示命令格式错误并继续游戏。
     *
     * @param command 用户输入的退出命令
     * @return 需要退出时为 {@code true}，带有额外参数时为 {@code false}
     */
    private boolean handleQuit(Command command)
    {
        if(command.hasSecondWord())
        {
            out.println(text.quitWhat());
            return false;
        }
        return true;
    }

    /**
     * 处理 {@code look}：重新显示当前房间的位置、出口与全部物件。
     *
     * @param command 用户命令，本处理器不使用其参数
     * @return 总是返回 {@code false}
     */
    private boolean handleLook(Command command)
    {
        out.println(player.getCurrentRoom().getLongDescription());
        return false;
    }

    /**
     * 处理 {@code back}：沿玩家访问历史退回上一个房间，可连续使用直到起点。
     *
     * @param command 用户命令，本处理器不使用其参数
     * @return 总是返回 {@code false}；无历史可退时只输出提示且不改变位置
     */
    private boolean handleBack(Command command)
    {
        if(!player.canGoBack())
        {
            out.println(text.noBack());
            return false;
        }

        if(campus != null)
        {
            Room target = player.getPreviousRoom();
            if(target == null)
            {
                out.println(text.noBack());
                return false;
            }
            if(teacherAt(target) != null)
            {
                if(player.consumeShield())
                {
                    out.println(text.isChinese() ? "护盾挡下了老师！你被拦在原地，护盾已消耗。" : "A shield blocks the teacher! Your retreat is cancelled and the shield is consumed.");
                }
                else
                {
                    caught = true;
                    out.println(text.isChinese() ? "回退方向有" + teacherAt(target).getName() + "，你被老师抓住了！游戏结束。" : "You backed into " + teacherAt(target).getName() + " and were caught. Game over.");
                }
                return false;
            }
            if(!player.consumeMoveStamina())
            {
                out.println(text.isChinese() ? "体力耗尽，走不动了。先吃点东西恢复体力吧。" : "You are out of stamina. Eat something before moving.");
                return false;
            }
        }
        Room previousRoom = player.goBack();
        visitedRooms.add(previousRoom);
        out.println(previousRoom.getLongDescription());
        if(campus != null)
        {
            afterNormalMove();
        }
        return false;
    }

    /**
     * 处理 {@code map}/{@code 地图}：显示三校区文字示意、到访标记与当前出口。
     *
     * <p>旧五房间兼容模式仅重显当前位置与出口，不改变任何游戏状态。地图的当前
     * 地点标记和探索计数来自真实移动与回退记录，不使用随机填充。</p>
     *
     * @param command 用户命令，忽略额外参数
     * @return 总是返回 {@code false}，查看地图后继续游戏
     */
    private boolean handleMap(Command command)
    {
        if(campus == null)
        {
            out.println(player.getCurrentRoom().getLongDescription());
            return false;
        }
        out.print(campus.render(player.getCurrentRoom(), visitedRooms, text));
        for(Teacher teacher : teachers)
        {
            out.println(text.isChinese() ? "巡查老师：" + teacher.getName() + " → " + teacher.getCurrentRoom().getShortDescription()
                    : "Teacher: " + teacher.getName() + " -> " + teacher.getCurrentRoom().getShortDescription());
        }
        if(compassActive)
        {
            out.println(text.isChinese() ? "罗盘青色标记：青=未拾取零件（图上自动显示）" : "Finder Compass is active.");
        }
        return false;
    }

    /**
     * 处理 {@code take <item>}：尝试从当前房间拾取一个物件放入背包。
     *
     * <p>只有物件存在且拾取后总重不超上限时才同时修改房间和玩家状态；
     * 任何失败路径都不会丢失或复制物件。</p>
     *
     * @param command 第二个单词为物件名称的拾取命令
     * @return 总是返回 {@code false}
     */
    private boolean handleTake(Command command)
    {
        if(!command.hasSecondWord())
        {
            out.println(text.takeWhat());
            return false;
        }

        String itemName = command.getSecondWord();
        Room currentRoom = player.getCurrentRoom();
        Optional<Item> found = currentRoom.findItem(itemName);
        if(found.isEmpty())
        {
            out.println(text.noSuchItem(itemName));
            return false;
        }

        Item item = found.get();
        if(!player.canCarry(item))
        {
            out.println(text.cannotCarry(item.getName(), item.getWeight(), player.getRemainingCapacity()));
            return false;
        }

        // 只有玩家成功收下物件后才从房间移出，保证两个位置的状态一致。
        if(!player.takeItem(item))
        {
            out.println(text.isChinese() ? "背包已满，拿不动。" : "Your bag is full.");
            return false;
        }
        currentRoom.removeItem(item.getName());
        out.println(text.takeSuccess(item.getName()));
        if(campus != null)
        {
            afterPickup(item);
        }
        return false;
    }

    /**
     * 处理 {@code drop <item>} 或 {@code drop all}：把指定物件或全部库存放到当前房间。
     *
     * @param command 第二个单词为物件名称或 {@code all} 的丢弃命令
     * @return 总是返回 {@code false}
     */
    private boolean handleDrop(Command command)
    {
        if(!command.hasSecondWord())
        {
            out.println(text.dropWhat());
            return false;
        }

        Room currentRoom = player.getCurrentRoom();
        String itemName = command.getSecondWord();
        if("all".equalsIgnoreCase(itemName))
        {
            List<Item> droppedItems = player.dropAllItems();
            if(droppedItems.isEmpty())
            {
                out.println(text.notCarryingAnything());
                return false;
            }
            for(Item item : droppedItems)
            {
                currentRoom.addItem(item);
            }
            out.println(text.dropAllSuccess());
            return false;
        }

        boolean carried = player.findItem(itemName).isPresent();
        Item dropped = player.dropItem(itemName);
        if(dropped == null)
        {
            out.println(carried
                    ? (text.isChinese() ? "丢掉书包后剩余物品会超重，先丢掉别的东西吧。" : "Dropping the schoolbag would leave you overloaded.")
                    : text.notCarrying(itemName));
            return false;
        }
        currentRoom.addItem(dropped);
        out.println(text.dropSuccess(dropped.getName()));
        if(campus != null && dropped.getKind() == Item.Kind.BAG)
        {
            out.println(text.isChinese() ? "失去书包的容量加成，当前负重上限为 " + String.format(java.util.Locale.ROOT, "%.1f kg", player.getCarryingCapacity()) + "。" : "The schoolbag's capacity bonus is lost.");
        }
        return false;
    }

    /**
     * 处理 {@code items}：列出当前房间物件及总重、玩家库存及总重、负重上限与剩余容量。
     *
     * @param command 用户命令，本处理器不使用其参数
     * @return 总是返回 {@code false}
     */
    private boolean handleItems(Command command)
    {
        Room currentRoom = player.getCurrentRoom();

        out.println(text.itemsRoomHeading());
        printItems(currentRoom.getItems());
        out.println(text.roomTotalWeight(currentRoom.getTotalWeight()));

        out.println();
        out.println(text.itemsInventoryHeading());
        printItems(player.getInventory());
        out.println(text.inventoryTotalWeight(player.getInventoryWeight()));
        out.println(text.carryingCapacity(player.getCarryingCapacity()));
        out.println(text.remainingCapacity(player.getRemainingCapacity()));
        if(campus != null)
        {
            printAdventureStatus();
        }
        return false;
    }

    /**
     * 以统一缩进格式输出一组物件；空列表输出 {@code (none)}。
     *
     * @param items 待输出的物件列表
     */
    private void printItems(List<Item> items)
    {
        if(items.isEmpty())
        {
            out.println(text.noneInList());
            return;
        }
        for(Item item : items)
        {
            out.println("  " + item);
        }
    }

    /**
     * 处理 {@code eat cookie}：吃掉背包中的魔法饼干并永久增加负重上限。
     *
     * @param command 第二个单词应为 {@code cookie} 的进食命令
     * @return 总是返回 {@code false}
     */
    private boolean handleEat(Command command)
    {
        if(!command.hasSecondWord())
        {
            out.println(text.eatWhat());
            return false;
        }

        String foodName = command.getSecondWord();
        if(campus != null)
        {
            return eatCampusItem(foodName);
        }
        if(!text.isMagicCookieName(foodName))
        {
            out.println(text.onlyMagicCookie());
            return false;
        }

        String cookieName = text.magicCookieName();
        if(player.findItem(cookieName).isEmpty())
        {
            out.println(text.noMagicCookie());
            return false;
        }

        // 先从库存移除饼干，再增加容量，避免同一个饼干被重复食用。
        player.dropItem(cookieName);
        double newCapacity = player.increaseCarryingCapacity(MAGIC_COOKIE_BONUS);
        out.println(text.eatCookieSuccess(newCapacity));
        return false;
    }

    /**
     * 处理 {@code use <魔法物品>}：使用主动魔法物品。
     *
     * @param command 第二个单词为物品名
     * @return 游戏继续返回 false
     */
    private boolean handleUse(Command command)
    {
        if(campus == null)
        {
            out.println(text.isChinese() ? "经典五房间模式没有可使用物品。" : "There are no usable items in legacy mode.");
            return false;
        }
        if(!command.hasSecondWord())
        {
            out.println(text.isChinese() ? "要使用什么魔法物品？" : "Use what?");
            return false;
        }
        Optional<Item> found = player.findItem(command.getSecondWord());
        if(found.isEmpty())
        {
            out.println(text.isChinese() ? "你没有携带" + command.getSecondWord() + "。" : text.notCarrying(command.getSecondWord()));
            return false;
        }
        Item item = found.get();
        switch(item.getKind())
        {
            case PORTAL -> usePortal(item);
            case WATCH -> {
                player.dropItem(item.getName());
                pausedTeacherTurns++;
                out.println(text.isChinese() ? "你转动暂停怀表，两位老师下一次将停在原地。" : "You wind the Pause Watch; both teachers will skip their next turn.");
            }
            case LURE_BELL -> useLureBell(item);
            case COMPASS -> {
                player.dropItem(item.getName());
                compassActive = true;
                out.println(text.isChinese() ? "寻物罗盘开始发光：地图上的青色标记显示所有剩余电脑零件。" : "The Finder Compass glows: cyan markers show all remaining computer components.");
            }
            case PARTS_BOX -> usePartsBox(item);
            case TONIC -> useTonic(item);
            case FEATHER -> {
                player.dropItem(item.getName());
                player.addFeatherMoves(5);
                out.println(text.isChinese() ? "轻身羽毛化作微风：接下来5次普通移动不消耗体力。" : "Light Feather surrounds you: your next 5 normal moves cost no stamina.");
            }
            case SHIELD -> out.println(text.isChinese() ? "护盾会自动抵挡老师的捕捉，无需主动使用。" : "Shield is automatic; no need to use it.");
            default -> out.println(text.isChinese() ? "这不是可以主动使用的魔法物品。" : "That item cannot be used.");
        }
        return false;
    }

    /**
     * 拾取后的自动物品效果与电脑拼装检查。
     *
     * @param item 已成功放入背包的物件
     */
    private void afterPickup(Item item)
    {
        switch(item.getKind())
        {
            case BAG -> out.println((text.isChinese() ? "你背上了书包！负重上限增加到 " : "You equip the schoolbag! Capacity is now ")
                    + String.format(java.util.Locale.ROOT, "%.1f kg", player.getCarryingCapacity()));
            case SHIELD -> {
                player.addShield();
                out.println(text.isChinese() ? "护盾已环绕在你身边，会自动抵消一次老师的捕捉。" : "A protective shield now circles you and will block one capture.");
            }
            case BATTERY, MAINBOARD, MONITOR -> tryAssemble();
            default -> {
                // 其他物件由 eat/use 主动触发。
            }
        }
    }

    /**
     * 在增强版中吃普通食物或魔法饼干。
     *
     * @param foodName 食物名
     * @return false 保持主循环
     */
    private boolean eatCampusItem(String foodName)
    {
        Optional<Item> found = player.findItem(foodName);
        if(found.isEmpty())
        {
            if(text.isMagicCookieName(foodName))
            {
                out.println(text.noMagicCookie());
            }
            else
            {
                out.println(text.notCarrying(foodName));
            }
            return false;
        }
        Item item = found.get();
        if(item.getKind() == Item.Kind.COOKIE)
        {
            player.dropItem(item.getName());
            double capacity = player.increaseCarryingCapacity(item.getEffectValue() > 0 ? item.getEffectValue() : MAGIC_COOKIE_BONUS);
            out.println(text.eatCookieSuccess(capacity));
        }
        else if(item.getKind() == Item.Kind.FOOD)
        {
            if(player.getStamina() >= player.getMaxStamina())
            {
                out.println(text.isChinese() ? "体力已满，现在吃会浪费。" : "Your stamina is full; eating now would waste food.");
                return false;
            }
            player.dropItem(item.getName());
            double restored = player.restoreStamina(item.getEffectValue());
            out.println(text.isChinese()
                    ? "你吃下" + item.getName() + "，恢复 " + String.format(java.util.Locale.ROOT, "%.0f", restored) + " 格体力。当前体力：" + String.format(java.util.Locale.ROOT, "%.0f", player.getStamina()) + " / " + String.format(java.util.Locale.ROOT, "%.0f", player.getMaxStamina()) + "。"
                    : "You eat " + item.getName() + " and recover " + String.format(java.util.Locale.ROOT, "%.0f", restored) + " stamina.");
        }
        else if(item.getKind() == Item.Kind.TONIC)
        {
            out.println(text.isChinese() ? "回神香囊要用“使用 回神香囊”激活。" : "Use the Reviving Sachet with 'use <name>'.");
        }
        else
        {
            out.println(text.isChinese() ? "这个东西不能吃。" : "You cannot eat that.");
        }
        return false;
    }

    /**
     * 每次拿取后尽可能自动拼装电脑。
     */
    private void tryAssemble()
    {
        while(countKind(Item.Kind.BATTERY) > 0 && countKind(Item.Kind.MAINBOARD) > 0 && countKind(Item.Kind.MONITOR) > 0)
        {
            removeOneKind(Item.Kind.BATTERY);
            removeOneKind(Item.Kind.MAINBOARD);
            removeOneKind(Item.Kind.MONITOR);
            Item computer = new Item(text.isChinese() ? "拼装电脑" : "Assembled Computer",
                    text.isChinese() ? "由电池、主板和显示器自动拼装而成" : "Automatically assembled from a battery, a mainboard and a monitor.",
                    2.5, Item.Kind.COMPUTER, 0.0);
            player.takeItem(computer);
            player.addComputer();
            out.println(text.isChinese()
                    ? "三件零件在背包里自动拼装成一台电脑！已拼装 " + player.getComputersBuilt() + " / 3 台。"
                    : "Auto-assembled one computer! Built " + player.getComputersBuilt() + " / 3.");
            if(player.getComputersBuilt() >= 3)
            {
                won = true;
                out.println(text.isChinese()
                        ? "★ 任务完成！三台电脑全部拼装成功！你避开了老师，成为校园组装大师！★"
                        : "*** VICTORY! Three computers built. You outsmarted the teachers! ***");
                break;
            }
        }
    }

    /**
     * 统计背包里指定用途的物品数。
     *
     * @param kind 用途
     * @return 数量
     */
    private int countKind(Item.Kind kind)
    {
        int count = 0;
        for(Item item : player.getInventory())
        {
            if(item.getKind() == kind)
            {
                count++;
            }
        }
        return count;
    }

    /**
     * 移除一个指定用途的物品。
     *
     * @param kind 用途
     */
    private void removeOneKind(Item.Kind kind)
    {
        for(Item item : player.getInventory())
        {
            if(item.getKind() == kind)
            {
                player.dropItem(item.getName());
                return;
            }
        }
    }

    /**
     * 主动使用传送门。
     *
     * @param item 传送门物件
     */
    private void usePortal(Item item)
    {
        Room from = player.getCurrentRoom();
        List<Room> safe = new ArrayList<>();
        for(Room room : campus.rooms())
        {
            if(room != from && distance(room, teachers.get(0).getCurrentRoom()) >= 2
                    && distance(room, teachers.get(1).getCurrentRoom()) >= 2)
            {
                safe.add(room);
            }
        }
        if(safe.isEmpty())
        {
            out.println(text.isChinese() ? "周围没有足够安全的传送落点，传送门暂时无法使用。" : "No room is far enough from both teachers; the portal cannot be used now.");
            return;
        }
        Room destination = safe.get(random.nextInt(safe.size()));
        player.dropItem(item.getName());
        player.moveTo(destination);
        visitedRooms.add(destination);
        out.println(text.isChinese() ? "传送门把你送到了「" + destination.getShortDescription() + "」！" : "The portal carries you to " + destination.getShortDescription() + "!");
        out.println(destination.getLongDescription());
        teacherTurn();
    }

    /**
     * 使用调虎离山铃。
     *
     * @param item 铃铛物件
     */
    private void useLureBell(Item item)
    {
        Room playerRoom = player.getCurrentRoom();
        List<Room> far = new ArrayList<>();
        for(Room room : campus.rooms())
        {
            if(room != playerRoom && distance(room, playerRoom) >= 3)
            {
                far.add(room);
            }
        }
        if(far.isEmpty())
        {
            out.println(text.isChinese() ? "铃声响了，但没有更远的房间可去，铃铛没有消耗。" : "No distant room is available; the bell is not consumed.");
            return;
        }
        player.dropItem(item.getName());
        List<Room> used = new ArrayList<>();
        for(Teacher teacher : teachers)
        {
            List<Room> options = new ArrayList<>(far);
            options.removeAll(used);
            if(options.isEmpty())
            {
                options.addAll(far);
            }
            Room target = options.get(random.nextInt(options.size()));
            teacher.relocate(target);
            used.add(target);
            out.println(text.isChinese() ? "铃铛把" + teacher.getName() + "引到了「" + target.getShortDescription() + "」。" : "The bell lures " + teacher.getName() + " to " + target.getShortDescription() + ".");
        }
    }

    /**
     * 使用百宝零件盒。
     *
     * @param box 零件盒
     */
    private void usePartsBox(Item box)
    {
        List<Item.Kind> missing = new ArrayList<>();
        for(Item.Kind kind : new Item.Kind[] {Item.Kind.BATTERY, Item.Kind.MAINBOARD, Item.Kind.MONITOR})
        {
            if(countKind(kind) == 0)
            {
                missing.add(kind);
            }
        }
        if(missing.isEmpty())
        {
            out.println(text.isChinese() ? "你三种零件都不缺，先不用打开零件盒。" : "You already have every component type; the box is not needed.");
            return;
        }
        Item.Kind produced = missing.get(random.nextInt(missing.size()));
        Item component = createComponent(produced);
        player.dropItem(box.getName());
        if(!player.takeItem(component))
        {
            player.takeItem(box);
            out.println(text.isChinese() ? "背包已经满了，打不开零件盒。先丢点东西吧。" : "Your bag is too full to open the box.");
            return;
        }
        out.println(text.isChinese() ? "百宝零件盒里开出了「" + component.getName() + "」！" : "The Parts Mystery Box yields a " + component.getName() + "!");
        tryAssemble();
    }

    /**
     * 使用回神香囊。
     *
     * @param tonic 香囊
     */
    private void useTonic(Item tonic)
    {
        if(player.getStamina() >= player.getMaxStamina())
        {
            out.println(text.isChinese() ? "体力已满，香囊不用消耗。" : "Stamina is already full; the sachet is not consumed.");
            return;
        }
        player.dropItem(tonic.getName());
        double restored = player.restoreStamina(player.getMaxStamina());
        out.println(text.isChinese() ? "你闻了闻回神香囊，恢复 " + String.format(java.util.Locale.ROOT, "%.0f", restored) + " 格体力，现在满体力 15 / 15！" : "The sachet restores your stamina to full (15 / 15).");
    }

    /**
     * 创建随机零件盒的电脑零件。
     *
     * @param kind 零件种类
     * @return 新零件
     */
    private Item createComponent(Item.Kind kind)
    {
        boolean chinese = text.isChinese();
        return switch(kind)
        {
            case BATTERY -> new Item(chinese ? "电池" : "Battery", chinese ? "一块为拼装电脑准备的高能电池" : "A high-energy battery.", 1.0, kind, 0.0);
            case MAINBOARD -> new Item(chinese ? "主板" : "Mainboard", chinese ? "带有插槽的电脑主板零件" : "A computer mainboard.", 0.5, kind, 0.0);
            default -> new Item(chinese ? "显示器" : "Monitor", chinese ? "一台还能点亮的小型显示器" : "A compact monitor.", 2.0, kind, 0.0);
        };
    }

    /**
     * 每次普通成功移动后推进步数、食堂补货与老师回合。
     */
    private void afterNormalMove()
    {
        stepsTaken++;
        if(stepsTaken % 5 == 0)
        {
            int restocked = campus.restockCanteens();
            if(restocked > 0)
            {
                out.println(text.isChinese() ? "♨ 食堂刷新了！空柜台重新摆上了 " + restocked + " 份食物。" : "Canteens restocked " + restocked + " food counter(s).");
            }
        }
        teacherTurn();
    }

    /**
     * 推进老师回合，处理暂停怀表、巡逻移动与捕捉。
     */
    private void teacherTurn()
    {
        if(won || caught)
        {
            return;
        }
        if(pausedTeacherTurns > 0)
        {
            pausedTeacherTurns--;
            out.println(text.isChinese() ? "⌛ 暂停怀表生效：两位老师停在原地。当前体力 " + String.format(java.util.Locale.ROOT, "%.0f", player.getStamina()) + " / 15。" : "Pause Watch: both teachers stay put.");
            return;
        }
        for(Teacher teacher : teachers)
        {
            Room next = chooseTeacherRoom(teacher);
            teacher.moveTo(next);
            out.println(text.isChinese() ? "老师回合：" + teacher.getName() + "走到了「" + next.getShortDescription() + "」。" : "Teacher turn: " + teacher.getName() + " moved to " + next.getShortDescription() + ".");
        }
        List<Teacher> colliders = new ArrayList<>();
        for(Teacher teacher : teachers)
        {
            if(teacher.getCurrentRoom() == player.getCurrentRoom())
            {
                colliders.add(teacher);
            }
        }
        if(colliders.isEmpty())
        {
            return;
        }
        if(player.consumeShield())
        {
            for(Teacher teacher : colliders)
            {
                teacher.retreatFrom(player.getCurrentRoom());
            }
            out.println(text.isChinese() ? "护盾碎裂，为你挡下了老师！剩余护盾：" + player.getShieldCount() + "。" : "A shield shatters and blocks the capture!");
        }
        else
        {
            caught = true;
            out.println(text.isChinese() ? "⛔ " + colliders.get(0).getName() + "走进了你的地点，你被老师抓住了！游戏结束。" : "Caught by " + colliders.get(0).getName() + "! Game over.");
        }
    }

    /**
     * 为老师选择主动追捕的一步：只从能让到玩家的最短路径减少 1 的合法出口中选择。
     * 若有多条同样近的路线，优先不立即折返、不与另一位老师重合，再在同优路线中随机；
     * 任何情况下都不会选择远离或绕路的房间。
     *
     * @param teacher 行动老师
     * @return 到玩家距离严格减少 1 的下一房间
     */
    private Room chooseTeacherRoom(Teacher teacher)
    {
        List<Room> options = new ArrayList<>();
        for(String direction : teacher.getCurrentRoom().getExitDirections())
        {
            options.add(teacher.getCurrentRoom().getExit(direction));
        }
        Teacher other = teachers.get(0) == teacher ? teachers.get(1) : teachers.get(0);
        Room playerRoom = player.getCurrentRoom();
        int bestDistance = Integer.MAX_VALUE;
        for(Room option : options)
        {
            bestDistance = Math.min(bestDistance, distance(option, playerRoom));
        }
        List<Room> nearest = new ArrayList<>();
        for(Room option : options)
        {
            if(distance(option, playerRoom) == bestDistance)
            {
                nearest.add(option);
            }
        }
        List<Room> preferred = new ArrayList<>(nearest);
        preferred.remove(teacher.getPreviousRoom());
        preferred.remove(other.getCurrentRoom());
        if(preferred.isEmpty())
        {
            preferred = new ArrayList<>(nearest);
            preferred.remove(teacher.getPreviousRoom());
        }
        List<Room> pool = preferred.isEmpty() ? nearest : preferred;
        return pool.get(random.nextInt(pool.size()));
    }

    /**
     * 查找位于指定房间的老师。
     *
     * @param room 房间
     * @return 老师或 null
     */
    private Teacher teacherAt(Room room)
    {
        for(Teacher teacher : teachers)
        {
            if(teacher.getCurrentRoom() == room)
            {
                return teacher;
            }
        }
        return null;
    }

    /**
     * 每局随机选两位不同姓名老师，放在离起点至少两步的随机房间。
     */
    private void spawnTeachers()
    {
        String[] names = text.isChinese()
                ? new String[] {"陈老师", "李老师", "王老师", "张老师"}
                : new String[] {"Teacher Chen", "Teacher Li", "Teacher Wang", "Teacher Zhang"};
        List<String> roster = new ArrayList<>(java.util.Arrays.asList(names));
        Collections.shuffle(roster, random);
        List<Room> candidates = new ArrayList<>();
        for(Room room : campus.rooms())
        {
            if(distance(room, campus.startRoom()) >= 2)
            {
                candidates.add(room);
            }
        }
        Collections.shuffle(candidates, random);
        teachers.add(new Teacher(roster.get(0), candidates.get(0)));
        teachers.add(new Teacher(roster.get(1), candidates.get(1)));
    }

    /**
     * 无向房间图最短路径步数（每条出口为1）。
     *
     * @param from 起点
     * @param to 终点
     * @return 距离，不可达返回 999
     */
    private int distance(Room from, Room to)
    {
        Map<Room, Integer> dist = new IdentityHashMap<>();
        ArrayDeque<Room> queue = new ArrayDeque<>();
        dist.put(from, 0);
        queue.add(from);
        while(!queue.isEmpty())
        {
            Room current = queue.removeFirst();
            if(current == to)
            {
                return dist.get(current);
            }
            for(String direction : current.getExitDirections())
            {
                Room next = current.getExit(direction);
                if(!dist.containsKey(next))
                {
                    dist.put(next, dist.get(current) + 1);
                    queue.addLast(next);
                }
            }
        }
        return 999;
    }

    /**
     * 输出增强版玩家体力、护盾与拼装状态。
     */
    private void printAdventureStatus()
    {
        out.println(text.isChinese() ? "体力：" + String.format(java.util.Locale.ROOT, "%.0f", player.getStamina()) + " / 15" : "Stamina: " + String.format(java.util.Locale.ROOT, "%.0f", player.getStamina()) + " / 15");
        out.println(text.isChinese() ? "已拼装电脑：" + player.getComputersBuilt() + " / 3" : "Computers built: " + player.getComputersBuilt() + " / 3");
        out.println(text.isChinese() ? "护盾：" + player.getShieldCount() : "Shields: " + player.getShieldCount());
        if(player.getFeatherMoves() > 0)
        {
            out.println(text.isChinese() ? "轻身羽毛剩余免体力移动：" + player.getFeatherMoves() : "Light Feather moves left: " + player.getFeatherMoves());
        }
        if(compassActive)
        {
            out.println(text.isChinese() ? "寻物罗盘：已启用（地图青点=未拾取电脑零件）" : "Finder Compass: active (cyan markers = remaining components)");
        }
    }

    /**
     * 返回当前玩家，供同包测试断言位置、库存和负重状态。
     *
     * @return 当前玩家对象
     */
    Player getPlayer()
    {
        return player;
    }

    /**
     * 返回初始化时创建的全部房间，供同包测试寻找特定房间和验证随机放置。
     *
     * @return 不可修改的房间列表
     */
    List<Room> getRooms()
    {
        return rooms;
    }

    /**
     * 返回本局使用的三校区地图；旧五房间兼容模式返回 {@code null}。
     *
     * @return 三校区地图或 {@code null}
     */
    CampusMap getCampusMap()
    {
        return campus;
    }

    /**
     * 返回不可修改的当前两位老师列表。
     *
     * @return 不可修改的当前两位老师列表
     */
    public List<Teacher> getTeachers()
    {
        return List.copyOf(teachers);
    }

    /**
     * 返回是否已拼装三台电脑。
     *
     * @return 是否已拼装三台电脑
     */
    public boolean isWon()
    {
        return won;
    }

    /**
     * 返回是否被老师抓住。
     *
     * @return 是否被老师抓住
     */
    public boolean isCaught()
    {
        return caught;
    }

    /**
     * 返回寻物罗盘是否已激活。
     *
     * @return 寻物罗盘是否已激活
     */
    public boolean isCompassActive()
    {
        return compassActive;
    }

    /**
     * 返回累计普通移动步数。
     *
     * @return 累计普通移动步数
     */
    public int getStepsTaken()
    {
        return stepsTaken;
    }
}
