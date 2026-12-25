package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * {@link Command} 命令值对象的单元测试。
 */
class CommandTest
{
    /**
     * 验证带参数命令的读取与状态判断。
     */
    @Test
    void exposesCommandWordAndOptionalArgument()
    {
        Command command = new Command("go", "east");

        assertEquals("go", command.getCommandWord());
        assertEquals("east", command.getSecondWord());
        assertFalse(command.isUnknown());
        assertTrue(command.hasSecondWord());
    }

    /**
     * 验证不带参数的合法命令。
     */
    @Test
    void supportsCommandWithoutArgument()
    {
        Command command = new Command("look", null);

        assertFalse(command.isUnknown());
        assertFalse(command.hasSecondWord());
        assertNull(command.getSecondWord());
    }

    /**
     * 验证未知命令以空命令词表示，同时仍可携带第二单词供提示使用。
     */
    @Test
    void representsUnknownCommand()
    {
        Command command = new Command(null, "east");

        assertTrue(command.isUnknown());
        assertTrue(command.hasSecondWord());
        assertNull(command.getCommandWord());
    }
}
