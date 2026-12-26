package cn.edu.whut.sept.zuul;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

/**
 * World of Zuul 的 Swing 图形用户界面主窗口。
 *
 * <p>窗口采用三部分布局：顶部为标题栏；左侧显示当前房间、可点击出口、房间内可拾取
 * 物件、背包物品与容量；右侧上方用 {@link MapPanel} 绘制校园地图，下方是活动记录、
 * 快捷操作按钮与命令输入框。所有交互最终调用 {@link GameSession#execute(String)}，
 * 因此图形界面与终端共用同一套 {@link Game} 规则，而不是重新实现游戏。</p>
 *
 * <p>方向、Take、Drop、Eat cookie 等按钮是否可用由当前状态决定；例如只在当前房间
 * 有出口时显示方向按钮，只在背包里有魔法饼干时启用 Eat cookie，没有历史时禁用 Back。</p>
 *
 * @since 2.1
 */
public final class ZuulFrame extends JFrame
{
    /** 序列化兼容版本号。 */
    private static final long serialVersionUID = 1L;

    /** 页面浅灰蓝背景。 */
    private static final Color PAGE_BACKGROUND = new Color(241, 245, 249);

    /** 顶部深海军蓝背景。 */
    private static final Color NAVY = new Color(15, 23, 42);

    /** 深色主文字。 */
    private static final Color INK = new Color(15, 23, 42);

    /** 次要说明文字色。 */
    private static final Color SLATE = new Color(71, 85, 105);

    /** 输入区和记录区浅色背景。 */
    private static final Color SURFACE = new Color(248, 250, 252);

    /** 边框色。 */
    private static final Color BORDER = new Color(203, 213, 225);

    /** 界面支持的四个移动方向，按显示顺序排列。 */
    private static final String[] DIRECTIONS = {"north", "east", "south", "west"};

    /** 中文界面的统一字体族；缺少该字体的系统由 Java 自动选择可用回退字体。 */
    private static final String UI_FONT = "Microsoft YaHei UI";

    /** 侧栏动态列表按钮的统一高度（像素），与 Nimbus 按钮首选高度一致。 */
    private static final int LIST_BUTTON_HEIGHT = 42;

    /** 侧栏动态列表按钮之间的垂直间距（像素）。 */
    private static final int LIST_BUTTON_GAP = 6;

    /** 本次程序运行是否已自动弹出新手指南；新游戏重建窗口时不再重复打扰。 */
    private static boolean startupHelpShown;

