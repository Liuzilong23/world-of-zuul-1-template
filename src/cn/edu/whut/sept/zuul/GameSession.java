package cn.edu.whut.sept.zuul;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Scanner;

/**
 * 面向图形界面和自动化调用的单局游戏会话。
 *
 * <p>控制台入口 {@link Main} 通过 {@link Game#play()} 循环读取标准输入；Swing 界面
 * 则以“一次提交一行命令、返回本次文本结果”的方式驱动同一套 {@link Game}、
 * {@link Parser} 和领域规则。会话把游戏输出重定向到内存缓冲，逐次取出并规范化换行，
 * 因而不会占用真实终端，也不会复制任何命令处理逻辑。</p>
 *
 * @since 2.1
 */
public final class GameSession
{
    /** 底层游戏实例，持有全部房间、玩家和命令处理器。 */
    private final Game game;

    /** 与游戏共用同一规则但读取字符串命令的解析器。 */
    private final Parser parser;

    /** 捕获本次命令输出的内存字节缓冲区。 */
    private final ByteArrayOutputStream outputBytes;

    /** 写入内存缓冲区的 UTF-8 打印流，同时传给 Game。 */
    private final PrintStream output;

    /** 本会话使用的提示、房间与物品语言。 */
    private final GameText text;

    /** 当前会话是否已经执行了无参数的 quit。 */
    private boolean finished;

    /**
     * 使用独立随机源创建新一局图形界面会话。
     */
    public GameSession()
    {
        this(new Random(), GameText.ENGLISH);
    }

    /**
     * 使用独立随机源和指定语言创建新会话。
     *
     * @param text 提示、房间、物品文本及命令别名语言，不能为 {@code null}
     */
    public GameSession(GameText text)
    {
        this(new Random(), text);
    }

    /**
     * 使用独立随机源、指定语言和三校区地图创建新的图形界面会话。
     *
     * @param text 语言资源，不能为 {@code null}
     * @param campus 三校区地图，不能为 {@code null}
     * @throws NullPointerException 当任一参数为 {@code null} 时抛出
     */
    public GameSession(GameText text, CampusMap campus)
    {
        this(new Random(), text, campus);
    }

    /**
     * 使用指定随机源创建一局可重复测试的会话。
     *
     * @param random 决定魔法饼干初始房间的随机源，不能为 {@code null}
     * @throws NullPointerException 当随机源为 {@code null} 时抛出
     */
    GameSession(Random random)
    {
        this(random, GameText.ENGLISH);
    }

    /**
     * 使用指定随机源和语言创建一局可重复测试的会话。
     *
     * @param random 决定魔法饼干初始房间的随机源，不能为 {@code null}
     * @param text 提示、物品文本及命令别名语言，不能为 {@code null}
     * @throws NullPointerException 当任一参数为 {@code null} 时抛出
     */
    GameSession(Random random, GameText text)
    {
        this(random, text, null);
    }

    /**
     * 使用指定随机源、语言和可选三校区地图创建会话。
     *
     * @param random 随机源，不能为 {@code null}
     * @param text 语言资源，不能为 {@code null}
     * @param campus 三校区地图；{@code null} 时保留旧五房间布局
     * @throws NullPointerException 当必需参数为 {@code null} 时抛出
     */
    GameSession(Random random, GameText text, CampusMap campus)
    {
        Objects.requireNonNull(random, "random must not be null");
        this.text = Objects.requireNonNull(text, "text must not be null");
        outputBytes = new ByteArrayOutputStream();
        output = new PrintStream(outputBytes, true, StandardCharsets.UTF_8);
        // 图形界面不调用 Scanner；传入空的脚本化输入即可满足 Game 的依赖。
        game = new Game(new Scanner(""), output, random, this.text, campus);
        parser = new Parser(new Scanner(""), output, this.text);
    }

    /**
     * 执行一行用户命令并返回本次产生的全部文本。
     *
     * <p>输入通过 {@link Parser#parseLine(String)} 解析，再交给
     * {@link Game#processCommand(Command)} 执行，因此与终端版本共享命令词法和规则。
     * 输入未知、缺少参数或操作失败时返回相应提示而不抛出异常；当命令结束本局时，
     * 在本次结果末尾追加与控制台一致的告别语。结束后继续调用不会改变状态，返回空串。</p>
     *
     * @param inputLine 一行原始命令，例如 {@code go east} 或 {@code items}
     * @return 本次命令产生的可显示文本，统一以 LF 换行；已结束后返回空串
     * @throws NullPointerException 当输入为 {@code null} 时抛出
     */
    public String execute(String inputLine)
    {
        Objects.requireNonNull(inputLine, "inputLine must not be null");
        if(finished)
        {
            return "";
        }

        outputBytes.reset();
        Command command = parser.parseLine(inputLine);
        boolean ended = game.processCommand(command);
        output.flush();

        String result = outputBytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
        if(ended)
        {
            finished = true;
            if(!result.isEmpty() && !result.endsWith("\n"))
            {
                result += "\n";
            }
            result += text.farewell() + "\n";
        }
        return result;
    }

    /**
     * 判断本局是否已经由 quit 正常结束。
     *
     * @return 已结束返回 {@code true}，否则返回 {@code false}
     */
    public boolean isFinished()
    {
        return finished;
    }

    /**
     * 返回本局玩家，供图形界面渲染位置、出口、房间物件和背包状态。
     *
     * @return 当前玩家对象
     */
    public Player getPlayer()
    {
        return game.getPlayer();
    }

    /**
     * 返回本会话使用的语言资源，供界面查询本地化物品名称和命令显示。
     *
     * @return 语言对象
     */
    public GameText getText()
    {
        return text;
    }

    /**
     * 返回本局创建的全部房间，供同包图形界面构建地图。
     *
     * @return 当前游戏的房间列表
     */
    List<Room> getRooms()
    {
        return game.getRooms();
    }

    /**
     * 返回本局使用的三校区地图；旧五房间模式返回 {@code null}。
     *
     * @return 三校区地图或 {@code null}
     */
    CampusMap getCampusMap()
    {
        return game.getCampusMap();
    }

    /**
     * 返回当前巡查老师列表。
     *
     * @return 当前巡查老师列表
     */
    List<Teacher> getTeachers()
    {
        return game.getTeachers();
    }

    /**
     * 返回是否拼装三台电脑获胜。
     *
     * @return 是否拼装三台电脑获胜
     */
    public boolean isWon()
    {
        return game.isWon();
    }

    /**
     * 返回是否被老师抓住。
     *
     * @return 是否被老师抓住
     */
    public boolean isCaught()
    {
        return game.isCaught();
    }

    /**
     * 返回是否已使用寻物罗盘。
     *
     * @return 是否已使用寻物罗盘
     */
    public boolean isCompassActive()
    {
        return game.isCompassActive();
    }

    /**
     * 返回累计普通移动步数。
     *
     * @return 累计普通移动步数
     */
    public int getStepsTaken()
    {
        return game.getStepsTaken();
    }
}
