package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Random;
import java.util.Scanner;

import org.junit.jupiter.api.Test;

/**
 * 通过真实命令处理流程验证 {@link Game} 的集成测试。
 *
 * <p>测试注入脚本化输入、内存输出流和固定随机源，不访问控制台、不依赖网络。</p>
 */
class GameTest
{
    /** 捕获游戏输出的内存字节流。 */
    private ByteArrayOutputStream bytes;

    /** 写入内存字节流的输出流。 */
    private PrintStream output;

    /**
     * 创建使用指定脚本和随机源的测试游戏，并重置输出捕获器。
     *
     * @param script 将被 Scanner 逐行读取的用户输入脚本
     * @param random 控制魔法饼干初始房间的随机源
     * @return 可执行真实命令的 Game 实例
     */
    private Game gameFor(String script, Random random)
    {
        bytes = new ByteArrayOutputStream();
        output = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        return new Game(new Scanner(script), output, random);
    }

    /**
     * 创建魔法饼干固定位于起始室外面的可重复游戏。
     *
     * @return 使用随机种子 0 的游戏
     */
    private Game newGame()
    {
        return gameFor("", new Random(0L));
    }

    /**
     * 直接构造命令并交给游戏分派，等价于解析器识别后的调用。
     *
     * @param game 目标游戏
     * @param word 命令词
     * @param argument 可选参数
     * @return 是否请求结束游戏
     */
    private boolean execute(Game game, String word, String argument)
    {
        return game.processCommand(new Command(word, argument));
    }