    /** 新玩家游戏帮助文本；由启动弹窗与“游戏帮助”按钮共用。 */
    private static final String HELP_TEXT = """
            【目标】在两位老师的主动追捕下活下来，拼出 3 台电脑！
            每台电脑需要：1 个电池 + 1 个主板 + 1 个显示器。三件同时在背包会自动合成，零件消失、成品电脑留下。拼到第 3 台立即获胜并播放彩带动画。

            【操作】点击方向按钮，或输入“前往 北/南/东/西”“回退”。每成功走一步（含回退），体力 -1，两位老师也各走一步，并且都主动朝你靠近一步（沿最短路径）；其他查看、拾取、丢弃、吃、使用、地图都不会让老师移动。
            “查看”看房间；“拾取 物品”拿东西；背包物品右侧有“吃/使用”和“丢弃”按钮，可一键操作；“物品”显示负重、体力与拼装进度；“地图”显示老师位置；“新游戏”重置；“退出”离开。

            【老师】每局随机两位（地图上红 A/B，左侧显示姓名与实时位置），出生点离你至少两步。你走进老师房间，或老师走进你的房间就会被抓；护盾可抵消一次捕捉。游戏结束按钮会停用，点“新游戏”再来。

            【体力 15 格与食堂】初始 15/15。每走一步 -1；体力为 0 不能走，先吃背包里的食物。普通食物都恢复 10 格（上限 15），满体力时不会浪费：
            · 雅苑食堂 三明治 0.3 kg
            · 韵苑食堂 热干面 0.4 kg
            · 恬苑食堂 排骨藕汤 0.6 kg
            三所食堂开局各 1 份；每累计成功走 5 步，被拿空的食堂补回 1 份，没拿不叠加。吃东西不触发老师。

            【背包最多 15 kg】基础 5.0 kg。每局在一栋教学楼随机刷新 1 个书包（0.8 kg）：背包里带着它时上限 +5 kg，丢掉会失去加成；丢后超重则不允许丢。魔法饼干吃掉后 +5 kg。两者都有时最多 15 kg，不能把所有东西都带走。

            【三台电脑的零件在哪里】
            · 电池（1.0 kg）×3：爱特楼、大创园、机电学院楼
            · 主板（0.5 kg）×3：爱特楼、大创园、机电学院楼
            · 显示器（2.0 kg）×3：博学主楼、北院第一教学楼、西院教学楼群
            成品每台 2.5 kg。原有的笔记本电脑只是纪念物，不算任务进度。

            【8 种随机魔法物品】每局从 43 地点中随机挑 8 个不同房间各放 1 件，均有重量，点击背包物品上的“使用”即可；护盾自动触发。
            · 传送门 1.5 kg：与两位老师最短路径都至少 2 格的随机房间；不耗体力/不计 5 步，但老师行动一轮。
            · 护盾 1.0 kg：自动抵消一次捕捉；玩家撞入取消移动，老师撞入则退回。
            · 暂停怀表 0.7 kg：下一次老师回合两人不动。
            · 调虎离山铃 1.1 kg：立即把两位老师移到离你至少 3 格的不同房间。
            · 寻物罗盘 0.5 kg：本局永久用青点标出剩余电池/主板/显示器。
            · 百宝零件盒 1.2 kg：随机开出一种你当前缺少的零件，立刻检查合成。
            · 回神香囊 0.4 kg：恢复满 15 格体力。
            · 轻身羽毛 0.3 kg：接下来 5 次普通移动不耗体力，但仍计步、刷新食堂和触发老师。

            【提示】老师每步都会更近，不要在同一区域兜圈；留一份备用食物，必要时使用传送门/护盾/暂停怀表脱身。祝你顺利拼出三台电脑！
            """;

    /** 与 Swing 组件交互的游戏会话。 */
    private transient GameSession session;

    /** 绘制当前房间高亮与通路的自定义地图。 */
    private final MapPanel mapPanel;

    /** 显示欢迎、命令回显与游戏结果的文本区域。 */
    private final JTextArea logArea;

    /** 以富文本强调当前房间位置的标签。 */
    private final JLabel locationLabel;

    /** 体力、护盾、电脑拼装进度与老师最近的动态状态。 */
    private final JLabel adventureLabel;

    /** 显示库存重量、上限与百分比的进度条。 */
    private final JProgressBar capacityBar;

    /** 动态重建的出口按钮面板。 */
    private final JPanel exitsPanel;

    /** 动态重建的房间物件按钮面板。 */
    private final JPanel roomItemsPanel;

    /** 动态重建的背包物件按钮面板。 */
    private final JPanel inventoryPanel;

    /** 可键入任意合法命令的输入框。 */
    private final JTextField commandField;

    /** 提交输入框命令的按钮。 */
    private final JButton sendButton;

    /** 返回上一房间的快捷按钮。 */
    private final JButton backButton;

    /** 吃魔法饼干的快捷按钮。 */
    private final JButton eatButton;

    /** 显示帮助的快捷按钮。 */
    private final JButton helpButton;

    /** 查看当前房间的快捷按钮。 */
    private final JButton lookButton;

    /** 列出库存的快捷按钮。 */
    private final JButton itemsButton;

    /** 结束本局的快捷按钮。 */
    private final JButton quitButton;

