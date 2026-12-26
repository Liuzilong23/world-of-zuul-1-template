package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.List;
import java.util.Objects;

/**
 * 定义 World of Zuul 当前支持的全部命令词，并提供查询和显示功能。
 *
 * <p>命令词表是解析器的判定依据，也是帮助命令输出的数据来源。
 * {@link Game} 为表中的每个命令词注册处理器；新增命令时需同步扩展本表与
 * 游戏中的处理器注册表。</p>
 *
 * @author Michael Kölling and David J. Barnes
 * @version 2.0
 */
public class CommandWords
{
    /** 所有合法命令词，按帮助信息中希望展示的顺序排列。 */
    private static final List<String> VALID_COMMANDS = List.of(
            "help", "go", "quit", "look", "back", "take", "drop", "items", "eat", "map", "use"
    );

    /**
     * 创建命令词表。
     *
     * <p>合法命令词保存在不可变静态常量中，因此实例无需保存额外状态。</p>
     */
    public CommandWords()
    {
        // 命令词表已由不可变静态常量初始化，无需额外操作。
    }

    /**
     * 判断给定单词是否为合法命令词。
     *
     * @param aString 待检查的单词，可以为 {@code null}
     * @return 若单词与某个合法命令词完全相等（小写形式）则返回 {@code true}
     */
    public boolean isCommand(String aString)
    {
        return aString != null && VALID_COMMANDS.contains(aString);
    }

    /**
     * 将所有合法命令词输出到指定字符流。
     *
     * @param output 接收命令列表的输出流，不能为 {@code null}
     * @throws NullPointerException 当输出流为 {@code null} 时抛出
     */
    public void showAll(PrintStream output)
    {
        Objects.requireNonNull(output, "output must not be null");
        for(String command : VALID_COMMANDS)
        {
            output.print(command + "  ");
        }
        output.println();
    }

    /**
     * 将所有合法命令词输出到标准输出，保留原模板的便捷入口。
     */
    public void showAll()
    {
        showAll(System.out);
    }

    /**
     * 返回当前全部合法命令词。
     *
     * @return 不可修改的命令词列表
     */
    public List<String> getValidCommands()
    {
        return VALID_COMMANDS;
    }
}
