package cn.edu.whut.sept.zuul;

import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Enumeration;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;

/**
 * World of Zuul 经典五房间中文图形界面的显式启动入口。
 *
 * <p>在 Swing 事件调度线程中设置 Nimbus 外观并创建简体中文的 {@link ZuulFrame}。
 * 自 4.0 起，可执行 jar 默认从 {@link Main} 启动扩展后的三校区文字游戏；
 * 本类保留为原五房间教学规则的中文卡片式图形演示，可用 classpath 方式显式运行。</p>
 *
 * @since 2.1
 */
public final class GuiMain
{
    /**
     * 禁止实例化入口工具类。
     */
    private GuiMain()
    {
        // 入口类只通过静态 main 方法使用。
    }

    /**
     * 程序入口：启用 Nimbus 外观并显示主窗口。
     *
     * @param args 命令行参数，本程序不使用
     */
    public static void main(String[] args)
    {
        if(GraphicsEnvironment.isHeadless())
        {
            System.err.println("World of Zuul 图形界面需要桌面环境，无法在无窗口模式下启动。");
            return;
        }
        SwingUtilities.invokeLater(() -> {
            installLookAndFeel();
            new ZuulFrame().setVisible(true);
        });
    }

    /**
     * 选择 Nimbus 外观，并把可用 Swing 字体的默认字号统一为适合 Windows 桌面的 13 磅。
     * 若当前运行时缺少 Nimbus，则保留平台默认外观；界面仍可正常启动。
     */
    private static void installLookAndFeel()
    {
        try
        {
            for(UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels())
            {
                if("Nimbus".equals(info.getName()))
                {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        }
        catch(ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ignored)
        {
            // 无法切换外观时保留运行时默认值，确保功能可用性不受影响。
        }

        Font baseFont = new Font("Microsoft YaHei UI", Font.PLAIN, 13);
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while(keys.hasMoreElements())
        {
            Object key = keys.nextElement();
            Object value = UIManager.get(key);
            if(value instanceof FontUIResource)
            {
                UIManager.put(key, new FontUIResource(baseFont));
            }
        }
    }
}