    /**
     * 创建并初始化主窗口，使用系统 EDT 调度；构造器只装配组件并显示初始欢迎内容。
     */
    public ZuulFrame()
    {
        super("World of Zuul · 武理三校区文字探索（可视化版）");
        Random random = new Random();
        CampusMap campus = new CampusMap(GameText.CHINESE, random);
        this.session = new GameSession(random, GameText.CHINESE, campus);

        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1340, 900));
        setSize(1540, 1000);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(PAGE_BACKGROUND);
        setContentPane(root);

        // 先创建需要被刷新方法访问的组件，再组装整体布局。
        mapPanel = new MapPanel(campus, session.getRooms(), session.getText());
        mapPanel.setSession(session);
        logArea = new JTextArea();
        locationLabel = new JLabel();
        adventureLabel = new JLabel();
        capacityBar = new JProgressBar(0, 1000);
        exitsPanel = new JPanel();
        roomItemsPanel = new JPanel();
        inventoryPanel = new JPanel();
        commandField = new JTextField();
        sendButton = createButton("执行", new Color(37, 99, 235), Color.WHITE, true);
        backButton = createButton("回退", new Color(224, 242, 254), new Color(3, 105, 161), false);
        eatButton = createButton("吃魔法饼干", new Color(254, 243, 199), new Color(146, 64, 14), false);
        helpButton = createButton("游戏帮助", new Color(237, 233, 254), new Color(91, 33, 182), true);
        helpButton.setToolTipText("打开新玩家游戏说明：目标、规则、体力、食堂、背包、电脑零件与八种魔法物品");
        lookButton = createButton("查看", new Color(219, 234, 254), new Color(29, 78, 216), false);
        itemsButton = createButton("物品", new Color(220, 252, 231), new Color(22, 101, 52), false);
        quitButton = createButton("退出", new Color(254, 226, 226), new Color(185, 28, 28), false);

        root.add(createHeader(), BorderLayout.NORTH);
        root.add(createSidebar(), BorderLayout.WEST);
        root.add(createMainArea(), BorderLayout.CENTER);
        greetAndRefresh();
        if(!startupHelpShown)
        {
            startupHelpShown = true;
            SwingUtilities.invokeLater(this::showHelpDialog);
        }
    }

    /**
     * 创建顶部深色标题栏，包含产品名、副标题和 Java Swing 标记。
     *
     * @return 已设置样式的标题栏面板
     */
    private JComponent createHeader()
    {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(NAVY);
        header.setBorder(new EmptyBorder(16, 26, 16, 26));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("WORLD OF ZUUL");
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel subtitle = new JLabel("武汉理工大学三校区 · 文字探索可视化版");
        subtitle.setFont(new Font(UI_FONT, Font.PLAIN, 14));
        subtitle.setForeground(new Color(148, 163, 184));
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        titles.add(title);
        titles.add(Box.createVerticalStrut(2));
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);

        JLabel badge = new JLabel("图形版");
        badge.setOpaque(true);
        badge.setBackground(new Color(37, 99, 235));
        badge.setForeground(Color.WHITE);
        badge.setFont(new Font(UI_FONT, Font.BOLD, 11));
        badge.setBorder(new EmptyBorder(6, 12, 6, 12));
        JPanel badgeHolder = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 12));
        badgeHolder.setOpaque(false);
        badgeHolder.add(badge);
        header.add(badgeHolder, BorderLayout.EAST);
        return header;
    }

    /**
     * 创建左侧可滚动控制栏：位置、出口、房间物件、背包与容量。
     *
     * @return 装配后的侧栏滚动面板
     */
    private JComponent createSidebar()
    {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(Color.WHITE);
        side.setBorder(new EmptyBorder(18, 18, 18, 18));
        // 显式给定首选宽度，使 JViewport 不会按较长按钮的文本宽把整个侧栏撑出可视区域。
        side.setPreferredSize(new Dimension(360, 725));

        side.add(sectionTitle("当前位置"));
        locationLabel.setFont(new Font(UI_FONT, Font.PLAIN, 17));
        locationLabel.setForeground(INK);
        locationLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(locationLabel);
        adventureLabel.setFont(new Font(UI_FONT, Font.BOLD, 13));
        adventureLabel.setForeground(new Color(30, 64, 175));
        adventureLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        adventureLabel.setBorder(new EmptyBorder(8, 0, 8, 0));
        side.add(adventureLabel);
        side.add(Box.createVerticalStrut(15));

        side.add(sectionTitle("可走出口"));
        exitsPanel.setOpaque(false);
        exitsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(exitsPanel);
        side.add(Box.createVerticalStrut(15));

        side.add(sectionTitle("房间里的物品"));
        roomItemsPanel.setLayout(new BoxLayout(roomItemsPanel, BoxLayout.Y_AXIS));
        roomItemsPanel.setOpaque(false);
        roomItemsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(roomItemsPanel);
        side.add(Box.createVerticalStrut(15));

        side.add(sectionTitle("你的背包"));
        inventoryPanel.setLayout(new BoxLayout(inventoryPanel, BoxLayout.Y_AXIS));
        inventoryPanel.setOpaque(false);
        inventoryPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(inventoryPanel);
        side.add(Box.createVerticalStrut(15));

        side.add(sectionTitle("负重"));
        capacityBar.setStringPainted(true);
        capacityBar.setFont(new Font(UI_FONT, Font.BOLD, 12));
        capacityBar.setForeground(new Color(245, 158, 11));
        capacityBar.setBackground(new Color(226, 232, 240));
        capacityBar.setBorderPainted(false);
        capacityBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        capacityBar.setPreferredSize(new Dimension(300, 28));
        capacityBar.setMinimumSize(new Dimension(120, 28));
        capacityBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        side.add(capacityBar);
        side.add(Box.createVerticalGlue());

        JScrollPane scroll = new JScrollPane(side);
        scroll.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER));
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.setPreferredSize(new Dimension(380, 0));
        return scroll;
    }

    /**
     * 创建右侧主区域：顶部地图、底部操作栏、活动记录和命令输入框。
     *
     * @return 主区域面板
     */
    private JComponent createMainArea()
    {
        JPanel main = new JPanel(new BorderLayout(0, 12));
        main.setOpaque(false);
        main.setBorder(new EmptyBorder(16, 16, 16, 18));

        main.add(mapPanel, BorderLayout.NORTH);

        JPanel interaction = new JPanel(new BorderLayout());
        interaction.setBackground(Color.WHITE);
        interaction.setBorder(BorderFactory.createLineBorder(BORDER, 1, true));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 9));
        toolbar.setOpaque(false);
        toolbar.setBorder(new MatteBorder(0, 0, 1, 0, new Color(226, 232, 240)));
        toolbar.add(lookButton);
        toolbar.add(backButton);
        toolbar.add(itemsButton);
        toolbar.add(eatButton);
        toolbar.add(helpButton);
        JButton newGameButton = createButton(
                "新游戏", new Color(226, 232, 240), INK, false);
        newGameButton.setToolTipText("开始新一局，魔法饼干会重新随机放置");
        newGameButton.addActionListener(event -> restartGame());
        toolbar.add(newGameButton);
        toolbar.add(quitButton);
        interaction.add(toolbar, BorderLayout.NORTH);

        logArea.setEditable(false);
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        logArea.setFont(new Font(UI_FONT, Font.PLAIN, 13));
        logArea.setForeground(INK);
        logArea.setBackground(SURFACE);
        logArea.setBorder(new EmptyBorder(12, 14, 12, 14));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createEmptyBorder());
        logScroll.getViewport().setBackground(SURFACE);
        logScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        interaction.add(logScroll, BorderLayout.CENTER);

        JPanel inputBar = new JPanel(new BorderLayout(8, 0));
        inputBar.setBackground(new Color(241, 245, 249));
        inputBar.setBorder(new EmptyBorder(9, 12, 9, 12));
        JLabel prompt = new JLabel("›");
        prompt.setFont(new Font("Segoe UI", Font.BOLD, 22));
        prompt.setForeground(new Color(37, 99, 235));
        inputBar.add(prompt, BorderLayout.WEST);
        commandField.setFont(new Font(UI_FONT, Font.PLAIN, 14));
        commandField.setToolTipText("可直接输入中文命令，例如：前往 东、拾取 地图、丢弃 全部、查看、物品");
        commandField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1, true),
                new EmptyBorder(7, 9, 7, 9)));
        commandField.addActionListener(event -> submitCommand(commandField.getText()));
        inputBar.add(commandField, BorderLayout.CENTER);
        sendButton.addActionListener(event -> submitCommand(commandField.getText()));
        inputBar.add(sendButton, BorderLayout.EAST);
        interaction.add(inputBar, BorderLayout.SOUTH);
        main.add(interaction, BorderLayout.CENTER);

        lookButton.addActionListener(event -> submitCommand("查看"));
        backButton.addActionListener(event -> submitCommand("回退"));
        itemsButton.addActionListener(event -> submitCommand("物品"));
        eatButton.addActionListener(event -> submitCommand("吃 魔法饼干"));
        helpButton.addActionListener(event -> showHelpDialog());
        quitButton.addActionListener(event -> submitCommand("退出"));
        return main;
    }

    /**
     * 创建统一风格的小型分组标题。
     *
     * @param text 标题文本
     * @return 样式化标签
     */
    private JLabel sectionTitle(String text)
    {
        JLabel label = new JLabel(text);
        label.setFont(new Font(UI_FONT, Font.BOLD, 12));
        label.setForeground(new Color(100, 116, 139));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setBorder(new EmptyBorder(0, 0, 7, 0));
        return label;
    }

    /**
     * 创建一个扁平色块风格的按钮并设置字体、光标与内边距。
     *
     * @param text 按钮文字
     * @param background 背景色
     * @param foreground 文字色
     * @param emphasized 是否使用加粗字体
     * @return 设置完成的可点击按钮
     */
    private JButton createButton(String text, Color background, Color foreground, boolean emphasized)
    {
        JButton button = new JButton(text);
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFont(new Font(UI_FONT, emphasized ? Font.BOLD : Font.PLAIN, 13));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setMargin(new Insets(6, 11, 6, 11));
        return button;
    }

    /**
     * 打开可滚动的新玩家游戏帮助。启动时自动展示一次，之后随时可用工具栏“游戏帮助”打开。
     */
    private void showHelpDialog()
    {
        JTextArea guide = new JTextArea(HELP_TEXT);
        guide.setEditable(false);
        guide.setLineWrap(true);
        guide.setWrapStyleWord(true);
        guide.setFont(new Font(UI_FONT, Font.PLAIN, 14));
        guide.setForeground(INK);
        guide.setBackground(SURFACE);
        guide.setCaretPosition(0);
        guide.setBorder(new EmptyBorder(12, 14, 12, 14));
        JScrollPane scroll = new JScrollPane(guide);
        scroll.setPreferredSize(new Dimension(780, 620));
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));
        JOptionPane.showMessageDialog(this, scroll, "新玩家游戏帮助 · 三校区大逃亡", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * 输出初始欢迎语、房间描述并同步界面状态。
     */
    private void greetAndRefresh()
    {
        logArea.setText("");
        appendLog("欢迎来到 World of Zuul · 武汉理工大学三校区文字探索！\n"
                + "上方是南湖、鉴湖、马房山 43 个真实地标的可视化地图，金色为当前地点。\n"
                + "已打开《游戏帮助》：请先阅读目标与规则；之后随时可点工具栏的“游戏帮助”。\n"
                + "点击方向按钮或输入“前往 北”“查看”“地图”“物品”等中文命令探索；背包里的食物/魔法物品可直接点“吃/使用”。\n");
        appendLog(session.execute("查看"));
        refreshUi();
    }

    /**
     * 提交一条用户命令，把回显和结果写入活动记录，然后刷新全部可视状态。
     *
     * @param rawCommand 用户从快捷按钮、物件按钮或输入框提交的命令文本
     */
    private void submitCommand(String rawCommand)
    {
        if(session.isFinished())
        {
            return;
        }
        if(rawCommand == null || rawCommand.trim().isEmpty())
        {
            return;
        }
        String command = rawCommand.trim();
        String result = session.execute(command);
        if(logArea.getDocument().getLength() > 0)
        {
            appendLog("\n");
        }
        appendLog("› " + command + "\n" + result);
        commandField.setText("");
        refreshUi();
    }

    /**
     * 将文字追加到活动记录并滚动到末尾。
     *
     * @param text 要追加的文本
     */
    private void appendLog(String text)
    {
        logArea.append(text);
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    /**
     * 根据游戏会话当前状态更新位置、地图、方向、物件、背包、容量与按钮可用性。
     */
    private void refreshUi()
    {
        Player player = session.getPlayer();
        Room currentRoom = player.getCurrentRoom();
        boolean active = !session.isFinished() && !session.isWon() && !session.isCaught();

        locationLabel.setText("<html><div style='width:290px'>你位于<b>"
                + escapeHtml(currentRoom.getShortDescription()) + "</b>。</div></html>");
        if(session.getCampusMap() != null)
        {
            Player adventurePlayer = session.getPlayer();
            String status = String.format("体力 %.0f/15  电脑 %d/3  护盾 %d  步数 %d · %s",
                    adventurePlayer.getStamina(), adventurePlayer.getComputersBuilt(),
                    adventurePlayer.getShieldCount(), session.getStepsTaken(),
                    session.isWon() ? "已获胜" : (session.isCaught() ? "被老师抓住" : "进行中"));
            if(adventurePlayer.getFeatherMoves() > 0)
            {
                status += "  轻身×" + adventurePlayer.getFeatherMoves();
            }
            if(session.isCompassActive())
            {
                status += "  罗盘✓";
            }
            adventureLabel.setText("<html><div style='width:290px'>" + escapeHtml(status) + "<br>老师："
                    + escapeHtml(session.getTeachers().get(0).getName()) + " @ "
                    + escapeHtml(session.getTeachers().get(0).getCurrentRoom().getShortDescription())
                    + "<br>　　　" + escapeHtml(session.getTeachers().get(1).getName()) + " @ "
                    + escapeHtml(session.getTeachers().get(1).getCurrentRoom().getShortDescription())
                    + "</div></html>");
        }
        mapPanel.setCurrentRoom(currentRoom);
        refreshExits(currentRoom, active);
        refreshRoomItems(currentRoom, active);
        refreshInventory(player, active);
        refreshCapacity(player);

        backButton.setEnabled(active && player.canGoBack());
        eatButton.setEnabled(active
                && player.findItem(session.getText().magicCookieName()).isPresent());
        itemsButton.setEnabled(active);
        lookButton.setEnabled(active);
        helpButton.setEnabled(true);
        quitButton.setEnabled(active);
        sendButton.setEnabled(active);
        commandField.setEnabled(active);
    }

    /**
     * 按当前房间出口重建方向按钮并计算面板高度。
     *
     * @param room 当前房间
     * @param active 本局是否仍在进行
     */
    private void refreshExits(Room room, boolean active)
    {
        exitsPanel.removeAll();
        exitsPanel.setLayout(new BoxLayout(exitsPanel, BoxLayout.Y_AXIS));
        if(!active)
        {
            exitsPanel.add(mutedLabel("本局已结束，请开始新游戏。"));
            exitsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
            exitsPanel.setPreferredSize(new Dimension(300, 30));
            exitsPanel.revalidate();
            exitsPanel.repaint();
            return;
        }
        java.util.ArrayList<String> directions = new java.util.ArrayList<>();
        for(String direction : DIRECTIONS)
        {
            if(room.getExit(direction) != null)
            {
                directions.add(direction);
            }
        }
        int count = 0;
        for(String direction : directions)
        {
            Room target = room.getExit(direction);
            String directionName = session.getText().directionName(direction);
            String label = "向" + directionName + "走  →";
            JButton directionButton = createButton(label, NAVY, Color.WHITE, false);
            directionButton.setAlignmentX(Component.LEFT_ALIGNMENT);
            directionButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, LIST_BUTTON_HEIGHT));
            directionButton.setToolTipText("向" + directionName + "走，前往" + target.getShortDescription());
            directionButton.addActionListener(event -> submitCommand("前往 " + directionName));
            exitsPanel.add(directionButton);
            if(++count < directions.size())
            {
                exitsPanel.add(Box.createVerticalStrut(LIST_BUTTON_GAP));
            }
        }
        int height = Math.max(1, directions.size()) * LIST_BUTTON_HEIGHT
                + Math.max(0, directions.size() - 1) * LIST_BUTTON_GAP;
        exitsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        exitsPanel.setPreferredSize(new Dimension(300, height));
        exitsPanel.revalidate();
        exitsPanel.repaint();
    }

    /**
     * 按当前房间物件重建 Take 按钮；工具提示给出物件完整描述。
     *
     * @param room 当前房间
     * @param active 本局是否仍在进行
     */
    private void refreshRoomItems(Room room, boolean active)
    {
        roomItemsPanel.removeAll();
        if(!active || room.getItems().isEmpty())
        {
            roomItemsPanel.add(mutedLabel(active ? "这里没有可拾取的物品。" : "本局已结束。"));
            roomItemsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
            roomItemsPanel.setPreferredSize(new Dimension(300, 24));
        }
        else
        {
            List<Item> roomItems = room.getItems();
            for(int index = 0; index < roomItems.size(); index++)
            {
                Item item = roomItems.get(index);
                JButton take = createButton("拾取 " + item.getName() + "   ·   "
                        + formatKg(item.getWeight()), new Color(254, 243, 199),
                        new Color(120, 53, 15), false);
                take.setHorizontalAlignment(SwingConstants.LEFT);
                take.setAlignmentX(Component.LEFT_ALIGNMENT);
                take.setMaximumSize(new Dimension(Integer.MAX_VALUE, LIST_BUTTON_HEIGHT));
                take.setToolTipText(item.getDescription());
                String name = item.getName();
                take.addActionListener(event -> submitCommand("拾取 " + name));
                roomItemsPanel.add(take);
                if(index < roomItems.size() - 1)
                {
                    roomItemsPanel.add(Box.createVerticalStrut(LIST_BUTTON_GAP));
                }
            }
            int height = roomItems.size() * LIST_BUTTON_HEIGHT
                    + (roomItems.size() - 1) * LIST_BUTTON_GAP;
            roomItemsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
            roomItemsPanel.setPreferredSize(new Dimension(300, height));
        }
        roomItemsPanel.revalidate();
        roomItemsPanel.repaint();
    }

    /**
     * 按背包内容重建 Drop 按钮与 Drop all 按钮。
     *
     * @param player 当前玩家
     * @param active 本局是否仍在进行
     */
    private void refreshInventory(Player player, boolean active)
    {
        inventoryPanel.removeAll();
        List<Item> inventory = player.getInventory();
        if(!active)
        {
            inventoryPanel.add(mutedLabel("本局已结束。"));
            inventoryPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
            inventoryPanel.setPreferredSize(new Dimension(300, 24));
        }
        else if(inventory.isEmpty())
        {
            inventoryPanel.add(mutedLabel("你的背包是空的。"));
            inventoryPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
            inventoryPanel.setPreferredSize(new Dimension(300, 24));
        }
        else
        {
            for(int index = 0; index < inventory.size(); index++)
            {
                Item item = inventory.get(index);
                JPanel card = new JPanel(new BorderLayout(4, 0));
                card.setBackground(Color.WHITE);
                card.setOpaque(true);
                card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),
                        new EmptyBorder(3, 7, 3, 3)));
                card.setAlignmentX(Component.LEFT_ALIGNMENT);
                card.setMaximumSize(new Dimension(Integer.MAX_VALUE, LIST_BUTTON_HEIGHT));
                card.setPreferredSize(new Dimension(300, LIST_BUTTON_HEIGHT));
                JLabel title = new JLabel(item.getName() + " · " + formatKg(item.getWeight()));
                title.setForeground(INK);
                title.setFont(new Font(UI_FONT, Font.BOLD, 12));
                title.setToolTipText(item.getDescription());
                card.add(title, BorderLayout.CENTER);

                String name = item.getName();
                boolean directUse = isDirectItemAction(item);
                JButton use = createButton(itemActionLabel(item), new Color(220, 252, 231),
                        new Color(22, 101, 52), true);
                use.setMargin(new Insets(2, 8, 2, 8));
                use.setEnabled(active && directUse);
                use.setToolTipText(directUse
                        ? (item.getKind() == Item.Kind.FOOD || item.getKind() == Item.Kind.COOKIE
                        ? "一键吃下" + name : "一键使用" + name)
                        : (item.getKind() == Item.Kind.SHIELD ? "护盾会自动触发，无需手动使用"
                        : "该物品自动生效或不是主动使用物品"));
                if(directUse)
                {
                    String actionCommand = itemActionCommand(item);
                    use.addActionListener(event -> submitCommand(actionCommand));
                }
                JButton drop = createButton("丢弃", new Color(226, 232, 240),
                        INK, false);
                drop.setMargin(new Insets(2, 8, 2, 8));
                drop.setEnabled(active);
                drop.setToolTipText("丢弃 " + name + "（" + formatKg(item.getWeight()) + "）");
                drop.addActionListener(event -> submitCommand("丢弃 " + name));
                JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 3, 2));
                buttons.setOpaque(false);
                buttons.add(use);
                buttons.add(drop);
                card.add(buttons, BorderLayout.EAST);
                inventoryPanel.add(card);
                inventoryPanel.add(Box.createVerticalStrut(LIST_BUTTON_GAP));
            }
            JButton dropAll = createButton("全部丢弃", new Color(254, 226, 226),
                    new Color(153, 27, 27), false);
            dropAll.setAlignmentX(Component.LEFT_ALIGNMENT);
            dropAll.setMaximumSize(new Dimension(Integer.MAX_VALUE, LIST_BUTTON_HEIGHT));
            dropAll.addActionListener(event -> submitCommand("丢弃 全部"));
            inventoryPanel.add(dropAll);
            int height = (inventory.size() + 1) * LIST_BUTTON_HEIGHT
                    + inventory.size() * LIST_BUTTON_GAP;
            inventoryPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
            inventoryPanel.setPreferredSize(new Dimension(300, height));
        }
        inventoryPanel.revalidate();
        inventoryPanel.repaint();
    }

    /**
     * 判断背包物品是否可以直接通过单个按钮吃/使用。
     *
     * @param item 背包物件
     * @return 普通食物、魔法饼干或主动魔法物品返回 true
     */
    private boolean isDirectItemAction(Item item)
    {
        return switch(item.getKind())
        {
            case FOOD, COOKIE, PORTAL, WATCH, LURE_BELL, COMPASS, PARTS_BOX, TONIC, FEATHER -> true;
            default -> false;
        };
    }

    /**
     * 返回物品卡片上按钮的文字。
     *
     * @param item 背包物件
     * @return 食物为“吃”，其余为“使用”
     */
    private String itemActionLabel(Item item)
    {
        return item.getKind() == Item.Kind.FOOD || item.getKind() == Item.Kind.COOKIE ? "吃" : "使用";
    }

    /**
     * 返回一键操作提交给 GameSession 的命令。
     *
     * @param item 背包物件
     * @return 吃/使用命令
     */
    private String itemActionCommand(Item item)
    {
        return (item.getKind() == Item.Kind.FOOD || item.getKind() == Item.Kind.COOKIE ? "吃 " : "使用 ")
                + item.getName();
    }

    /**
     * 更新容量进度条、数值格式及负载较高时的颜色。
     *
     * @param player 当前玩家
     */
    private void refreshCapacity(Player player)
    {
        double weight = player.getInventoryWeight();
        double capacity = player.getCarryingCapacity();
        double ratio = capacity <= 0.0 ? 0.0 : weight / capacity;
        int value = (int) Math.round(Math.min(1.0, ratio) * 1000.0);
        capacityBar.setValue(value);
        capacityBar.setString(String.format(Locale.ROOT, "%.1f / %.1f kg（%.0f%%）",
                weight, capacity, ratio * 100.0));
        capacityBar.setForeground(ratio >= 0.85 ? new Color(220, 38, 38) : new Color(180, 83, 9));
    }

    /**
     * 创建次要灰色说明标签。
     *
     * @param text 提示文本
     * @return 左侧对齐的标签
     */
    private JLabel mutedLabel(String text)
    {
        JLabel label = new JLabel(text);
        label.setFont(new Font(UI_FONT, Font.PLAIN, 13));
        label.setForeground(new Color(100, 116, 139));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    /**
     * 将千克重量格式化为一位小数。
     *
     * @param weight 重量值
     * @return 形如 {@code 0.5 kg} 的字符串
     */
    private String formatKg(double weight)
    {
        return String.format(Locale.ROOT, "%.1f kg", weight);
    }

    /**
     * 转义嵌入 HTML 标签的房间描述中的特殊字符。
     *
     * @param text 原始文本
     * @return 可放进 HTML 的文本
     */
    private String escapeHtml(String text)
    {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    /**
     * 复用会话控制器中的命令执行逻辑开始一局新游戏，打开新的独立窗口并关闭当前窗口。
     */
    private void restartGame()
    {
        ZuulFrame fresh = new ZuulFrame();
        fresh.setVisible(true);
        dispose();
    }
}
