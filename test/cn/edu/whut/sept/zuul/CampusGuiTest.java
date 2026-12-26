package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * 三校区可视化适配器测试：图形会话、标签压缩与43节点地图自渲染。
 */
class CampusGuiTest
{
    /** 三校区图形会话复用原 Game，地图/查看/移动/回退/物品都生效。 */
    @Test
    void graphicalSessionDrivesExpandedCampusMap()
    {
        Random random = new Random(0L);
        CampusMap campus = new CampusMap(GameText.CHINESE, random);
        GameSession session = new GameSession(random, GameText.CHINESE, campus);
        assertNotNull(session.getCampusMap());
        assertEquals(43, session.getRooms().size());
        assertTrue(session.execute("查看").contains("南院南门（卓越门）"));
        assertTrue(session.execute("前往 北").contains("你位于厚德楼。"));
        String map = session.execute("地图");
        assertTrue(map.contains("已探索 2 / 43 个地点"));
        assertTrue(map.contains("●厚德楼"));
        assertTrue(session.execute("回退").contains("你位于南院南门（卓越门）。"));
        assertTrue(session.execute("拾取 地图").contains("你拿起了地图。"));
        assertEquals(1, session.getPlayer().findItem("地图").stream().count());
        assertEquals(4, session.getPlayer().getCurrentRoom().getExitDirections().size());
    }

    /** 中文节点去掉括号别名，英文去掉at并去掉括号，输出短而可辨的标签。 */
    @Test
    void compactLabelsFitVisualNodes()
    {
        assertEquals("南院南门", CampusMapPainter.compactLabel("南院南门（卓越门）", true));
        assertEquals("爱特楼", CampusMapPainter.compactLabel("爱特楼（IT楼）", true));
        assertEquals("北院第一教学楼", CampusMapPainter.compactLabel("北院第一教学楼（北教一）", true));
        assertEquals("the South Gate of Nanhu South Court",
                CampusMapPainter.compactLabel("at the South Gate of Nanhu South Court (Zhuoyue Gate)", false));
        assertEquals("飞马广场", CampusMapPainter.compactLabel("飞马广场", true));
    }

    /** 离屏绘制真实43节点地图产生丰富颜色，含金色当前节点与亮色连线。 */
    @Test
    void offscreenPaintingDrawsAllRegionsAndHighlightsCurrentRoom()
    {
        CampusMap campus = new CampusMap(GameText.CHINESE, new Random(0L));
        BufferedImage image = new BufferedImage(1124, 484, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        CampusMapPainter.paint(g, image.getWidth(), image.getHeight(), campus, campus.startRoom(), GameText.CHINESE);
        g.dispose();
        int gold = 0;
        int brightBlue = 0;
        int opaqueColors = 0;
        java.util.HashSet<Integer> colors = new java.util.HashSet<>();
        Color expectedGold = new Color(250, 204, 21);
        for(int y = 0; y < image.getHeight(); y += 2)
        {
            for(int x = 0; x < image.getWidth(); x += 2)
            {
                int rgb = image.getRGB(x, y);
                colors.add(rgb);
                Color color = new Color(rgb);
                if(Math.abs(color.getRed() - expectedGold.getRed()) < 6
                        && Math.abs(color.getGreen() - expectedGold.getGreen()) < 6
                        && Math.abs(color.getBlue() - expectedGold.getBlue()) < 6)
                {
                    gold++;
                }
                if(color.getBlue() > 180 && color.getGreen() > 130 && color.getRed() < 120)
                {
                    brightBlue++;
                }
            }
        }
        opaqueColors = colors.size();
        assertTrue(opaqueColors > 100, "map should contain regional palettes and antialiasing");
        assertTrue(gold > 100, "current South Gate node must be highlighted gold");
        assertTrue(brightBlue > 10, "current exits must be highlighted bright blue");
        assertFalse(new Color(image.getRGB(0, 0)).equals(new Color(image.getRGB(500, 300))));
    }
}
