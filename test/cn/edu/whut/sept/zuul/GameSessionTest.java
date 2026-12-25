package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

/**
 * 图形界面控制器 {@link GameSession} 的单元测试。
 *
 * <p>测试只操作内存会话，不创建 Swing 窗口，因此可在无桌面环境下稳定运行。</p>
 */
class GameSessionTest
{
    /**
     * 创建魔法饼干位于 outside 的可重复会话。
     *
     * @return 随机种子为 0 的新会话
     */
    private GameSession newSession()
    {
        return new GameSession(new Random(0L));
    }

    /**
     * 验证初始会话展示的房间文本包含位置、出口和起始物件。
     */
    @Test
    void lookReturnsInitialRoomDescriptionWithoutTerminalPrompt()
    {
        GameSession session = newSession();

        String output = session.execute("look");

        assertFalse(session.isFinished());
        assertTrue(output.contains("You are outside the main entrance of the university."));
        assertTrue(output.contains("Exits: east south west"));
        assertTrue(output.contains("map - a worn campus map (0.5 kg)"));
        assertTrue(output.contains("cookie - a magic cookie"));
        assertFalse(output.startsWith("> "));
        assertFalse(output.contains("\r"));
    }

    /**
     * 验证图形界面命令与终端共用 Parser 的空白、大小写与多余词处理规则。
     */
    @Test
    void executeNormalizesCommandInputLikeConsole()
    {
        GameSession session = newSession();

        String output = session.execute("  GO   EAST   ignored words  ");

        assertEquals("in a lecture theater", session.getPlayer().getCurrentRoom().getShortDescription());
        assertTrue(output.contains("You are in a lecture theater."));
        assertTrue(output.contains("notebook - a lined notebook for lecture notes (1.0 kg)"));
    }

    /**
     * 验证返回、未知命令、缺少参数与非法参数均返回可显示文本且状态不倒转。
     */
    @Test
    void reportsErrorsThroughReturnedTextAndPreservesState()
    {
        GameSession session = newSession();
        Room start = session.getPlayer().getCurrentRoom();

        assertTrue(session.execute("fly away").contains("I don't know what you mean..."));
        assertEquals(start, session.getPlayer().getCurrentRoom());
        assertEquals("Go where?\n", session.execute("go"));
        assertEquals("Take what?\n", session.execute("take"));
        assertEquals("There is no ghost here.\n", session.execute("take ghost"));
        assertEquals("You are at the start of your journey. You cannot go back.\n",
                session.execute("back"));
        assertEquals(start, session.getPlayer().getCurrentRoom());
        assertFalse(session.isFinished());
        assertThrows(NullPointerException.class, () -> session.execute(null));
    }

    /**
     * 验证拾取、丢弃、清单、超重和扩容通过会话返回正确结果并同步玩家状态。
     */
    @Test
    void executesExpandedCommandsAndKeepsStateInSync()
    {
        GameSession session = newSession();

        assertEquals("You take the cookie.\n", session.execute("take cookie"));
        String cookieMessage = session.execute("eat cookie");
        assertTrue(cookieMessage.contains("now 10.0 kg"));
        assertEquals(10.0, session.getPlayer().getCarryingCapacity(), 1.0e-9);

        session.execute("go south");
        assertTrue(session.execute("items").contains("Room total weight: 5.5 kg"));
        assertEquals("You take the laptop.\n", session.execute("take laptop"));
        assertEquals("You drop the laptop.\n", session.execute("drop laptop"));
        assertTrue(session.execute("items").contains("Inventory total weight: 0.0 kg"));
        session.execute("go east");
        assertEquals("You take the printer.\n", session.execute("take printer"));
        assertTrue(session.execute("drop all").contains("all your items"));
        assertTrue(session.getPlayer().getInventory().isEmpty());
        assertTrue(session.getPlayer().getCurrentRoom().findItem("printer").isPresent());
    }

    /**
     * 验证 quit 发出告别语并结束会话，之后继续提交命令不会改变任何状态。
     */
    @Test
    void quitFinishesSessionAndFurtherCommandsAreIgnored()
    {
        GameSession session = newSession();
        Room position = session.getPlayer().getCurrentRoom();

        assertEquals("Thank you for playing.  Good bye.\n", session.execute("quit"));
        assertTrue(session.isFinished());
        assertEquals("", session.execute("go east"));
        assertEquals("", session.execute("take map"));
        assertEquals(position, session.getPlayer().getCurrentRoom());
        assertTrue(session.getPlayer().getInventory().isEmpty());
        assertTrue(session.execute("quit").isEmpty());
    }

    /**
     * 验证带多余参数的 quit 只报告格式错误，不会提前结束会话。
     */
    @Test
    void quitWithArgumentDoesNotFinishSession()
    {
        GameSession session = newSession();

        assertEquals("Quit what?\n", session.execute("quit now"));

        assertFalse(session.isFinished());
        assertTrue(session.execute("look").contains("You are outside"));
    }

    /**
     * 验证两个会话完全独立，一个会话拾取物件不会影响另一个会话。
     */
    @Test
    void sessionsHaveIndependentMutableState()
    {
        GameSession first = newSession();
        GameSession second = newSession();

        first.execute("take map");

        assertTrue(first.getPlayer().findItem("map").isPresent());
        assertTrue(second.getPlayer().findItem("map").isEmpty());
        assertTrue(second.getPlayer().getCurrentRoom().findItem("map").isPresent());
        assertTrue(second.execute("take map").contains("You take the map."));
    }

    /**
     * 验证会话仍可注入随机源控制魔法饼干位置，界面与新游戏语义可重复。
     */
    @Test
    void honorsInjectedRandomSourceForMagicCookie()
    {
        GameSession defaultSeed = newSession();
        assertTrue(defaultSeed.getRooms().get(0).findItem(Game.MAGIC_COOKIE_NAME).isPresent());

        Random chooseLastRoom = new Random(0L)
        {
            @Override
            public int nextInt(int bound)
            {
                return bound - 1;
            }
        };
        GameSession fixedLast = new GameSession(chooseLastRoom);
        assertTrue(fixedLast.getRooms().get(4).findItem(Game.MAGIC_COOKIE_NAME).isPresent());
        assertTrue(fixedLast.getRooms().get(0).findItem(Game.MAGIC_COOKIE_NAME).isEmpty());
        assertTrue(defaultSeed.execute("take cookie").contains("You take the cookie."));
        assertEquals(1, defaultSeed.getPlayer().getInventory().size());
    }
}
