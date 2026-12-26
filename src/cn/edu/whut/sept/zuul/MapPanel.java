package cn.edu.whut.sept.zuul;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import javax.swing.JPanel;

/**
 * 以节点和连线绘制校园地图的 Swing 自定义组件。
 *
 * <p>五个房间按固定相对坐标排布：当前房间以金黄色高亮，从当前房间可直接
 * 到达的出口连线与方向标签使用亮蓝色，其余已知通路使用灰蓝色。组件只读取
 * {@link Room} 的出口与描述，不改变任何游戏状态；点击移动仍由
 * {@link ZuulFrame} 中的方向按钮提交与终端版本相同的 go 命令。</p>
 *
 * @since 2.1
 */
public final class MapPanel extends JPanel
{
    /** 序列化兼容版本号。 */
    private static final long serialVersionUID = 1L;

    /** 地图深色背景渐变起点。 */
    private static final Color BACKGROUND_START = new Color(15, 23, 42);

    /** 地图深色背景渐变终点。 */
    private static final Color BACKGROUND_END = new Color(30, 41, 59);

    /** 普通房间节点的填充色。 */
    private static final Color NODE_FILL = new Color(30, 41, 59);

    /** 普通房间节点的边框色。 */
    private static final Color NODE_BORDER = new Color(71, 85, 105);

    /** 当前所在房间节点的填充色。 */
    private static final Color CURRENT_FILL = new Color(250, 204, 21);

    /** 当前所在房间节点的文字色。 */
    private static final Color CURRENT_TEXT = new Color(15, 23, 42);

    /** 普通节点与次要说明的文字色。 */
    private static final Color MUTED_TEXT = new Color(148, 163, 184);

    /** 高亮出口连线和方向标签的颜色。 */
    private static final Color ACTIVE_CONNECTION = new Color(56, 189, 248);

    /** 非当前出口连线的颜色。 */
    private static final Color IDLE_CONNECTION = new Color(71, 85, 105);

    /** 创建地图时按顺序保存的房间列表。 */
    private final transient List<Room> rooms;

    /** 地图标题、房间标签和方向名称使用的语言。 */
    private final transient GameText text;

    /** 三校区地图；为 null 时绘制原五房间教学地图。 */
    private final transient CampusMap campus;

    /** 每个房间节点中心相对于面板的归一化坐标。 */
    private final transient Map<Room, Point2D.Double> positions;

    /** 需要高亮显示的当前房间。 */
    private transient Room currentRoom;

    /** 三校区会话；用于显示老师位置、罗盘与胜负动画。 */
    private transient GameSession session;
    /** 胜利动画帧；由 Swing Timer 推进。 */
    private transient int victoryFrame;
    /** 胜利动画计时器。 */
    private transient javax.swing.Timer victoryTimer;

    /**
     * 根据游戏创建的房间列表构建地图。
     *
     * @param rooms 顺序为 outside、theater、pub、lab、office 的房间列表
     * @throws NullPointerException 当房间列表为 {@code null} 时抛出
     */
    public MapPanel(List<Room> rooms)
    {
        this(rooms, GameText.CHINESE);
    }

    /**
     * 根据房间列表和语言资源构建地图。
     *
     * @param rooms 按游戏创建顺序排列的 5 个房间
     * @param text 地图标签和方向名称使用的语言，不能为 {@code null}
     * @throws NullPointerException 当参数为 {@code null} 时抛出
     */
    public MapPanel(List<Room> rooms, GameText text)
    {
        this.campus = null;
        this.rooms = List.copyOf(Objects.requireNonNull(rooms, "rooms must not be null"));
        this.text = Objects.requireNonNull(text, "text must not be null");
        this.positions = new HashMap<>();
        double[][] layout = {
                {0.50, 0.52},
                {0.79, 0.29},
                {0.18, 0.31},
                {0.43, 0.83},
                {0.81, 0.83}
        };
        for(int i = 0; i < this.rooms.size() && i < layout.length; i++)
        {
            positions.put(this.rooms.get(i), new Point2D.Double(layout[i][0], layout[i][1]));
        }
        setBackground(BACKGROUND_START);
        setPreferredSize(new Dimension(760, 310));
        setMinimumSize(new Dimension(520, 260));
        setOpaque(true);
        getAccessibleContext().setAccessibleName("校园地图");
        getAccessibleContext().setAccessibleDescription(
                "五个校园房间的示意图，当前所在房间与可走出口以高亮显示。");
    }

