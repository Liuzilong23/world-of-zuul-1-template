package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link Player} 位置历史、背包与负重约束的单元测试。
 */
class PlayerTest
{
    /** 玩家起始房间。 */
    private Room outside;

    /** 第二个房间。 */
    private Room lab;

    /** 第三个房间。 */
    private Room office;

    /** 每个测试使用的默认玩家。 */
    private Player player;

    /**
     * 为每个测试重新建立独立对象，避免状态共享。
     */
    @BeforeEach
    void setUp()
    {
        outside = new Room("outside");
        lab = new Room("in the lab");
        office = new Room("in the office");
        player = new Player("Explorer", outside, 5.0);
    }

    /**
     * 验证玩家初始状态和基本查询。
     */
    @Test
    void storesNameLocationCapacityAndEmptyInventory()
    {
        assertEquals("Explorer", player.getName());
        assertSame(outside, player.getCurrentRoom());
        assertEquals(5.0, player.getCarryingCapacity(), 1.0e-9);
        assertEquals(0.0, player.getInventoryWeight(), 1.0e-9);
        assertEquals(5.0, player.getRemainingCapacity(), 1.0e-9);
        assertTrue(player.getInventory().isEmpty());
        assertFalse(player.canGoBack());
    }

    /**
     * 验证构造器拒绝空白名称、空房间和非法容量。
     */
    @Test
    void rejectsInvalidConstructorArguments()
    {
        assertThrows(IllegalArgumentException.class, () -> new Player(" ", outside, 5.0));
        assertThrows(NullPointerException.class, () -> new Player("Explorer", null, 5.0));
        assertThrows(IllegalArgumentException.class, () -> new Player("Explorer", outside, 0.0));
        assertThrows(IllegalArgumentException.class,
                () -> new Player("Explorer", outside, Double.NaN));
    }

    /**
     * 验证恰好达到上限允许携带，超过上限则拒绝且不改变库存。
     */
    @Test
    void enforcesCarryingCapacityWithoutOverflow()
    {
        Item laptop = new Item("laptop", "a lab laptop", 4.5);
        Item battery = new Item("battery", "a spare battery", 1.0);

        assertTrue(player.takeItem(laptop));
        assertFalse(player.takeItem(battery));
        assertEquals(1, player.getInventory().size());
        assertEquals(4.5, player.getInventoryWeight(), 1.0e-9);
        assertEquals(0.5, player.getRemainingCapacity(), 1.0e-9);

        Item paper = new Item("paper", "a sheet of paper", 0.5);
        assertTrue(player.takeItem(paper));
        assertEquals(5.0, player.getInventoryWeight(), 1.0e-9);
        assertFalse(player.canCarry(battery));
        assertFalse(player.takeItem(null));
    }

    /**
     * 验证十进制小数累加的极小浮点误差不会错误拒绝恰好满载的拾取。
     */
    @Test
    void toleratesFloatingPointRoundingAtExactCapacity()
    {
        Player lightPlayer = new Player("Explorer", outside, 0.3);

        assertTrue(lightPlayer.takeItem(new Item("a", "first tiny item", 0.1)));
        assertTrue(lightPlayer.takeItem(new Item("b", "second tiny item", 0.2)));
        assertEquals(0.3, lightPlayer.getInventoryWeight(), 1.0e-9);
    }

    /**
     * 验证按名称查找和丢出不区分大小写、重复名称一次只处理一个。
     */
    @Test
    void findsAndDropsOneCaseInsensitiveMatch()
    {
        Item first = new Item("coin", "a copper coin", 0.1);
        Item second = new Item("coin", "a silver coin", 0.2);
        player.takeItem(first);
        player.takeItem(second);

        assertSame(first, player.findItem("COIN").orElseThrow());
        assertSame(first, player.dropItem("CoIn"));
        assertTrue(player.getInventory().contains(second));
        assertEquals(1, player.getInventory().size());
        assertNull(player.dropItem("missing"));
        assertTrue(player.findItem(null).isEmpty());
        assertEquals(0.2, player.getInventoryWeight(), 1.0e-9);
        assertThrows(UnsupportedOperationException.class, () -> player.getInventory().clear());
    }

    /**
     * 验证 dropAllItems 返回被移出的快照并清空真实库存。
     */
    @Test
    void dropsAllItemsAndReturnsSnapshot()
    {
        Item map = new Item("map", "a map", 0.5);
        player.takeItem(map);

        List<Item> dropped = player.dropAllItems();

        assertEquals(List.of(map), dropped);
        assertTrue(player.getInventory().isEmpty());
        assertEquals(0.0, player.getInventoryWeight(), 1.0e-9);
        assertThrows(UnsupportedOperationException.class, () -> dropped.add(map));
        assertTrue(player.dropAllItems().isEmpty());
    }

    /**
     * 验证容量增加及非法增加量，并确认增加后可携带更重物件。
     */
    @Test
    void increasesCapacityAndRejectsInvalidAmounts()
    {
        Item printer = new Item("printer", "an office printer", 7.0);
        assertFalse(player.canCarry(printer));

        assertEquals(10.0, player.increaseCarryingCapacity(5.0), 1.0e-9);

        assertTrue(player.canCarry(printer));
        assertTrue(player.takeItem(printer));
        assertEquals(3.0, player.getRemainingCapacity(), 1.0e-9);
        assertThrows(IllegalArgumentException.class, () -> player.increaseCarryingCapacity(0.0));
        assertThrows(IllegalArgumentException.class, () -> player.increaseCarryingCapacity(-1.0));
        assertThrows(IllegalArgumentException.class,
                () -> player.increaseCarryingCapacity(Double.POSITIVE_INFINITY));
    }

    /**
     * 验证移动记录历史、回退按后进先出顺序逐层返回，空历史时位置不变。
     */
    @Test
    void movesAndBacktracksThroughVisitHistory()
    {
        player.moveTo(lab);
        player.moveTo(office);

        assertSame(office, player.getCurrentRoom());
        assertTrue(player.canGoBack());
        assertSame(lab, player.goBack());
        assertSame(lab, player.getCurrentRoom());
        assertTrue(player.canGoBack());
        assertSame(outside, player.goBack());
        assertFalse(player.canGoBack());
        assertNull(player.goBack());
        assertSame(outside, player.getCurrentRoom());
        assertThrows(NullPointerException.class, () -> player.moveTo(null));
    }
}
