package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Scanner;

/**
 * World of Zuul 文本冒险游戏的流程控制器与对象组装入口。
 *
 * <p>{@code Game} 负责创建并连接房间、放置初始物件、创建玩家、注册命令处理器，
 * 以及在 {@link #play()} 中反复读取并执行命令。具体领域规则分别由
 * {@link Room}、{@link Item} 和 {@link Player} 封装；本类主要负责交互编排，
 * 并通过 {@link CommandHandler} 注册表把命令词映射到独立处理函数。</p>
 *
 * <p>默认构造器使用标准输入输出和随机种子；包级构造器允许测试注入输入输出流和
 * {@link Random}，从而在无控制台、可重复的条件下验证完整命令流程。</p>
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

    /**
     * 创建使用标准输入输出和普通随机源的默认游戏。
     */
    public Game()
    {
        this(new Scanner(System.in), System.out, new Random());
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
        Objects.requireNonNull(input, "input must not be null");
        this.out = Objects.requireNonNull(output, "output must not be null");
        Objects.requireNonNull(random, "random must not be null");

        this.rooms = createRooms(random);
        Room startRoom = findRoomByDescription("outside the main entrance");
        this.player = new Player("Explorer", startRoom, INITIAL_CARRY_CAPACITY);
        this.parser = new Parser(input, out);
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
        Room outside = new Room("outside the main entrance of the university");
        Room theater = new Room("in a lecture theater");
        Room pub = new Room("in the campus pub");
        Room lab = new Room("in a computing lab");
        Room office = new Room("in the computing admin office");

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
        outside.addItem(new Item("map", "a worn campus map", 0.5));
        theater.addItem(new Item("notebook", "a lined notebook for lecture notes", 1.0));
        pub.addItem(new Item("sandwich", "a cheese sandwich", 0.3));
        lab.addItem(new Item("laptop", "a lab laptop", 4.5));
        lab.addItem(new Item("battery", "a spare laptop battery", 1.0));
        office.addItem(new Item("printer", "a compact office printer", 7.0));

        List<Room> createdRooms = List.of(outside, theater, pub, lab, office);
        // 每次新游戏从 5 个房间中等概率选一个位置放入唯一的魔法饼干。
        int cookieRoomIndex = random.nextInt(createdRooms.size());
        createdRooms.get(cookieRoomIndex).addItem(new Item(
                MAGIC_COOKIE_NAME,
                "a magic cookie that permanently increases carrying capacity",
                0.2));
        return createdRooms;
    }

    /**
     * 根据描述前缀查找刚创建的房间，避免在构造器外暴露内部索引。
     *
     * @param descriptionPrefix 房间描述的前缀
     * @return 第一个匹配的房间
     * @throws IllegalStateException 当预设房间缺失时抛出，表示初始化不变量被破坏
     */
    private Room findRoomByDescription(String descriptionPrefix)
    {
        for(Room room : rooms)
        {
            if(room.getShortDescription().startsWith(descriptionPrefix))
            {
                return room;
            }
        }
        throw new IllegalStateException("Required room was not initialized: " + descriptionPrefix);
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
        out.println("Thank you for playing.  Good bye.");
    }

    /**
     * 向玩家输出欢迎信息与起始房间说明。
     */
    private void printWelcome()
    {
        out.println();
        out.println("Welcome to the World of Zuul!");
        out.println("World of Zuul is a new, incredibly boring adventure game.");
        out.println("Type 'help' if you need help.");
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
            out.println("I don't know what you mean...");
            return false;
        }

        CommandHandler handler = commandHandlers.get(command.getCommandWord());
        if(handler == null)
        {
            // 正常解析流程不会进入此分支；保留以保护直接构造 Command 的调用者。
            out.println("I don't know what you mean...");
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
        out.println("You are lost. You are alone. You wander");
        out.println("around at the university.");
        out.println();
        out.println("Your command words are:");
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
            out.println("Go where?");
            return false;
        }

        String direction = command.getSecondWord();
        Room nextRoom = player.getCurrentRoom().getExit(direction);
        if(nextRoom == null)
        {
            out.println("There is no door!");
            return false;
        }

        // 先记录访问历史并更新玩家位置，再展示新房间（含其物件）。
        player.moveTo(nextRoom);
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
            out.println("Quit what?");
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
            out.println("You are at the start of your journey. You cannot go back.");
            return false;
        }

        Room previousRoom = player.goBack();
        out.println(previousRoom.getLongDescription());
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
            out.println("Take what?");
            return false;
        }

        String itemName = command.getSecondWord();
        Room currentRoom = player.getCurrentRoom();
        Optional<Item> found = currentRoom.findItem(itemName);
        if(found.isEmpty())
        {
            out.println("There is no " + itemName + " here.");
            return false;
        }

        Item item = found.get();
        if(!player.canCarry(item))
        {
            out.printf(Locale.ROOT,
                    "You cannot carry the %s. It weighs %.1f kg, but only %.1f kg of capacity remains.%n",
                    item.getName(), item.getWeight(), player.getRemainingCapacity());
            return false;
        }

        // 只有玩家成功收下物件后才从房间移出，保证两个位置的状态一致。
        player.takeItem(item);
        currentRoom.removeItem(item.getName());
        out.println("You take the " + item.getName() + ".");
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
            out.println("Drop what?");
            return false;
        }

        Room currentRoom = player.getCurrentRoom();
        String itemName = command.getSecondWord();
        if("all".equalsIgnoreCase(itemName))
        {
            List<Item> droppedItems = player.dropAllItems();
            if(droppedItems.isEmpty())
            {
                out.println("You are not carrying anything.");
                return false;
            }
            for(Item item : droppedItems)
            {
                currentRoom.addItem(item);
            }
            out.println("You drop all your items.");
            return false;
        }

        Item dropped = player.dropItem(itemName);
        if(dropped == null)
        {
            out.println("You are not carrying a " + itemName + ".");
            return false;
        }
        currentRoom.addItem(dropped);
        out.println("You drop the " + dropped.getName() + ".");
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

        out.println("Items in the current room:");
        printItems(currentRoom.getItems());
        out.printf(Locale.ROOT, "Room total weight: %.1f kg%n", currentRoom.getTotalWeight());

        out.println();
        out.println("Items you are carrying:");
        printItems(player.getInventory());
        out.printf(Locale.ROOT, "Inventory total weight: %.1f kg%n", player.getInventoryWeight());
        out.printf(Locale.ROOT, "Carrying capacity: %.1f kg%n", player.getCarryingCapacity());
        out.printf(Locale.ROOT, "Remaining capacity: %.1f kg%n", player.getRemainingCapacity());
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
            out.println("  (none)");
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
            out.println("Eat what?");
            return false;
        }

        String foodName = command.getSecondWord();
        if(!MAGIC_COOKIE_NAME.equalsIgnoreCase(foodName))
        {
            out.println("You can only eat the magic cookie.");
            return false;
        }

        if(player.findItem(MAGIC_COOKIE_NAME).isEmpty())
        {
            out.println("You do not have a magic cookie.");
            return false;
        }

        // 先从库存移除饼干，再增加容量，避免同一个饼干被重复食用。
        player.dropItem(MAGIC_COOKIE_NAME);
        double newCapacity = player.increaseCarryingCapacity(MAGIC_COOKIE_BONUS);
        out.printf(Locale.ROOT,
                "You eat the magic cookie. Your carrying capacity is now %.1f kg.%n",
                newCapacity);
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
}