    /**
     * 使用三校区地图创建可展示43地标的校园示意图。
     *
     * @param campus 三校区地图，不能为 {@code null}
     * @param rooms 全部房间，必须与地图一致
     * @param text 地图标签与方向名称使用的语言，不能为 {@code null}
     * @throws NullPointerException 当参数为 {@code null} 时抛出
     */
    public MapPanel(CampusMap campus, List<Room> rooms, GameText text)
    {
        this.campus = Objects.requireNonNull(campus, "campus must not be null");
        this.rooms = List.copyOf(Objects.requireNonNull(rooms, "rooms must not be null"));
        this.text = Objects.requireNonNull(text, "text must not be null");
        this.positions = new HashMap<>();
        setBackground(BACKGROUND_START);
        setPreferredSize(new Dimension(1000, 468));
        setMinimumSize(new Dimension(900, 420));
        setOpaque(true);
        getAccessibleContext().setAccessibleName("武汉理工大学三校区可视化地图");
        getAccessibleContext().setAccessibleDescription(
                "包含南湖校区南院、鉴湖校区、马房山校区西院、两院连廊、东院的43个地点示意图。金色节点为当前地点，亮蓝色线为可走出口。");
    }

    /**
     * 设置需要高亮显示的当前房间并触发重绘。
     *
     * @param room 当前房间，可以为 {@code null}（仅用于尚未初始化时）
     */
    public void setCurrentRoom(Room room)
    {
        currentRoom = room;
        repaint();
    }

    /**
     * 绑定实时游戏会话，使地图读取两位老师的位置和胜负状态。
     *
     * @param session 三校区图形会话
     */
    public void setSession(GameSession session)
    {
        this.session = session;
    }

    /**
     * 返回当前高亮的房间。
     *
     * @return 当前房间；尚未设置时为 {@code null}
     */
    public Room getCurrentRoom()
    {
        return currentRoom;
    }

    /**
     * 绘制渐变背景、全部房间、通路连线、当前可走方向标签和当前房间高亮。
     *
     * @param graphics Swing 传入的绘图上下文
     */
    @Override
    protected void paintComponent(Graphics graphics)
    {
        super.paintComponent(graphics);
        Graphics2D g2 = (Graphics2D) graphics.create();
        try
        {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();
            if(campus != null)
            {
                if(session != null && session.isWon() && victoryTimer == null)
                {
                    victoryTimer = new javax.swing.Timer(35, event -> {
                        victoryFrame++;
                        if(victoryFrame > 150)
                        {
                            ((javax.swing.Timer) event.getSource()).stop();
                        }
                        repaint();
                    });
                    victoryTimer.start();
                }
                CampusMapPainter.paint(g2, width, height, campus, currentRoom, text, session, victoryFrame);
                return;
            }
            g2.setPaint(new GradientPaint(0, 0, BACKGROUND_START, width, height, BACKGROUND_END));
            g2.fillRect(0, 0, width, height);

            drawHeading(g2);
            Map<Room, RoundRectangle2D.Double> boxes = createBoxes(width, height);
            drawConnections(g2, boxes);
            for(Room room : rooms)
            {
                RoundRectangle2D.Double box = boxes.get(room);
                if(box != null)
                {
                    drawRoom(g2, room, box);
                }
            }
        }
        finally
        {
            g2.dispose();
        }
    }

    /**
     * 在面板左上角绘制小号地图标题。
     *
     * @param g2 已开启抗锯齿的绘图上下文
     */
    private void drawHeading(Graphics2D g2)
    {
        g2.setFont(new Font("Microsoft YaHei UI", Font.BOLD, 12));
        g2.setColor(MUTED_TEXT);
        g2.drawString(text.mapHeading(), 22, 25);
    }

    /**
     * 根据归一化中心坐标计算每个房间节点的矩形区域。
     *
     * @param width 面板宽度
     * @param height 面板高度
     * @return 房间到节点矩形的映射
     */
    private Map<Room, RoundRectangle2D.Double> createBoxes(int width, int height)
    {
        Map<Room, RoundRectangle2D.Double> boxes = new HashMap<>();
        double boxWidth = Math.max(112.0, Math.min(168.0, width * 0.19));
        double boxHeight = 54.0;
        for(Room room : rooms)
        {
            Point2D.Double position = positions.get(room);
            if(position == null)
            {
                continue;
            }
            double centerX = width * position.x;
            double centerY = 28.0 + (height - 48.0) * position.y;
            boxes.put(room, new RoundRectangle2D.Double(
                    centerX - boxWidth / 2.0, centerY - boxHeight / 2.0,
                    boxWidth, boxHeight, 18.0, 18.0));
        }
        return boxes;
    }

