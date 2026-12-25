package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * {@link Room} 出口和房间物件管理的单元测试。
 */
class RoomTest
{
    /**
     * 验证出口方向规范化且查找不区分大小写，未知方向返回 null。
     */
    @Test
    void managesCaseInsensitiveExits()
    {
        Room start = new Room("in the hall");
        Room garden = new Room("in the garden");

        start.setExit("NORTH", garden);

        assertSame(garden, start.getExit("north"));
        assertSame(garden, start.getExit("NoRtH"));
        assertNull(start.getExit("east"));
        assertNull(start.getExit(null));
    }

    /**
     * 验证房间可以保存多个物件、同名物件可重复、列表视图不可修改。
     */
    @Test
    void storesArbitraryItemsAndTotalsWeight()
    {
        Room room = new Room("in the lab");
        Item first = new Item("battery", "a charged battery", 0.5);
        Item second = new Item("laptop", "a lab laptop", 1.25);
        Item duplicate = new Item("battery", "a spare battery", 0.25);

        room.addItem(first);
        room.addItem(second);
        room.addItem(duplicate);

        assertEquals(3, room.getItems().size());
        assertEquals(2.0, room.getTotalWeight(), 1.0e-9);
        assertSame(first, room.findItem("BATTERY").orElseThrow());
        assertThrows(UnsupportedOperationException.class, () -> room.getItems().clear());
        assertTrue(room.findItem("missing").isEmpty());
        assertNull(room.removeItem("missing"));
    }

    /**
     * 验证按名称移出物件只移出一个匹配实例，其余物件与重量保持正确。
     */
    @Test
    void removesOneMatchingItemAtATime()
    {
        Room room = new Room("in the office");
        room.addItem(new Item("battery", "a small battery", 0.5));
        room.addItem(new Item("battery", "a large battery", 0.75));

        Item removed = room.removeItem("BaTtErY");

        assertEquals("a small battery", removed.getDescription());
        assertEquals(1, room.getItems().size());
        assertEquals("a large battery", room.getItems().get(0).getDescription());
        assertEquals(0.75, room.getTotalWeight(), 1.0e-9);
    }

    /**
     * 验证完整房间描述同时包含位置、出口和所有物件及其描述、重量。
     */
    @Test
    void longDescriptionIncludesExitsAndAllItemDetails()
    {
        Room room = new Room("in the lab");
        Room outside = new Room("outside");
        room.setExit("north", outside);
        room.setExit("east", new Room("in the office"));
        room.addItem(new Item("laptop", "a lab laptop", 4.5));
        room.addItem(new Item("battery", "a spare battery", 1.0));

        String text = room.getLongDescription();

        assertTrue(text.contains("You are in the lab."));
        assertTrue(text.contains("Exits: north east"));
        assertTrue(text.contains("laptop - a lab laptop (4.5 kg)"));
        assertTrue(text.contains("battery - a spare battery (1.0 kg)"));
    }

    /**
     * 验证空房间明确显示没有物件。
     */
    @Test
    void emptyRoomDescriptionSaysItemsNone()
    {
        Room room = new Room("in the theater");
        room.setExit("west", new Room("outside"));

        assertTrue(room.getLongDescription().contains("Items: none"));
        assertEquals(0.0, room.getTotalWeight(), 1.0e-9);
        assertTrue(room.getItems().isEmpty());
    }

    /**
     * 验证非法房间参数被拒绝，防止错误状态进入模型。
     */
    @Test
    void rejectsInvalidRoomMutationArguments()
    {
        Room room = new Room("in the pub");

        assertThrows(IllegalArgumentException.class, () -> new Room("  "));
        assertThrows(IllegalArgumentException.class, () -> room.setExit(null, room));
        assertThrows(NullPointerException.class, () -> room.setExit("north", null));
        assertThrows(NullPointerException.class, () -> room.addItem(null));
    }

    /**
     * 验证图形界面可读取有序出口方向，但返回的集合不能反向修改房间。
     */
    @Test
    void exposesOrderedReadOnlyExitDirections()
    {
        Room room = new Room("at the junction");
        Room second = new Room("second room");
        Room third = new Room("third room");
        room.setExit("east", second);
        room.setExit("north", third);

        assertEquals(List.of("east", "north"), new ArrayList<>(room.getExitDirections()));
        assertThrows(UnsupportedOperationException.class, () -> room.getExitDirections().add("west"));
        assertNull(room.getExit("west"));
    }
}
