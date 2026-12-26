package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * {@link CommandWords} 命令词表的单元测试。
 */
class CommandWordsTest
{
    /**
     * 验证重构后原命令与新增命令均在合法命令词表中。
     */
    @Test
    void recognizesAllOriginalAndExpandedCommands()
    {
        CommandWords words = new CommandWords();
        List<String> expected = List.of(
                "help", "go", "quit", "look", "back", "take", "drop", "items", "eat", "map", "use");

        assertEquals(expected, words.getValidCommands());
        for(String command : expected)
        {
            assertTrue(words.isCommand(command), command);
        }
    }

    /**
     * 验证未知、大小写不规范和空值不会被误认为合法命令词。
     */
    @Test
    void rejectsUnknownNullAndUppercaseWords()
    {
        CommandWords words = new CommandWords();

        assertFalse(words.isCommand(null));
        assertFalse(words.isCommand("fly"));
        assertFalse(words.isCommand("GO"));
        assertFalse(words.isCommand(""));
    }

    /**
     * 验证对外列表不可被调用者篡改。
     */
    @Test
    void exposesUnmodifiableCommandList()
    {
        CommandWords words = new CommandWords();

        assertThrows(UnsupportedOperationException.class,
                () -> words.getValidCommands().add("fly"));
    }

    /**
     * 验证帮助列表写入注入的输出流且包含全部命令词。
     */
    @Test
    void writesAllCommandsToProvidedStream()
    {
        CommandWords words = new CommandWords();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8);

        words.showAll(output);

        String text = bytes.toString(StandardCharsets.UTF_8);
        for(String command : words.getValidCommands())
        {
            assertTrue(text.contains(command), command);
        }
    }
}