    /**
     * 绘制房间之间的无向通路连线；当前房间的出边高亮并标出方向。
     *
     * @param g2 绘图上下文
     * @param boxes 房间节点矩形映射
     */
    private void drawConnections(Graphics2D g2, Map<Room, RoundRectangle2D.Double> boxes)
    {
        for(int i = 0; i < rooms.size(); i++)
        {
            Room room = rooms.get(i);
            RoundRectangle2D.Double from = boxes.get(room);
            if(from == null)
            {
                continue;
            }
            Point2D.Double start = centerOf(from);
            for(String direction : room.getExitDirections())
            {
                Room target = room.getExit(direction);
                if(target == null || !positions.containsKey(target))
                {
                    continue;
                }
                boolean outgoing = room == currentRoom;
                boolean incoming = target == currentRoom;
                // 当前房间的出边用高亮方式绘制；非当前边只绘制一次无向连线。
                if(!outgoing && (incoming || i > rooms.indexOf(target)))
                {
                    continue;
                }
                RoundRectangle2D.Double to = boxes.get(target);
                Point2D.Double end = centerOf(to);
                g2.setColor(outgoing ? ACTIVE_CONNECTION : IDLE_CONNECTION);
                g2.setStroke(new BasicStroke(outgoing ? 3.0f : 2.0f,
                        BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new Line2D.Double(start, end));
                if(outgoing)
                {
                    drawDirectionLabel(g2, direction, start, end);
                }
            }
        }
    }

    /**
     * 在当前房间出口连线的中点绘制方向小标签。
     *
     * @param g2 绘图上下文
     * @param direction 出口方向单词
     * @param start 起点中心
     * @param end 终点中心
     */
    private void drawDirectionLabel(Graphics2D g2, String direction,
                                    Point2D.Double start, Point2D.Double end)
    {
        String label = text.directionName(direction);
        g2.setFont(new Font("Microsoft YaHei UI", Font.BOLD, 11));
        FontMetrics metrics = g2.getFontMetrics();
        int textWidth = metrics.stringWidth(label);
        double midX = (start.x + end.x) / 2.0;
        double midY = (start.y + end.y) / 2.0;
        int pillWidth = textWidth + 16;
        int pillHeight = 20;
        RoundRectangle2D.Double pill = new RoundRectangle2D.Double(
                midX - pillWidth / 2.0, midY - pillHeight / 2.0, pillWidth, pillHeight, 12.0, 12.0);
        g2.setColor(new Color(14, 116, 144));
        g2.fill(pill);
        g2.setColor(new Color(224, 242, 254));
        g2.drawString(label, (float) (midX - textWidth / 2.0),
                (float) (midY - metrics.getHeight() / 2.0 + metrics.getAscent()));
    }

    /**
     * 绘制一个房间节点；当前房间采用强调色并附加位置说明。
     *
     * @param g2 绘图上下文
     * @param room 要绘制的房间
     * @param box 节点矩形
     */
    private void drawRoom(Graphics2D g2, Room room, RoundRectangle2D.Double box)
    {
        boolean active = room == currentRoom;
        RoundRectangle2D.Double shadow = new RoundRectangle2D.Double(
                box.x + 3.0, box.y + 4.0, box.width, box.height, 18.0, 18.0);
        g2.setColor(new Color(0, 0, 0, active ? 85 : 55));
        g2.fill(shadow);
        g2.setColor(active ? CURRENT_FILL : NODE_FILL);
        g2.fill(box);
        g2.setColor(active ? new Color(254, 240, 138) : NODE_BORDER);
        g2.setStroke(new BasicStroke(active ? 2.4f : 1.4f));
        g2.draw(box);

        String label = roomLabel(room);
        Font titleFont = new Font("Microsoft YaHei UI", Font.BOLD, active ? 15 : 13);
        g2.setFont(titleFont);
        FontMetrics titleMetrics = g2.getFontMetrics();
        float textX = (float) (box.getCenterX() - titleMetrics.stringWidth(label) / 2.0);
        float titleY;
        if(active)
        {
            titleY = (float) (box.getCenterY() - 2.0);
        }
        else
        {
            titleY = (float) (box.getCenterY() + titleMetrics.getAscent() * 0.35);
        }
        g2.setColor(active ? CURRENT_TEXT : new Color(226, 232, 240));
        g2.drawString(label, textX, titleY);
        if(active)
        {
            String subtitle = text.youAreHere();
            g2.setFont(new Font("Microsoft YaHei UI", Font.BOLD, 9));
            FontMetrics subMetrics = g2.getFontMetrics();
            g2.setColor(new Color(113, 63, 18));
            g2.drawString(subtitle,
                    (float) (box.getCenterX() - subMetrics.stringWidth(subtitle) / 2.0),
                    (float) (box.getCenterY() + 12.0));
        }
    }

    /**
     * 计算节点矩形的中心点。
     *
     * @param rectangle 节点矩形
     * @return 中心坐标
     */
    private Point2D.Double centerOf(RoundRectangle2D.Double rectangle)
    {
        return new Point2D.Double(rectangle.getCenterX(), rectangle.getCenterY());
    }

    /**
     * 按房间在创建顺序中的索引取得地图标签，使本地化文本与固定地图布局解耦。
     *
     * @param room 要标注的房间
     * @return 当前语言的简短显示名称
     */
    private String roomLabel(Room room)
    {
        return text.mapLabel(rooms.indexOf(room));
    }
}
