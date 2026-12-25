package cn.edu.whut.sept.zuul;

import java.util.Scanner;

/**
 * 语法解析器：读取一行用户输入并转换为 {@link Command} 对象。
 *
 * <p>解析器只关心一行中的前两个单词：第一个作为命令词，
 * 第二个作为可选参数。第一个单词是否合法由 {@link CommandWords} 判断。
 * 输入和命令词表的变化都被封装在本类中，游戏主流程无需理解原始输入格式。</p>
 *
 * @author Michael Kölling and David J. Barnes
 * @version 1.0
 */
public class Parser
{
    /** 用于判断命令词是否合法的命令词表。 */
    private CommandWords commands;

    /** 读取用户输入的扫描器，默认连接到标准输入。 */
    private Scanner reader;

    /**
     * 创建连接到标准输入、使用默认命令词表的解析器。
     */
    public Parser()
    {
        commands = new CommandWords();
        reader = new Scanner(System.in);
    }

    /**
     * 显示输入提示并从用户读取下一条命令。
     *
     * <p>空行或只有空白字符的输入会被视为未知命令。除命令词和第二个单词外，
     * 同一行的后续单词按原样例逻辑忽略。</p>
     *
     * @return 解析出的命令；若第一个单词不合法，则返回的命令词为 {@code null}
     */
    public Command getCommand()
    {
        String inputLine;
        String word1 = null;
        String word2 = null;

        // 提示符不换行，使光标停留在同一行输入。
        System.out.print("> ");

        inputLine = reader.nextLine();

        // 只拆出前两个单词，其余内容不参与命令解释。
        Scanner tokenizer = new Scanner(inputLine);
        if(tokenizer.hasNext()) {
            word1 = tokenizer.next();
            if(tokenizer.hasNext()) {
                word2 = tokenizer.next();
            }
        }

        // 未知命令也包装成 Command，由 Game 统一给出提示。
        if(commands.isCommand(word1)) {
            return new Command(word1, word2);
        }
        else {
            return new Command(null, word2);
        }
    }

    /**
     * 输出当前可用的全部命令词。
     */
    public void showCommands()
    {
        commands.showAll();
    }
}
