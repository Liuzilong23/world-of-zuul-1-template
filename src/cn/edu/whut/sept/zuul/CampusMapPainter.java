package cn.edu.whut.sept.zuul;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 将 {@link CampusMap} 的 43 个文字房间绘制成按三校区片区组织的可视化示意图。
 *
 * <p>节点位置是仅为阅读服务的紧凑网格，不属于 {@link CampusMap} 的领域规则；
 * 每一条连线都直接来自 {@link Room#getExitDirections()}，当前房间、可走出口高亮
 * 也来自真实 {@link Room}/{@link GameSession} 状态，不是另行硬编码的假地图。</p>
 *
 * @since 4.1
 */
final class CampusMapPainter
{
    /** 地图深色背景渐变起点。 */
    private static final Color BACKGROUND_START = new Color(15, 23, 42);
    /** 地图深色背景渐变终点。 */
    private static final Color BACKGROUND_END = new Color(30, 41, 59);
    /** 当前房间节点填充色。 */
    private static final Color CURRENT_FILL = new Color(250, 204, 21);
    /** 当前房间文字色。 */
    private static final Color CURRENT_TEXT = new Color(15, 23, 42);
    /** 当前出口线色。 */
    private static final Color ACTIVE_LINE = new Color(56, 189, 248);
    /** 普通连线色（半透明灰蓝）。 */
    private static final Color IDLE_LINE = new Color(100, 116, 139, 105);
    /** 中文界面字体族。 */
    private static final String FONT_FAMILY = "Microsoft YaHei UI";

    /**
     * 工具类不允许实例化。
     */
    private CampusMapPainter()
    {
    }

    /**
     * 片区配色与边框。
     *
     * @param accent 节点边框、标题与连线基色
     * @param fill 片区卡片底色
     * @param nodeFill 普通节点填充色
     */
    private record Style(Color accent, Color fill, Color nodeFill)
    {
    }

    /**
     * 一个房间绘制出的中心点和节点边框。
     *
     * @param center 节点中心
     * @param box 节点圆角矩形
     */
    private record Placed(Point2D.Double center, RoundRectangle2D.Double box)
    {
    }

    /**
     * 需要在节点上方绘制的当前出口方向标签。
     *
     * @param direction 方向词
     * @param center 标签中心
     */
    private record Badge(String direction, Point2D.Double center)
    {
    }

    /**
     * 绘制整张三校区可视化地图。
     *
     * @param g2 已启用抗锯齿的绘图上下文
     * @param width 面板宽度
     * @param height 面板高度
     * @param campus 三校区地图
     * @param current 当前房间
     * @param text 语言资源
     */
    static void paint(Graphics2D g2, int width, int height, CampusMap campus, Room current, GameText text)
    {
        paint(g2, width, height, campus, current, text, null, 0);
    }

    /**
     * 绘制三校区地图，并叠加实时老师、罗盘零件标记与胜负动画。
     *
     * @param g2 上下文
     * @param width 宽
     * @param height 高
     * @param campus 地图
     * @param current 当前房间
     * @param text 语言
     * @param session 图形会话，可为 null
     * @param victoryFrame 胜利动画帧
     */
    static void paint(Graphics2D g2, int width, int height, CampusMap campus, Room current, GameText text,
                      GameSession session, int victoryFrame)
    {
        g2.setPaint(new GradientPaint(0, 0, BACKGROUND_START, width, height, BACKGROUND_END));
        g2.fillRect(0, 0, width, height);
        drawHeading(g2, width, text, campus.rooms().size());

        int pad = 14;
        int gap = 10;
        int top = 42;
        int bottom = height - 12;
        int totalHeight = bottom - top;
        int available = width - 2 * pad - 2 * gap;
        int southWidth = (int) (available * 0.355);
        int middleWidth = (int) (available * 0.275);
        int eastWidth = available - southWidth - middleWidth;
        int jianhuHeight = (int) (totalHeight * 0.455);
        int linkHeight = 32;
        int westHeight = totalHeight - jianhuHeight - linkHeight - 2 * gap;
        int middleX = pad + southWidth + gap;
        int eastX = middleX + middleWidth + gap;

        Map<CampusMap.Area, Rectangle2D.Double> areas = new EnumMap<>(CampusMap.Area.class);
        areas.put(CampusMap.Area.NANHU_SOUTH, new Rectangle2D.Double(pad, top, southWidth, totalHeight));
        areas.put(CampusMap.Area.JIANHU, new Rectangle2D.Double(middleX, top, middleWidth, jianhuHeight));
        areas.put(CampusMap.Area.MAFANG_WEST, new Rectangle2D.Double(middleX, top + jianhuHeight + gap,
                middleWidth, westHeight));
        areas.put(CampusMap.Area.MAFANG_LINK, new Rectangle2D.Double(middleX, bottom - linkHeight,
                middleWidth, linkHeight));
        areas.put(CampusMap.Area.MAFANG_EAST, new Rectangle2D.Double(eastX, top, eastWidth, totalHeight));

        EnumMap<CampusMap.Area, List<Room>> groups = new EnumMap<>(CampusMap.Area.class);
        for(CampusMap.Area area : CampusMap.Area.values())
        {
            groups.put(area, new ArrayList<>());
        }
        for(Room room : campus.rooms())
        {
            groups.get(campus.areaOf(room)).add(room);
        }

        Color[] accents = {
            new Color(52, 211, 153), new Color(56, 189, 248), new Color(251, 191, 36),
            new Color(251, 146, 60), new Color(192, 132, 252)
        };
        Color[] fills = {
            new Color(16, 43, 39), new Color(15, 39, 55), new Color(48, 39, 24),
            new Color(53, 32, 22), new Color(36, 28, 55)
        };
        Color[] nodeFills = {
            new Color(23, 62, 54), new Color(22, 56, 77), new Color(67, 55, 30),
            new Color(77, 45, 27), new Color(50, 40, 79)
        };
        Map<CampusMap.Area, Style> styles = new EnumMap<>(CampusMap.Area.class);
        int styleIndex = 0;
        for(CampusMap.Area area : CampusMap.Area.values())
        {
            styles.put(area, new Style(accents[styleIndex], fills[styleIndex], nodeFills[styleIndex]));
            styleIndex++;
        }

        Map<Room, Placed> placed = new HashMap<>();
        for(CampusMap.Area area : CampusMap.Area.values())
        {
            Rectangle2D.Double rect = areas.get(area);
            List<Room> list = groups.get(area);
            drawArea(g2, rect, area.displayName(text), list.size(), styles.get(area));
            double[][] coordinates = coordinates(area);
            for(int index = 0; index < list.size(); index++)
            {
                double relX = index < coordinates.length ? coordinates[index][0] : 0.5;
                double relY = index < coordinates.length ? coordinates[index][1] : 0.5;
                Point2D.Double center;
                double nodeWidth;
                double nodeHeight;
                if(area == CampusMap.Area.MAFANG_LINK)
                {
                    center = new Point2D.Double(rect.getCenterX(), rect.getCenterY());
                    nodeWidth = Math.min(rect.width - 20, 210);
                    nodeHeight = 24;
                }
                else
                {
                    double innerTop = rect.y + 29;
                    double innerHeight = rect.height - 39;
                    center = new Point2D.Double(rect.x + rect.width * relX, innerTop + innerHeight * relY);
                    switch(area)
                    {
                        case NANHU_SOUTH -> {
                            nodeWidth = 108;
                            nodeHeight = 27;
                        }
                        case MAFANG_EAST -> {
                            nodeWidth = Math.min(104, rect.width * 0.27);
                            nodeHeight = 25;
                        }
                        case JIANHU -> {
                            nodeWidth = Math.min(92, rect.width * 0.30);
                            nodeHeight = 24;
                        }
                        default -> {
                            nodeWidth = Math.min(88, rect.width * 0.285);
                            nodeHeight = 24;
                        }
                    }
                }
                RoundRectangle2D.Double box = new RoundRectangle2D.Double(center.x - nodeWidth / 2,
                        center.y - nodeHeight / 2, nodeWidth, nodeHeight, nodeHeight, nodeHeight);
                placed.put(list.get(index), new Placed(center, box));
            }
        }

        List<Badge> badges = new ArrayList<>();
        drawConnections(g2, campus.rooms(), placed, current, text, badges);
        for(Room room : campus.rooms())
        {
            Placed position = placed.get(room);
            if(position != null)
            {
                drawNode(g2, room, position, styles.get(campus.areaOf(room)),
                        room == current, text);
            }
        }
        for(Badge badge : badges)
        {
            drawBadge(g2, badge, text);
        }
        if(session != null)
        {
            drawTeachersAndCompass(g2, placed, session, victoryFrame);
        }
    }

    /**
     * 绘制标题与副标题图例。
     *
     * @param g2 上下文
     * @param width 宽度
     * @param text 语言
     * @param count 地点数量
     */
    private static void drawHeading(Graphics2D g2, int width, GameText text, int count)
    {
        g2.setFont(new Font(FONT_FAMILY, Font.BOLD, 13));
        g2.setColor(new Color(226, 232, 240));
        g2.drawString(text.isChinese() ? "校 园 三 片 区 · 43 地标探索图" : "CAMPUS EXPLORER MAP", 18, 25);
        String subtitle = text.isChinese()
                ? "金色=当前位置  亮蓝=出口  红A/B=老师  青点=剩余零件"
                : "gold=current  blue=exit  red A/B=teachers  cyan=remaining parts";
        g2.setFont(new Font(FONT_FAMILY, Font.PLAIN, 11));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(new Color(148, 163, 184));
        g2.drawString(subtitle, Math.max(18, width - fm.stringWidth(subtitle) - 18), 25);
    }

    /**
     * 绘制片区卡片背景、标题和数量。
     *
     * @param g2 上下文
     * @param rect 卡片矩形
     * @param title 标题
     * @param count 房间数
     * @param style 配色
     */
    private static void drawArea(Graphics2D g2, Rectangle2D.Double rect, String title, int count, Style style)
    {
        RoundRectangle2D.Double shape = new RoundRectangle2D.Double(rect.x, rect.y, rect.width, rect.height, 18, 18);
        g2.setColor(style.fill());
        g2.fill(shape);
        g2.setColor(new Color(style.accent().getRed(), style.accent().getGreen(), style.accent().getBlue(), 115));
        g2.setStroke(new BasicStroke(1.3f));
        g2.draw(shape);
        if(rect.height > 60)
        {
            g2.setColor(style.accent());
            g2.fillRoundRect((int) rect.x + 10, (int) rect.y + 10, 4, 14, 4, 4);
            g2.setFont(new Font(FONT_FAMILY, Font.BOLD, 12));
            g2.setColor(new Color(241, 245, 249));
            String label = title + "  · " + count + (title.matches(".*[A-Za-z].*") ? " rooms" : " 处");
            g2.drawString(label, (float) rect.x + 21, (float) rect.y + 22);
        }
    }

    /**
     * 返回各片区的归一化节点坐标。数组索引等于该片区在 {@link CampusMap} 中的创建顺序。
     *
     * @param area 片区
     * @return 行数组，每项为 x、y 归一化坐标
     */
    private static double[][] coordinates(CampusMap.Area area)
    {
        return switch(area)
        {
            case NANHU_SOUTH -> new double[][] {
                {0.50, 0.93}, {0.15, 0.78}, {0.50, 0.80}, {0.50, 0.66}, {0.50, 0.53},
                {0.50, 0.37}, {0.50, 0.22}, {0.50, 0.08}, {0.15, 0.37}, {0.85, 0.37}, {0.85, 0.08}
            };
            case JIANHU -> new double[][] {
                {0.18, 0.90}, {0.18, 0.50}, {0.18, 0.30}, {0.50, 0.30}, {0.82, 0.30},
                {0.82, 0.10}, {0.50, 0.10}, {0.18, 0.10}, {0.82, 0.90}, {0.50, 0.50}
            };
            case MAFANG_WEST -> new double[][] {
                {0.50, 0.79}, {0.50, 0.33}, {0.50, 0.10}, {0.18, 0.33}, {0.18, 0.10},
                {0.50, 0.56}, {0.82, 0.33}, {0.82, 0.10}, {0.18, 0.79}, {0.18, 0.56}
            };
            case MAFANG_LINK -> new double[][] {{0.5, 0.5}};
            case MAFANG_EAST -> new double[][] {
                {0.18, 0.36}, {0.50, 0.36}, {0.82, 0.36}, {0.18, 0.635}, {0.50, 0.08},
                {0.82, 0.08}, {0.62, 0.635}, {0.18, 0.08}, {0.18, 0.90}, {0.50, 0.90}, {0.82, 0.90}
            };
        };
    }

    /**
     * 绘制所有出口的无向连线（每边一次），并收集当前出口方向标签。
     *
     * @param g2 上下文
     * @param rooms 房间列表
     * @param placed 已布点节点
     * @param current 当前房间
     * @param text 语言
     * @param badges 当前出口标签列表
     */
    private static void drawConnections(Graphics2D g2, List<Room> rooms, Map<Room, Placed> placed,
                                        Room current, GameText text, List<Badge> badges)
    {
        for(int index = 0; index < rooms.size(); index++)
        {
            Room room = rooms.get(index);
            Placed from = placed.get(room);
            if(from == null)
            {
                continue;
            }
            for(String direction : room.getExitDirections())
            {
                Room target = room.getExit(direction);
                int targetIndex = rooms.indexOf(target);
                Placed to = placed.get(target);
                if(to == null || targetIndex < index)
                {
                    continue;
                }
                boolean active = room == current || target == current;
                if(active)
                {
                    g2.setColor(ACTIVE_LINE);
                    g2.setStroke(new BasicStroke(2.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                }
                else
                {
                    g2.setColor(IDLE_LINE);
                    g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                }
                g2.draw(new Line2D.Double(from.center(), to.center()));
                if(room == current)
                {
                    Point2D.Double midpoint = new Point2D.Double(
                            (from.center().x + to.center().x) / 2.0,
                            (from.center().y + to.center().y) / 2.0);
                    badges.add(new Badge(direction, midpoint));
                }
            }
        }
    }

    /**
     * 绘制一个地点节点。
     *
     * @param g2 上下文
     * @param room 房间
     * @param placed 位置
     * @param style 片区配色
     * @param active 是否当前房间
     * @param text 语言
     */
    private static void drawNode(Graphics2D g2, Room room, Placed placed, Style style,
                                 boolean active, GameText text)
    {
        RoundRectangle2D.Double box = placed.box();
        g2.setColor(new Color(0, 0, 0, active ? 95 : 50));
        g2.fill(new RoundRectangle2D.Double(box.x + 2, box.y + 3, box.width, box.height, 18, 18));
        g2.setColor(active ? CURRENT_FILL : style.nodeFill());
        g2.fill(box);
        g2.setColor(active ? new Color(254, 240, 138) : style.accent());
        g2.setStroke(new BasicStroke(active ? 2.4f : 1.15f));
        g2.draw(box);

        String label = compactLabel(room.getShortDescription(), text.isChinese());
        int fontSize = text.isChinese() ? (active ? 12 : 10) : 9;
        Font font = new Font(FONT_FAMILY, Font.BOLD, fontSize);
        FontMetrics metrics = g2.getFontMetrics(font);
        String fitted = label;
        if(metrics.stringWidth(fitted) > box.width - 8)
        {
            while(fitted.length() > 1 && metrics.stringWidth(fitted + "…") > box.width - 8)
            {
                fitted = fitted.substring(0, fitted.length() - 1);
            }
            fitted = fitted + "…";
        }
        g2.setFont(font);
        g2.setColor(active ? CURRENT_TEXT : new Color(226, 232, 240));
        float x = (float) (box.getCenterX() - metrics.stringWidth(fitted) / 2.0);
        float y = (float) (box.getCenterY() + metrics.getAscent() * 0.36);
        g2.drawString(fitted, x, y);
        if(active)
        {
            // 金色节点上方的小光点再次强调当前位置。
            g2.setColor(new Color(254, 240, 138));
            g2.fillOval((int) box.getCenterX() - 3, (int) box.y - 8, 6, 6);
        }
    }

    /**
     * 将完整地标名压缩成卡片可容纳的短标签：去掉中文括号中的别名。
     *
     * @param description 房间短描述
     * @param chinese 是否中文
     * @return 简短标签
     */
    static String compactLabel(String description, boolean chinese)
    {
        if(chinese)
        {
            int bracket = description.indexOf('（');
            return bracket > 0 ? description.substring(0, bracket) : description;
        }
        int bracket = description.indexOf('(');
        String result = bracket > 0 ? description.substring(0, bracket).trim() : description;
        if(result.startsWith("at "))
        {
            result = result.substring(3);
        }
        return result;
    }

    /**
     * 在当前房间出口线的中点绘制方向小标签。
     *
     * @param g2 上下文
     * @param badge 标签方向与位置
     * @param text 语言
     */
    private static void drawTeachersAndCompass(Graphics2D g2, Map<Room, Placed> placed,
                                                GameSession session, int victoryFrame)
    {
        for(Map.Entry<Room, Placed> entry : placed.entrySet())
        {
            int parts = 0;
            for(Item item : entry.getKey().getItems())
            {
                if(item.getKind() == Item.Kind.BATTERY || item.getKind() == Item.Kind.MAINBOARD
                        || item.getKind() == Item.Kind.MONITOR)
                {
                    parts++;
                }
            }
            if(session.isCompassActive() && parts > 0)
            {
                RoundRectangle2D.Double box = entry.getValue().box();
                g2.setColor(new Color(34, 211, 238));
                g2.fillOval((int) box.x + 2, (int) (box.y + box.height - 7), 8, 8);
                g2.setColor(new Color(207, 250, 254));
                g2.setFont(new Font("Consolas", Font.BOLD, 9));
                g2.drawString("x" + parts, (float) box.getMaxX() - 14, (float) box.y + 10);
            }
        }
        int slot = 0;
        for(Teacher teacher : session.getTeachers())
        {
            Placed position = placed.get(teacher.getCurrentRoom());
            if(position != null)
            {
                int cx = (int) position.box().getMaxX() - 6 - slot * 18;
                int cy = (int) position.box().getY() - 3;
                g2.setColor(new Color(190, 24, 50));
                g2.fillOval(cx - 10, cy - 10, 20, 20);
                g2.setColor(new Color(254, 226, 226));
                g2.setStroke(new BasicStroke(1.6f));
                g2.drawOval(cx - 10, cy - 10, 20, 20);
                g2.setFont(new Font(FONT_FAMILY, Font.BOLD, 10));
                String mark = slot == 0 ? "A" : "B";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(mark, cx - fm.stringWidth(mark) / 2f, cy + fm.getAscent() * 0.36f);
            }
            slot++;
        }
        if(session.isCaught())
        {
            g2.setColor(new Color(127, 29, 29, 190));
            g2.fillRoundRect(350, 180, 520, 92, 22, 22);
            g2.setColor(new Color(254, 202, 202));
            g2.setFont(new Font(FONT_FAMILY, Font.BOLD, 30));
            String message = "被老师抓住了！游戏结束";
            int width = g2.getFontMetrics().stringWidth(message);
            g2.drawString(message, 610 - width / 2, 238);
        }
        if(session.isWon())
        {
            float alpha = Math.min(1f, (victoryFrame + 1) / 22f);
            g2.setColor(new Color(15, 23, 42, (int) (205 * alpha)));
            g2.fillRect(0, 36, 1124, 448);
            for(int i = 0; i < 70; i++)
            {
                int x = (i * 71 + 37) % 1124;
                int y = 42 + ((i * 43) + victoryFrame * (2 + i % 4)) % 430;
                Color[] colors = {new Color(250, 204, 21), new Color(244, 114, 182), new Color(56, 189, 248),
                        new Color(74, 222, 128), new Color(192, 132, 252)};
                g2.setColor(colors[i % colors.length]);
                g2.fillRect(x, y, 7, 7);
            }
            g2.setColor(new Color(15, 23, 42, 235));
            g2.fillRoundRect(310, 142, 520, 238, 28, 28);
            g2.setColor(new Color(250, 204, 21));
            g2.setStroke(new BasicStroke(3f));
            g2.drawRoundRect(310, 142, 520, 238, 28, 28);
            g2.setFont(new Font(FONT_FAMILY, Font.BOLD, 34));
            g2.setColor(new Color(254, 240, 138));
            String title = "任务完成！";
            g2.drawString(title, 570 - g2.getFontMetrics().stringWidth(title) / 2, 204);
            g2.setFont(new Font(FONT_FAMILY, Font.BOLD, 19));
            g2.setColor(new Color(248, 236, 207));
            String sub = "三台电脑全部拼装成功，老师的巡逻失败了！";
            g2.drawString(sub, 570 - g2.getFontMetrics().stringWidth(sub) / 2, 244);
            for(int i = 0; i < 3; i++)
            {
                int left = 394 + i * 125;
                g2.setColor(new Color(51, 65, 85));
                g2.fillRoundRect(left, 278, 98, 58, 10, 10);
                g2.setColor(new Color(125, 211, 252));
                g2.fillRoundRect(left + 8, 286, 82, 36, 6, 6);
                g2.setColor(new Color(226, 232, 240));
                g2.fillRoundRect(left + 36, 336, 26, 8, 4, 4);
                if(victoryFrame > 12 + i * 14)
                {
                    g2.setColor(new Color(34, 197, 94));
                    g2.fillOval(left + 69, 280, 22, 22);
                    g2.setColor(Color.WHITE);
                    g2.setFont(new Font(FONT_FAMILY, Font.BOLD, 14));
                    g2.drawString("✓", left + 74, 296);
                }
            }
        }
    }

    private static void drawBadge(Graphics2D g2, Badge badge, GameText text)
    {
        String label = text.directionName(badge.direction());
        if(!text.isChinese() && label.length() > 1)
        {
            label = label.substring(0, 1).toUpperCase();
        }
        int radius = text.isChinese() ? 11 : 9;
        g2.setColor(new Color(14, 116, 144));
        g2.fillOval((int) badge.center().x - radius, (int) badge.center().y - radius,
                radius * 2, radius * 2);
        g2.setColor(new Color(186, 230, 253));
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawOval((int) badge.center().x - radius, (int) badge.center().y - radius,
                radius * 2, radius * 2);
        Font font = new Font(FONT_FAMILY, Font.BOLD, text.isChinese() ? 11 : 9);
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(new Color(224, 242, 254));
        g2.drawString(label, (float) (badge.center().x - fm.stringWidth(label) / 2.0),
                (float) (badge.center().y + fm.getAscent() * 0.36));
    }
}
