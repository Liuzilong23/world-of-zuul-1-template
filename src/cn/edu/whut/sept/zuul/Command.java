package cn.edu.whut.sept.zuul;

/**
 * 表示解析器从用户输入中得到的一条命令。
 *
 * <p>一条命令由第一个单词（命令词）和可选的第二个单词（参数）组成。
 * 命令词为 {@code null} 表示用户输入的命令词不在合法命令表中。
 * 对象创建后其内容不再变化，由 {@link CommandWords} 和 {@link Game}
 * 分别用于合法性识别与命令处理。</p>
 *
 * @author Michael Kölling and David J. Barnes
 * @version 1.0
 */
public class Command
{
    /** 命令词；{@code null} 表示未识别的命令。 */
    private final String commandWord;

    /** 可选的第二个单词；没有参数时为 {@code null}。 */
    private final String secondWord;

    /**
     * 创建一条命令。
     *
     * @param firstWord 命令词，未知命令传入 {@code null}
     * @param secondWord 可选的第二个单词，无参数时传入 {@code null}
     */
    public Command(String firstWord, String secondWord)
    {
        commandWord = firstWord;
        this.secondWord = secondWord;
    }

    /**
     * 返回命令词。
     *
     * @return 命令词；若命令未知则返回 {@code null}
     */
    public String getCommandWord()
    {
        return commandWord;
    }

    /**
     * 返回命令的第二个单词。
     *
     * @return 第二个单词；若没有参数则返回 {@code null}
     */
    public String getSecondWord()
    {
        return secondWord;
    }

    /**
     * 判断命令词是否未被识别。
     *
     * @return 当命令词为 {@code null} 时返回 {@code true}
     */
    public boolean isUnknown()
    {
        return (commandWord == null);
    }

    /**
     * 判断这条命令是否带有第二个单词。
     *
     * @return 当第二个单词不为 {@code null} 时返回 {@code true}
     */
    public boolean hasSecondWord()
    {
        return (secondWord != null);
    }
}
