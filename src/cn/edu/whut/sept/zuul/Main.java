package cn.edu.whut.sept.zuul;

import java.util.Random;
import java.util.Scanner;

/**
 * World of Zuul 三校区文字探索版的启动入口。
 *
 * <p>默认创建中文三校区 {@link Game} 并启动交互主循环；传入 {@code --english} 可启动
 * 英文三校区界面。可执行 jar 默认改为从 {@link GuiMain} 启动同一三校区世界的可视化版，
 * 本入口可用 {@code java -cp target/classes ...Main} 显式运行纯文字模式。</p>
 *
 * @author Michael Kölling and David J. Barnes
 * @version 1.0
 */
public class Main {

    /**
     * 禁止创建入口类实例；程序只通过静态入口启动。
     */
    private Main() {
        // 工具类不需要实例状态。
    }

    /**
     * 程序入口：创建游戏并开始交互。
     *
     * @param args 传入 {@code --english} 时使用英文，其余情况使用中文
     */
    public static void main(String[] args) {
        Game game;
        if(args != null && args.length > 0 && "--english".equalsIgnoreCase(args[0]))
        {
            game = new Game(new Scanner(System.in), System.out, new Random(),
                    GameText.ENGLISH, new CampusMap(GameText.ENGLISH, new Random()));
        }
        else
        {
            game = new Game();
        }
        game.play();
    }
}
