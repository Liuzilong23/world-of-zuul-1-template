package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import java.util.Scanner;
import org.junit.jupiter.api.Test;

/**
 * 三校区扩展地图与原有命令处理器的端到端集成测试。
 */
class CampusGameTest
{
    /** 用中文输入脚本启动完整三校区游戏。 */
    private Game newChineseGame(String script)
    {
        PrintStream output = new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8);
        return new Game(new Scanner(script), output, new Random(0L), GameText.CHINESE,
                new CampusMap(GameText.CHINESE, new Random(0L)));
    }

    /** 使用真实 play 脚本与 Parser，验证中文地图命令、逐层移动和回退到访记录。 */
    @Test
    void mapCommandTracksRealChineseMovementAndBacktracking()
    {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        Game game = new Game(new Scanner("地图\n前往 北\n地图\n回退\n地图\n退出\n"), output,
                new Random(0L), GameText.CHINESE, new CampusMap(GameText.CHINESE, new Random(0L)));

        game.play();

        String text = bytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
        assertTrue(text.contains("欢迎来到武汉理工大学三校区文字导览"));
        assertTrue(text.contains("共有 43 个地点"));
        String[] maps = text.split("╔══");
        assertEquals(4, maps.length);
        assertTrue(maps[1].contains("已探索 1 / 43 个地点"));
        assertTrue(maps[1].contains("●南院南门（卓越门）"));
        assertTrue(maps[1].contains("北 → 厚德楼"));
        assertTrue(maps[1].contains("西 → 南湖体育中心"));
        assertTrue(text.contains("厚德片区的教学楼"));
        assertTrue(maps[2].contains("已探索 2 / 43 个地点"));
        assertTrue(maps[2].contains("●厚德楼"));
        assertTrue(maps[2].contains("○南院南门（卓越门）"));
        assertTrue(maps[2].contains("南湖校区 · 南院  [2/11]"));
        assertTrue(maps[3].contains("已探索 2 / 43 个地点"));
        assertTrue(maps[3].contains("●南院南门（卓越门）"));
        assertTrue(maps[3].contains("○厚德楼"));
        assertEquals("南院南门（卓越门）", game.getPlayer().getCurrentRoom().getShortDescription());
    }

    /** 从南院南门出发，途中两次进食堂补充体力，最终走到马房山东院图书馆。 */
    @Test
    void scriptedWalkConnectsAllThreeCampusesThroughParser()
    {
        String script = String.join("\n",
                "前往 北", "前往 北", "前往 北", "前往 北", "前往 东", "前往 北", "前往 北", "前往 北",
                "拾取 三明治", "吃 三明治",
                "前往 南", "前往 西", "前往 北", "前往 东", "前往 东", "前往 北", "前往 东",
                "拾取 热干面", "吃 热干面", "前往 西", "前往 北", "前往 北", "前往 北", "前往 北",
                "前往 北", "前往 东", "前往 北", "前往 东", "前往 东", "前往 东", "前往 东",
                "地图", "退出", "");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        Game game = new Game(new Scanner(script), output, new Random(10L), GameText.CHINESE,
                new CampusMap(GameText.CHINESE, new Random(10L)));

        game.play();

        String text = bytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
        assertEquals("东院图书馆", game.getPlayer().getCurrentRoom().getShortDescription(), text);
        assertTrue(text.contains("你位于心至楼（南湖图书馆）。"));
        assertTrue(text.contains("你位于爱特楼（IT楼）。"));
        assertTrue(text.contains("你位于飞马广场。"));
        assertTrue(text.contains("你位于马房山广场（马房山通道）。"));
        assertTrue(text.contains("你位于东院图书馆。"));
        assertTrue(text.contains("东院同学们借阅和自习的图书馆"));
        assertTrue(text.contains("打印机 - 一台小巧的办公打印机 (7.0 kg)"));
        assertTrue(text.contains("已探索 26 / 43 个地点"));
        for(String campus : new String[] {"南湖校区 · 南院", "鉴湖校区（南湖校区北院）",
                "马房山校区 · 西院", "马房山校区 · 东院"})
        {
            assertTrue(text.contains(campus), campus);
        }
    }

    /** 英文启动方式保留，map 命令输出英文导览且不依赖中文解析别名。 */
    @Test
    void englishMapAliasAndWelcomeWork()
    {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        Game game = new Game(new Scanner("map\nquit\n"), output, new Random(0L), GameText.ENGLISH,
                new CampusMap(GameText.ENGLISH, new Random(0L)));

        game.play();

        String text = bytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
        assertTrue(text.contains("Welcome to the WUT three-campus text explorer!"));
        assertTrue(text.contains("=== WUT THREE-CAMPUS TEXT MAP ==="));
        assertTrue(text.contains("Explored 1 / 43 places"));
        assertTrue(text.contains("NANHU CAMPUS · SOUTH COURT  [1/11]"));
        assertEquals("at the South Gate of Nanhu South Court (Zhuoyue Gate)",
                game.getPlayer().getCurrentRoom().getShortDescription());
    }

    /** 新地图继续使用同一套物件/背包命令：在南院南门拿地图，可带到下一地点。 */
    @Test
    void originalInventoryRulesWorkOnExpandedMap()
    {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        Game game = new Game(new Scanner("拾取 地图\n前往 北\n物品\n退出\n"), output,
                new Random(0L), GameText.CHINESE, new CampusMap(GameText.CHINESE, new Random(0L)));

        game.play();

        String text = bytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
        assertTrue(text.contains("你拿起了地图。"));
        assertTrue(text.contains("你位于厚德楼。"));
        assertTrue(text.contains("你随身携带的物品："));
        assertTrue(text.contains("地图 - 一张破旧的校园地图 (0.5 kg)"));
        assertEquals(1, game.getPlayer().findItem("地图").stream().count());
    }
}
