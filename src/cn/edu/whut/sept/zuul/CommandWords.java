package cn.edu.whut.sept.zuul;

/**
 * 定义 World of Zuul 当前支持的全部命令词，并提供查询和显示功能。
 *
 * <p>命令词表是解析器的判定依据，也是帮助命令输出的数据来源。
 * 新增命令时需同步扩展命令词表与游戏中的处理器注册表。</p>
 *
 * @author Michael Kölling and David J. Barnes
 * @version 1.0
 */
public class CommandWords
{
    /** 所有合法命令词；数组内容在类加载后不再改变。 */
    private static final String[] validCommands = {
            "go", "quit", "help"
    };

    /**
     * 创建命令词表。
     *
     * <p>合法命令词保存在静态常量中，因此实例无需保存额外状态。</p>
     */
    public CommandWords()
    {
        // 合法命令词已由静态常量初始化，无需额外操作。
    }

    /**
     * 判断给定单词是否为合法命令词。
     *
     * @param aString 待检查的单词，可以为 {@code null}
     * @return 若单词与某个合法命令词完全相等则返回 {@code true}
     */
    public boolean isCommand(String aString)
    {
        for(int i = 0; i < validCommands.length; i++) {
            if(validCommands[i].equals(aString))
                return true;
        }
        return false;
    }

    /**
     * 将所有合法命令词以空格分隔输出到标准输出。
     */
    public void showAll()
    {
        for(String command: validCommands) {
            System.out.print(command + "  ");
        }
        System.out.println();
    }
}
