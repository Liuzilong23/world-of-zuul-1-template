package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

import org.junit.jupiter.api.Test;

/**
 * {@link Parser} 输入解析与输出注入的单元测试。
 */
class ParserTest
{
    /** 捕获解析器输出提示的字节流。 */
    private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();

    /** 将提示文本解码为 UTF-8 字符串的输出流。 */
    private final PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8);

    /**
     * 创建读取指定脚本的解析器。
     *
     * @param input 模拟的用户输入文本
     * @return 解析器实例
     */
    private Parser parserFor(String input)
    {
        return new Parser(new Scanner(input), output);
    }

    /**
     * 验证命令词与方向转为小写、前后空白被忽略、多余单词被丢弃。
     */
    @Test
    void parsesOriginalAndExpandedCommandsCaseInsensitively()
    {
        Parser parser = parserFor("  TAKE   Battery  and ignore this\n");

        Command command = parser.getCommand();

        assertEquals("take", command.getCommandWord());
        assertEquals("battery", command.getSecondWord());
        assertFalse(command.isUnknown());
        assertTrue(bytes.toString(StandardCharsets.UTF_8).contains("> "));
    }

    /**
     * 验证无参数命令的第二个单词为空。
     */
    @Test
    void parsesSingleWordCommandWithoutArgument()
    {
        Command command = parserFor("LOOK\n").getCommand();

        assertEquals("look", command.getCommandWord());
        assertNull(command.getSecondWord());
        assertFalse(command.hasSecondWord());
    }

    /**
     * 验证未知单词被标为未知命令，同时保留规范化后的第二单词。
     */
    @Test
    void marksUnknownWordsAsUnknownCommands()
    {
        Command command = parserFor("FLY HIGH\n").getCommand();

        assertTrue(command.isUnknown());
        assertNull(command.getCommandWord());
        assertEquals("high", command.getSecondWord());
    }

    /**
     * 验证空行和纯空白输入不会抛出异常，而是得到未知命令。
     */
    @Test
    void treatsBlankInputAsUnknownCommand()
    {
        Command empty = parserFor("\n").getCommand();
        Command whitespace = parserFor("    \n").getCommand();

        assertTrue(empty.isUnknown());
        assertFalse(empty.hasSecondWord());
        assertTrue(whitespace.isUnknown());
        assertFalse(whitespace.hasSecondWord());
    }

    /**
     * 验证输入结束时返回 quit，使交互循环可以自然结束。
     */
    @Test
    void returnsQuitOnEndOfInput()
    {
        Command command = parserFor("").getCommand();

        assertEquals("quit", command.getCommandWord());
        assertFalse(command.hasSecondWord());
    }

    /**
     * 验证帮助命令通过同一个注入输出流列出全部可用命令。
     */
    @Test
    void writesCommandListToInjectedOutput()
    {
        Parser parser = parserFor("");

        parser.showCommands();

        String text = bytes.toString(StandardCharsets.UTF_8);
        for(String word : new CommandWords().getValidCommands())
        {
            assertTrue(text.contains(word), word);
        }
    }

    /**
     * 验证图形界面使用的 parseLine 直接解析字符串且不会输出终端提示符。
     */
    @Test
    void parsesStringLineWithoutConsumingScannerOrWritingPrompt()
    {
        Parser parser = parserFor("go west\n");
        bytes.reset();

        Command command = parser.parseLine("  TAKE   Notebook  extra ");

        assertEquals("take", command.getCommandWord());
        assertEquals("notebook", command.getSecondWord());
        assertEquals(0, bytes.size());
        assertEquals("go", parser.getCommand().getCommandWord());
    }

    /**
     * 验证直接解析字符串时拒绝 null，避免图形界面静默吞掉调用错误。
     */
    @Test
    void rejectsNullInputForDirectStringParsing()
    {
        Parser parser = parserFor("");

        assertThrows(NullPointerException.class, () -> parser.parseLine(null));
    }
}
