package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

/**
 * 简体中文界面文本、中文命令别名与本地化领域数据的集成测试。
 *
 * <p>会话直接由 {@link GameText#CHINESE} 创建，不依赖 Swing 窗口；同一场景使用
 * 固定随机种子 0，因此魔法饼干确定位于起始房间门外。</p>
 */
class ChineseLocalizationTest
{
    /**
     * 创建中文、固定种子的测试会话。
     *
     * @return 魔法饼干位于起始房间的会话
     */
    private GameSession newChineseSession()
    {
        return new GameSession(new Random(0L), GameText.CHINESE);
    }

    /**
     * 验证房间位置、出口方向、物品描述与重量全部为中文，且不泄漏英文模板文本。
     */
    @Test
    void lookReturnsCompleteChineseRoomDescription()
    {
        GameSession session = newChineseSession();

        String output = session.execute("查看");

        assertTrue(output.contains("你位于大学正门外。"));
        assertTrue(output.contains("出口： 东 南 西"));
        assertTrue(output.contains("地图 - 一张破旧的校园地图 (0.5 kg)"));
        assertTrue(output.contains("魔法饼干 - 一块能永久提升负重上限的魔法饼干 (0.2 kg)"));
        assertFalse(output.contains("You are"));
        assertFalse(output.contains("Exits:"));
        assertFalse(output.contains("outside"));
        assertFalse(output.contains("cookie"));
    }

    /**
     * 验证中文指令“前往/拾取/回退/物品”经由同一解析与领域模型正确执行。
     */
    @Test
    void chineseCommandsMoveTakeBackAndReportInventory()
    {
        GameSession session = newChineseSession();

        String moved = session.execute("前往 东");
        assertEquals("报告厅里", session.getPlayer().getCurrentRoom().getShortDescription());
        assertTrue(moved.contains("你位于报告厅里。"));
        assertTrue(moved.contains("出口： 西"));
        assertTrue(moved.contains("笔记本 - 一本带横线的课堂笔记本 (1.0 kg)"));

        assertEquals("你拿起了笔记本。\n", session.execute("拾取 笔记本"));
        assertTrue(session.getPlayer().findItem("笔记本").isPresent());

        String back = session.execute("回退");
        assertTrue(back.contains("你位于大学正门外。"));
        assertEquals(1.0, session.getPlayer().getInventoryWeight(), 1.0e-9);

        String report = session.execute("物品");
        assertTrue(report.contains("当前房间里的物品："));
        assertTrue(report.contains("地图 - 一张破旧的校园地图 (0.5 kg)"));
        assertTrue(report.contains("房间物品总重：0.7 kg"));
        assertTrue(report.contains("你随身携带的物品："));
        assertTrue(report.contains("背包总重：1.0 kg"));
        assertTrue(report.contains("负重上限：5.0 kg"));
        assertTrue(report.contains("剩余容量：4.0 kg"));
    }

    /**
     * 验证未知命令、缺少参数、无出口、无历史和未持有物件全部给出中文提示。
     */
    @Test
    void chineseErrorsAndBoundaryPromptsAreLocalized()
    {
        GameSession session = newChineseSession();

        assertEquals("我不明白你的意思……\n", session.execute("飞起来"));
        assertEquals("要去哪里？\n", session.execute("前往"));
        assertEquals("这个方向没有门！\n", session.execute("前往 北"));
        assertEquals("你已经回到旅程的起点，无法继续回退。\n", session.execute("回退"));
        assertEquals("要拾取什么？\n", session.execute("拾取"));
        assertEquals("这里没有“幽灵”。\n", session.execute("拾取 幽灵"));
        assertEquals("要丢弃什么？\n", session.execute("丢弃"));
        assertEquals("你没有携带地图。\n", session.execute("丢弃 地图"));
        assertEquals("你身上没有任何物品。\n", session.execute("丢弃 全部"));
        assertEquals("要吃什么？\n", session.execute("吃"));
        assertEquals("你只能吃魔法饼干。\n", session.execute("吃 三明治"));
        assertEquals("你没有魔法饼干。\n", session.execute("吃 饼干"));
        assertFalse(session.isFinished());
        assertEquals("大学正门外", session.getPlayer().getCurrentRoom().getShortDescription());
    }

    /**
     * 验证中文魔法饼干、扩容、负重上限与全部丢弃的完整流程。
     */
    @Test
    void chineseCookieCapacityAndDropFlowWorks()
    {
        GameSession session = newChineseSession();

        assertEquals("你拿起了魔法饼干。\n", session.execute("拾取 魔法饼干"));
        assertEquals("你吃掉了魔法饼干。你的负重上限现在为 10.0 kg。\n",
                session.execute("吃 饼干"));
        assertEquals(10.0, session.getPlayer().getCarryingCapacity(), 1.0e-9);
        assertTrue(session.getPlayer().getInventory().isEmpty());
        assertEquals("你没有魔法饼干。\n", session.execute("吃 魔法饼干"));

        session.execute("前往 南");
        assertEquals("你拿起了笔记本电脑。\n", session.execute("拾取 笔记本电脑"));
        assertEquals("你拿起了电池。\n", session.execute("拾取 电池"));
        assertEquals(5.5, session.getPlayer().getInventoryWeight(), 1.0e-9);
        assertEquals("你放下了所有物品。\n", session.execute("丢弃 全部"));
        assertTrue(session.getPlayer().getInventory().isEmpty());
        assertTrue(session.getPlayer().getCurrentRoom().findItem("笔记本电脑").isPresent());
        assertTrue(session.getPlayer().getCurrentRoom().findItem("电池").isPresent());
    }

    /**
     * 验证超重提示使用中文并正确插入物品重量与剩余容量；恰好满载仍允许。
     */
    @Test
    void chineseOverweightMessageContainsLocalizedWeights()
    {
        GameSession session = newChineseSession();
        session.execute("拾取 地图");
        session.execute("前往 南");
        assertEquals("你拿起了笔记本电脑。\n", session.execute("拾取 笔记本电脑"));
        assertEquals(5.0, session.getPlayer().getInventoryWeight(), 1.0e-9);

        assertEquals("你拿不动电池。它重 1.0 kg，但你只剩 0.0 kg 的负重容量。\n",
                session.execute("拾取 电池"));

        assertEquals(2, session.getPlayer().getInventory().size());
        assertTrue(session.getPlayer().getCurrentRoom().findItem("电池").isPresent());
    }

    /**
     * 验证帮助列表与退出告别语为中文，中文退出后会话结束，且英文原始命令仍可被识别。
     */
    @Test
    void chineseHelpFarewellAndOriginalEnglishTokensRemainUsable()
    {
        GameSession session = newChineseSession();

        String help = session.execute("帮助");
        assertTrue(help.contains("你迷路了。你孤身一人，在校园里徘徊。"));
        assertTrue(help.contains("你可以使用以下指令："));
        assertTrue(help.contains("帮助  前往  退出  查看  回退  拾取  丢弃  物品  吃"));

        // 汉化模式仍接受原英文命令词，输出继续使用中文。
        assertTrue(session.execute("go east").contains("你位于报告厅里。"));
        assertTrue(session.execute("back").contains("你位于大学正门外。"));
        assertEquals("感谢游玩，再见！\n", session.execute("退出"));
        assertTrue(session.isFinished());
        assertEquals("", session.execute("查看"));
    }
}
