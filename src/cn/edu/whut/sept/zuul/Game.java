package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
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

        this.campus = campus;
        this.rooms = campus == null ? createRooms(random) : campus.rooms();
        this.player = new Player(text.playerName(), rooms.get(0), INITIAL_CARRY_CAPACITY);
        this.visitedRooms = Collections.newSetFromMap(new IdentityHashMap<>());
        visitedRooms.add(player.getCurrentRoom());
        this.parser = new Parser(input, out, text);
        this.commandHandlers = new LinkedHashMap<>();
        registerCommandHandlers();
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

        Room previousRoom = player.goBack();
        visitedRooms.add(previousRoom);
        out.println(previousRoom.getLongDescription());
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
        player.takeItem(item);
        currentRoom.removeItem(item.getName());
        out.println(text.takeSuccess(item.getName()));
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

        Item dropped = player.dropItem(itemName);
        if(dropped == null)
        {
            out.println(text.notCarrying(itemName));
            return false;
        }
        currentRoom.addItem(dropped);
        out.println(text.dropSuccess(dropped.getName()));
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
}
