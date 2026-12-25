package cn.edu.whut.sept.zuul;

/**
 * 单个游戏命令的处理函数。
 *
 * <p>{@link Game} 在启动时把每个合法命令词与一个处理器绑定。分派命令时只需
 * 按命令词查找并调用处理器，不再使用不断增长的 {@code if/else if} 链。
 * 新增命令时只需编写一个处理方法并在注册表中登记。</p>
 *
 * @since 2.0
 */
@FunctionalInterface
public interface CommandHandler
{
    /**
     * 执行一次命令处理。
     *
     * @param command 已通过解析器识别的命令对象
     * @return 若该命令要求结束游戏主循环则返回 {@code true}，否则返回 {@code false}
     */
    boolean execute(Command command);
}