    /**
     * 取得清空前的全部输出并将换行符统一为 LF，便于稳定断言。
     *
     * @return 捕获的输出文本
     */
    private String captured()
    {
        output.flush();
        return bytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    /**
     * 清空输出缓冲区，以便只断言下一段交互的结果。
     */
    private void clearOutput()
    {
        output.flush();
        bytes.reset();
    }

    /**
     * 统计一局游戏所有房间中的魔法饼干数量。
     *
     * @param game 已初始化的游戏
     * @return 魔法饼干总数
     */
    private int countCookies(Game game)
    {
        int count = 0;
        for(Room room : game.getRooms())
        {
            if(room.findItem(Game.MAGIC_COOKIE_NAME).isPresent())
            {
                count++;
            }
        }
        return count;
    }

    /**
     * 验证脚本驱动的完整主循环兼容原有命令，遇 quit 正常致谢退出。
     */
    @Test
    void playRunsCommandLoopUntilQuit()
    {
        Game game = gameFor(
                "help\nfoo\ngo\ngo north\ngo east\ngo east\nquit\n", new Random(0L));

        game.play();

        String text = captured();
        assertTrue(text.contains("Welcome to the World of Zuul!"));
        assertTrue(text.contains("Your command words are:"));
        assertTrue(text.contains("I don't know what you mean..."));
        assertTrue(text.contains("Go where?"));
        assertTrue(text.contains("There is no door!"));
        assertTrue(text.contains("You are in a lecture theater."));
        assertTrue(text.contains("notebook - a lined notebook for lecture notes (1.0 kg)"));
        assertTrue(text.endsWith("Thank you for playing.  Good bye.\n"));
        assertEquals("in a lecture theater", game.getPlayer().getCurrentRoom().getShortDescription());
    }

    /**
     * 验证 help 列出全部十一个合法命令词，并保持稳定空格格式。
     */
    @Test
    void helpListsEveryLegalCommand()
    {
        Game game = newGame();

        assertFalse(execute(game, "help", null));

        assertTrue(captured().contains(
                "Your command words are:\n"
                        + "help  go  quit  look  back  take  drop  items  eat  map  use  \n"));
    }

    /**
     * 验证 go 更新玩家房间，back 可沿访问历史逐层回退直至无路可退。
     */
    @Test
    void goMovesPlayerAndBacktracksRepeatedlyToStart()
    {
        Game game = newGame();

        assertFalse(execute(game, "go", "east"));
        assertEquals("in a lecture theater", game.getPlayer().getCurrentRoom().getShortDescription());
        assertFalse(execute(game, "back", null));
        assertEquals("outside the main entrance of the university",
                game.getPlayer().getCurrentRoom().getShortDescription());

        execute(game, "go", "south");
        execute(game, "go", "east");
        assertEquals("in the computing admin office",
                game.getPlayer().getCurrentRoom().getShortDescription());

        execute(game, "back", null);
        assertEquals("in a computing lab", game.getPlayer().getCurrentRoom().getShortDescription());
        clearOutput();
        execute(game, "back", null);
        assertEquals("outside the main entrance of the university",
                game.getPlayer().getCurrentRoom().getShortDescription());
        assertTrue(captured().contains("You are outside the main entrance of the university."));

        clearOutput();
        execute(game, "back", null);
        assertTrue(captured().contains("You are at the start of your journey. You cannot go back."));
        assertEquals("outside the main entrance of the university",
                game.getPlayer().getCurrentRoom().getShortDescription());
    }

    /**
     * 验证 go 缺少参数或方向不存在时只提示且不移动。
     */
    @Test
    void invalidGoKeepsPlayerInCurrentRoom()
    {
        Game game = newGame();
        Room start = game.getPlayer().getCurrentRoom();

        assertFalse(execute(game, "go", null));
        assertTrue(captured().contains("Go where?"));
        clearOutput();

        assertFalse(execute(game, "go", "north"));
        assertTrue(captured().contains("There is no door!"));
        assertEquals(start, game.getPlayer().getCurrentRoom());
    }

    /**
     * 验证 look 展示当前房间、全部出口以及每个物件的描述和重量。
     */
    @Test
    void lookShowsRoomExitsAndAllItemDetails()
    {
        Game game = newGame();

        assertFalse(execute(game, "look", null));

        String text = captured();
        assertTrue(text.contains("You are outside the main entrance of the university."));
        assertTrue(text.contains("Exits: east south west"));
        assertTrue(text.contains("map - a worn campus map (0.5 kg)"));
        assertTrue(text.contains(
                "cookie - a magic cookie that permanently increases carrying capacity (0.2 kg)"));
    }

    /**
     * 验证 items 同时列出房间与随身物件、各自总重、容量和剩余容量。
     */
    @Test
    void itemsReportsRoomAndInventoryWithTotals()
    {
        Game game = newGame();

        execute(game, "items", null);
        String expectedEmptyInventory = ""
                + "Items in the current room:\n"
                + "  map - a worn campus map (0.5 kg)\n"
                + "  cookie - a magic cookie that permanently increases carrying capacity (0.2 kg)\n"
                + "Room total weight: 0.7 kg\n"
                + "\n"
                + "Items you are carrying:\n"
                + "  (none)\n"
                + "Inventory total weight: 0.0 kg\n"
                + "Carrying capacity: 5.0 kg\n"
                + "Remaining capacity: 5.0 kg\n";
        assertEquals(expectedEmptyInventory, captured());

        execute(game, "take", "map");
        clearOutput();
        execute(game, "items", null);
        String expectedAfterTake = ""
                + "Items in the current room:\n"
                + "  cookie - a magic cookie that permanently increases carrying capacity (0.2 kg)\n"
                + "Room total weight: 0.2 kg\n"
                + "\n"
                + "Items you are carrying:\n"
                + "  map - a worn campus map (0.5 kg)\n"
                + "Inventory total weight: 0.5 kg\n"
                + "Carrying capacity: 5.0 kg\n"
                + "Remaining capacity: 4.5 kg\n";
        assertEquals(expectedAfterTake, captured());

        execute(game, "go", "south");
        clearOutput();
        execute(game, "items", null);
        String labText = captured();
        assertTrue(labText.contains("  laptop - a lab laptop (4.5 kg)"));
        assertTrue(labText.contains("  battery - a spare laptop battery (1.0 kg)"));
        assertTrue(labText.contains("Room total weight: 5.5 kg"));
        assertTrue(labText.contains("Inventory total weight: 0.5 kg"));
    }

    /**
     * 验证正常拾取会同时改变玩家库存与房间内容，并可跨房间携带。
     */
    @Test
    void takeMovesItemFromRoomToInventory()
    {
        Game game = newGame();
        Room start = game.getPlayer().getCurrentRoom();

        clearOutput();
        assertFalse(execute(game, "take", "map"));
        assertEquals("You take the map.\n", captured());
        assertTrue(start.findItem("map").isEmpty());
        assertTrue(game.getPlayer().findItem("map").isPresent());
        assertEquals(0.5, game.getPlayer().getInventoryWeight(), 1.0e-9);

        execute(game, "go", "south");
        execute(game, "take", "laptop");
        assertTrue(game.getPlayer().findItem("laptop").isPresent());
        assertEquals(5.0, game.getPlayer().getInventoryWeight(), 1.0e-9);
        assertTrue(game.getPlayer().getCurrentRoom().findItem("laptop").isEmpty());
    }

    /**
     * 验证超重拾取被拒绝并提示重量，不丢失房间物件也不污染背包。
     */
    @Test
    void takeRejectsOverweightAndKeepsBothLocationsConsistent()
    {
        Game game = newGame();
        execute(game, "go", "south");
        execute(game, "take", "laptop");
        clearOutput();

        assertFalse(execute(game, "take", "battery"));

        String text = captured();
        assertTrue(text.contains("You cannot carry the battery."));
        assertTrue(text.contains("It weighs 1.0 kg, but only 0.5 kg of capacity remains."));
        assertEquals(1, game.getPlayer().getInventory().size());
        assertEquals(4.5, game.getPlayer().getInventoryWeight(), 1.0e-9);
        assertTrue(game.getPlayer().getCurrentRoom().findItem("battery").isPresent());
        assertTrue(game.getPlayer().findItem("battery").isEmpty());
    }

    /**
     * 验证拾取缺少参数或物件不存在时给出提示且状态不变。
     */
    @Test
    void takeReportsMissingArgumentOrUnknownRoomItem()
    {
        Game game = newGame();

        clearOutput();
        assertFalse(execute(game, "take", null));
        assertEquals("Take what?\n", captured());

        clearOutput();
        assertFalse(execute(game, "take", "ghost"));
        assertEquals("There is no ghost here.\n", captured());
        assertTrue(game.getPlayer().getInventory().isEmpty());
    }

    /**
     * 验证普通 drop 将指定物件放回当前房间，可再次看到和拾取。
     */
    @Test
    void dropReturnsOneItemToCurrentRoom()
    {
        Game game = newGame();
        Room start = game.getPlayer().getCurrentRoom();
        execute(game, "take", "map");
        clearOutput();

        assertFalse(execute(game, "drop", "map"));

        assertEquals("You drop the map.\n", captured());
        assertTrue(game.getPlayer().getInventory().isEmpty());
        assertTrue(start.findItem("map").isPresent());
        assertEquals(0.7, start.getTotalWeight(), 1.0e-9);
    }

    /**
     * 验证 drop all 把全部随身物件放回房间，空背包时提示且不改变状态。
     */
    @Test
    void dropAllMovesEveryCarriedItemBackToRoom()
    {
        Game game = newGame();
        Room start = game.getPlayer().getCurrentRoom();
        execute(game, "take", "map");
        execute(game, "take", "cookie");
        clearOutput();

        assertFalse(execute(game, "drop", "all"));

        assertEquals("You drop all your items.\n", captured());
        assertTrue(game.getPlayer().getInventory().isEmpty());
        assertTrue(start.findItem("map").isPresent());
        assertTrue(start.findItem("cookie").isPresent());
        assertEquals(0.7, start.getTotalWeight(), 1.0e-9);

        clearOutput();
        execute(game, "drop", "all");
        assertEquals("You are not carrying anything.\n", captured());
    }

    /**
     * 验证 drop 缺少参数、未持有物件时的错误路径不移动物件。
     */
    @Test
    void dropReportsMissingArgumentOrItemNotCarried()
    {
        Game game = newGame();

        clearOutput();
        execute(game, "drop", null);
        assertEquals("Drop what?\n", captured());

        clearOutput();
        execute(game, "drop", "map");
        assertEquals("You are not carrying a map.\n", captured());
        assertTrue(game.getPlayer().getCurrentRoom().findItem("map").isPresent());
        assertTrue(game.getPlayer().getInventory().isEmpty());
    }

    /**
     * 验证魔法饼干必须先拾取才能吃，吃掉后移除物品、永久增加容量并允许搬动重物。
     */
    @Test
    void eatingMagicCookieConsumesItAndIncreasesCapacity()
    {
        Game game = newGame();

        clearOutput();
        execute(game, "eat", null);
        assertEquals("Eat what?\n", captured());
        clearOutput();
        execute(game, "eat", "cookie");
        assertEquals("You do not have a magic cookie.\n", captured());

        execute(game, "take", "cookie");
        clearOutput();
        execute(game, "eat", "sandwich");
        assertEquals("You can only eat the magic cookie.\n", captured());
        assertTrue(game.getPlayer().findItem("cookie").isPresent());

        clearOutput();
        execute(game, "eat", "cookie");
        assertEquals("You eat the magic cookie. Your carrying capacity is now 10.0 kg.\n",
                captured());
        assertEquals(10.0, game.getPlayer().getCarryingCapacity(), 1.0e-9);
        assertTrue(game.getPlayer().getInventory().isEmpty());
        assertTrue(game.getPlayer().getCurrentRoom().findItem("cookie").isEmpty());

        clearOutput();
        execute(game, "eat", "cookie");
        assertEquals("You do not have a magic cookie.\n", captured());

        execute(game, "go", "south");
        execute(game, "go", "east");
        clearOutput();
        execute(game, "take", "printer");
        assertEquals("You take the printer.\n", captured());
        assertEquals(7.0, game.getPlayer().getInventoryWeight(), 1.0e-9);
        assertEquals(3.0, game.getPlayer().getRemainingCapacity(), 1.0e-9);
    }

    /**
     * 验证魔法饼干被随机放入恰好一个房间，且可注入随机源决定位置。
     */
    @Test
    void placesExactlyOneMagicCookieUsingInjectedRandomness()
    {
        Game first = newGame();
        assertEquals(1, countCookies(first));
        assertTrue(first.getRooms().get(0).findItem(Game.MAGIC_COOKIE_NAME).isPresent());

        Random chooseLastRoom = new Random(0L)
        {
            @Override
            public int nextInt(int bound)
            {
                return bound - 1;
            }
        };
        Game second = gameFor("", chooseLastRoom);

        assertEquals(1, countCookies(second));
        assertTrue(second.getRooms().get(4).findItem(Game.MAGIC_COOKIE_NAME).isPresent());
        assertTrue(second.getRooms().get(0).findItem(Game.MAGIC_COOKIE_NAME).isEmpty());
    }

    /**
     * 验证未知命令、空命令及带多余参数的 quit 得到恰当返回值与提示。
     */
    @Test
    void handlesUnknownCommandsAndQuitArguments()
    {
        Game game = newGame();

        clearOutput();
        assertFalse(game.processCommand(null));
        assertEquals("I don't know what you mean...\n", captured());
        clearOutput();
        assertFalse(execute(game, null, "east"));
        assertTrue(captured().contains("I don't know what you mean..."));
        clearOutput();
        assertFalse(execute(game, "fly", null));
        assertTrue(captured().contains("I don't know what you mean..."));
        clearOutput();
        assertFalse(execute(game, "quit", "now"));
        assertEquals("Quit what?\n", captured());
        clearOutput();
        assertTrue(execute(game, "quit", null));
        assertEquals("", captured());
    }

    /**
     * 验证初始房间物件集合稳定，且每局之间不共享可变状态。
     */
    @Test
    void createsIndependentRoomsAndItemsForEachGame()
    {
        Game first = newGame();
        Game second = newGame();
        List<String> firstDescriptions = first.getRooms().stream()
                .map(Room::getShortDescription).toList();
        List<String> secondDescriptions = second.getRooms().stream()
                .map(Room::getShortDescription).toList();

        assertIterableEquals(firstDescriptions, secondDescriptions);
        assertEquals(5, first.getRooms().size());
        first.getPlayer().getCurrentRoom().removeItem("map");
        assertTrue(first.getPlayer().getCurrentRoom().findItem("map").isEmpty());
        assertTrue(second.getRooms().get(0).findItem("map").isPresent());
    }
}
