package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.Locale;
import java.util.Objects;
import java.util.Scanner;

/**
 * 语法解析器：读取一行用户输入并转换为 {@link Command} 对象。
 *
 * <p>解析器只关心一行中的前两个单词：第一个作为命令词，第二个作为可选参数，
 * 其余单词按原样例逻辑忽略。命令词和第二个单词统一转为小写，因此命令、方向与
 * 物件名的比较不区分大小写。输入来源和提示输出均可注入，便于隔离单元测试。</p>
 *
 * @author Michael Kölling and David J. Barnes
 * @version 2.0
 */
public class Parser
{
    /** 用于判断命令词是否合法的命令词表。 */
    private final CommandWords commands;

    /** 读取用户输入的扫描器；默认连接到标准输入。 */
    private final Scanner reader;

    /** 输入提示符写入的输出流；默认使用标准输出。 */
    private final PrintStream output;

    /** 指令和帮助输出使用的语言。 */
    private final GameText text;

    /**
     * 创建连接到标准输入、标准输出和默认命令词表的解析器。
     */
    public Parser()
    {
        this(new Scanner(System.in), System.out);
    }

    /**
     * 创建使用指定输入与输出流的解析器，主要用于自动化测试。
     *
     * @param reader 提供用户输入的扫描器，不能为 {@code null}
     * @param output 接收输入提示的输出流，不能为 {@code null}
     * @throws NullPointerException 当任一参数为 {@code null} 时抛出
     */
    public Parser(Scanner reader, PrintStream output)
    {
        this(reader, output, GameText.ENGLISH);
    }

    /**
     * 创建使用指定语言、输入和输出流的解析器。
     *
     * @param reader 提供用户输入的扫描器，不能为 {@code null}
     * @param output 接收输入提示的输出流，不能为 {@code null}
     * @param text 命令别名与帮助列表语言，不能为 {@code null}
     * @throws NullPointerException 当任一参数为 {@code null} 时抛出
     */
    public Parser(Scanner reader, PrintStream output, GameText text)
    {
        this.commands = new CommandWords();
        this.reader = Objects.requireNonNull(reader, "reader must not be null");
        this.output = Objects.requireNonNull(output, "output must not be null");
        this.text = Objects.requireNonNull(text, "text must not be null");
    }

    /**
     * 显示输入提示并读取、解析下一条命令。
     *
     * <p>空行或只有空白字符的输入被视为未知命令。到达输入末尾（EOF）时返回
     * {@code quit} 命令，使交互循环能够正常结束而不是抛出异常。</p>
     *
     * @return 解析出的命令；若第一个单词不合法，则返回的命令词为 {@code null}
     */
    public Command getCommand()
    {
        output.print("> ");
        output.flush();

        // EOF 不再有用户输入，将其视为退出请求以结束主循环。
        if(!reader.hasNextLine())
        {
            return new Command("quit", null);
        }

        return parseLine(reader.nextLine());
    }

    /**
     * 解析一行已经是字符串形式的用户输入，不读取扫描器也不输出提示符。
     *
     * <p>该方法供图形界面等非终端调用者复用同一套命令词规范化与合法性规则，
     * 保证不同输入载体得到完全相同的 {@link Command}。</p>
     *
     * @param inputLine 一行原始用户输入，不能为 {@code null}
     * @return 解析出的命令；若第一个单词不合法，则返回的命令词为 {@code null}
     * @throws NullPointerException 当输入为 {@code null} 时抛出
     */
    public Command parseLine(String inputLine)
    {
        Objects.requireNonNull(inputLine, "inputLine must not be null");
        String[] words = inputLine.trim().split("\\s+");
        String rawWord1 = null;
        String rawWord2 = null;
        String word1 = null;
        String word2 = null;

        // Java 对空字符串调用 split 会得到含一个空串的数组，需要排除。
        if(words.length > 0 && !words[0].isEmpty())
        {
            rawWord1 = words[0].toLowerCase(Locale.ROOT);
            if(words.length > 1)
            {
                rawWord2 = words[1].toLowerCase(Locale.ROOT);
            }
        }
        // 中文模式先把“前往/查看/离开”等别名映射到内部规范命令词；英文模式原样返回。
        word1 = text.canonicalCommand(rawWord1);
        if(rawWord2 != null)
        {
            if("go".equals(word1))
            {
                word2 = text.canonicalDirection(rawWord2);
            }
            else if("drop".equals(word1))
            {
                word2 = text.canonicalDropArgument(rawWord2);
            }
            else
            {
                word2 = rawWord2;
            }
        }

        // 未知命令也包装成 Command，由 Game 统一给出提示。
        if(commands.isCommand(word1))
        {
            return new Command(word1, word2);
        }
        return new Command(null, word2);
    }

    /**
     * 将当前可用的全部命令词写入解析器绑定的输出流。
     */
    public void showCommands()
    {
        output.print(text.commandList());
    }
}
