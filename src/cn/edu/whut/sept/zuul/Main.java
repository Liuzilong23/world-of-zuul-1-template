package cn.edu.whut.sept.zuul;

/**
 * World of Zuul 的启动入口。
 *
 * <p>程序只负责创建一个默认配置的 {@link Game} 对象并启动游戏主循环。</p>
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
     * @param args 命令行参数，本程序不使用
     */
    public static void main(String[] args) {
        // 创建默认游戏实例后立即进入读取命令的主循环。
        Game game = new Game();
        game.play();
    }
}
