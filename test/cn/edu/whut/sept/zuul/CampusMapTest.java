package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * 三校区扩展地图的结构、连通性、地标、物品与文字导览测试。
 */
class CampusMapTest
{
    /** 43处地点全部为三向或四向：31处四向72.1%、12处三向27.9%，并校核80条无向边。 */
    @Test
    void everyRoomHasThreeOrFourExitsWithSeventyThirtyBalance()
    {
        CampusMap map = new CampusMap(GameText.CHINESE, new Random(0L));
        long fourWay = map.rooms().stream().filter(room -> room.getExitDirections().size() == 4).count();
        long threeWay = map.rooms().stream().filter(room -> room.getExitDirections().size() == 3).count();
        assertEquals(43, map.rooms().size());
        assertEquals(31, fourWay, "closest parity-feasible distribution to 70%");
        assertEquals(12, threeWay);
        assertEquals(43, fourWay + threeWay, "no room may have fewer than three or more than four exits");
        assertTrue(fourWay * 100.0 / 43 >= 70.0);
        int degreeSum = map.rooms().stream().mapToInt(room -> room.getExitDirections().size()).sum();
        assertEquals(160, degreeSum);
        assertEquals(80, degreeSum / 2, "43-node graph with 31 degree-4 and 12 degree-3 rooms has 80 undirected edges");
    }

    /** 43 个地点分属南院11、鉴湖10、西院10、连廊1、东院11。 */
    @Test
    void hasFortyThreeRoomsAcrossRequestedCampuses()
    {
        CampusMap map = new CampusMap(GameText.CHINESE, new Random(0L));
        assertEquals(43, map.rooms().size());
        assertEquals("南院南门（卓越门）", map.startRoom().getShortDescription());
        assertEquals(43, new HashSet<>(map.rooms()).size());
        EnumMap<CampusMap.Area, Integer> counts = new EnumMap<>(CampusMap.Area.class);
        for(Room room : map.rooms())
        {
            counts.merge(map.areaOf(room), 1, Integer::sum);
        }
        assertEquals(11, counts.get(CampusMap.Area.NANHU_SOUTH));
        assertEquals(10, counts.get(CampusMap.Area.JIANHU));
        assertEquals(10, counts.get(CampusMap.Area.MAFANG_WEST));
        assertEquals(1, counts.get(CampusMap.Area.MAFANG_LINK));
        assertEquals(11, counts.get(CampusMap.Area.MAFANG_EAST));
        assertEquals(43, counts.values().stream().mapToInt(Integer::intValue).sum());
    }

    /** 地图包含官方命名方案中的代表性图书馆、湖区、教学楼、食堂与两院地标。 */
    @Test
    void namesComeFromOfficialLandmarks()
    {
        CampusMap map = new CampusMap(GameText.CHINESE, new Random(0L));
        Set<String> names = new HashSet<>();
        for(Room room : map.rooms())
        {
            names.add(room.getShortDescription());
        }
        for(String expected : List.of("心至楼（南湖图书馆）", "博学广场", "大创园", "梅岭",
                "南湖地下通道", "鉴湖", "北院第一教学楼（北教一）", "爱特楼（IT楼）",
                "学海楼", "学海园区", "雅苑食堂", "韵苑食堂", "飞马广场", "腾飞楼",
                "西院教学楼群", "工大楼（材料学院）", "德生楼（光纤中心）", "逸夫楼",
                "恬苑食堂", "马房山广场（马房山通道）", "思源广场", "武工楼",
                "致远楼（东院第一教学楼）", "弘毅楼（东院第四教学楼）", "玉成楼（东院第五教学楼）",
                "求实楼（东院综合楼）", "汽车学院楼", "机电学院楼", "东院南门"))
        {
            assertTrue(names.contains(expected), "missing landmark: " + expected);
        }
    }

    /** 每个出口都有反向出口并回到原房间，方向只能是四个基本方向。 */
    @Test
    void everyExitIsBidirectionalAndCardinal()
    {
        CampusMap map = new CampusMap(GameText.ENGLISH, new Random(0L));
        Set<String> cardinal = Set.of("north", "east", "south", "west");
        for(Room room : map.rooms())
        {
            assertFalse(room.getExitDirections().isEmpty(), room.getShortDescription());
            assertTrue(cardinal.containsAll(room.getExitDirections()));
            for(String direction : room.getExitDirections())
            {
                Room target = room.getExit(direction);
                boolean hasReturn = target.getExitDirections().stream()
                        .anyMatch(back -> target.getExit(back) == room);
                assertTrue(hasReturn, room.getShortDescription() + " -> " + target.getShortDescription());
            }
        }
    }

    /** 从南院南门步行 BFS 可访问全部43个地点，不存在孤立点。 */
    @Test
    void all43RoomsAreReachableFromSouthGate()
    {
        CampusMap map = new CampusMap(GameText.CHINESE, new Random(0L));
        Set<Room> seen = new HashSet<>();
        ArrayDeque<Room> queue = new ArrayDeque<>();
        queue.add(map.startRoom());
        seen.add(map.startRoom());
        while(!queue.isEmpty())
        {
            Room room = queue.removeFirst();
            for(String direction : room.getExitDirections())
            {
                Room next = room.getExit(direction);
                if(seen.add(next))
                {
                    queue.addLast(next);
                }
            }
        }
        assertEquals(43, seen.size());
    }

    /** 新校园物件按逻辑分布，八种魔法物品各一件，随机位置避开起点且各局变化。 */
    @Test
    void originalItemsAreDistributedAndCookieIsUniqueAndRandom()
    {
        CampusMap first = new CampusMap(GameText.ENGLISH, new Random(0L));
        int cookies = 0;
        java.util.EnumMap<Item.Kind, Integer> kinds = new java.util.EnumMap<>(Item.Kind.class);
        for(Room room : first.rooms())
        {
            for(Item item : room.getItems())
            {
                kinds.merge(item.getKind(), 1, Integer::sum);
                if("cookie".equals(item.getName()))
                {
                    cookies++;
                }
            }
        }
        assertEquals(26, kinds.values().stream().mapToInt(Integer::intValue).sum());
        assertEquals(3, kinds.get(Item.Kind.FOOD));
        assertEquals(3, kinds.get(Item.Kind.BATTERY));
        assertEquals(3, kinds.get(Item.Kind.MAINBOARD));
        assertEquals(3, kinds.get(Item.Kind.MONITOR));
        assertEquals(1, kinds.get(Item.Kind.BAG));
        for(Item.Kind kind : new Item.Kind[] {Item.Kind.PORTAL, Item.Kind.SHIELD, Item.Kind.WATCH,
                Item.Kind.LURE_BELL, Item.Kind.COMPASS, Item.Kind.PARTS_BOX, Item.Kind.TONIC, Item.Kind.FEATHER})
        {
            assertEquals(1, kinds.get(kind), kind.name());
        }
        assertEquals(4, kinds.get(Item.Kind.RELIC));
        assertEquals(1, cookies);
        Set<String> cookieLocations = new HashSet<>();
        for(long seed = 0; seed < 20; seed++)
        {
            CampusMap map = new CampusMap(GameText.ENGLISH, new Random(seed));
            for(Room room : map.rooms())
            {
                if(room.getItems().stream().anyMatch(item -> "cookie".equals(item.getName())))
                {
                    cookieLocations.add(room.getShortDescription());
                }
            }
        }
        assertTrue(cookieLocations.size() > 3);
        // 罗盘/零件盒等魔法物品位置对每个种子都是随机房间，不固定绑在特定地标。
        Set<String> portalLocations = new HashSet<>();
        for(long seed = 0; seed < 20; seed++)
        {
            CampusMap map = new CampusMap(GameText.ENGLISH, new Random(seed));
            for(Room room : map.rooms())
            {
                if(room == map.startRoom())
                {
                    assertTrue(room.getItems().stream().noneMatch(item -> item.getKind() == Item.Kind.PORTAL));
                }
                if(room.getItems().stream().anyMatch(item -> item.getKind() == Item.Kind.PORTAL))
                {
                    portalLocations.add(room.getShortDescription());
                }
            }
        }
        assertTrue(portalLocations.size() > 8);
    }

    /** 每个地点有非空双语地标说明，中文完整描述包含名称、说明、出口和物品。 */
    @Test
    void landmarksCarryLocalizedLoreInLongDescription()
    {
        CampusMap chinese = new CampusMap(GameText.CHINESE, new Random(0L));
        for(Room room : chinese.rooms())
        {
            assertFalse(room.getLore().isBlank(), room.getShortDescription());
            String description = room.getLongDescription();
            assertTrue(description.startsWith("你位于" + room.getShortDescription() + "。\n"));
            assertTrue(description.contains(room.getLore()));
            assertTrue(description.contains("出口："));
            assertTrue(description.contains("物品："));
        }
        CampusMap english = new CampusMap(GameText.ENGLISH, new Random(0L));
        for(Room room : english.rooms())
        {
            assertFalse(room.getLore().isBlank());
            assertTrue(room.getLongDescription().startsWith("You are at "));
            assertTrue(room.getLongDescription().contains("Exits:"));
            assertTrue(room.getLongDescription().contains("Items:"));
        }
    }

    /** 中文导览包含当前位置、已到访标记、全部43个名称、片区统计、当前出口和操作提示。 */
    @Test
    void chineseMapRendersExplorationStateAndExits()
    {
        CampusMap map = new CampusMap(GameText.CHINESE, new Random(0L));
        List<Room> rooms = map.rooms();
        Room current = rooms.get(2);
        String text = map.render(current, Set.of(rooms.get(0), current), GameText.CHINESE);
        assertTrue(text.contains("武汉理工大学 · 三校区文字地图"));
        assertTrue(text.contains("已探索 2 / 43 个地点"));
        assertTrue(text.contains("●" + current.getShortDescription()));
        assertTrue(text.contains("○" + rooms.get(0).getShortDescription()));
        assertTrue(text.contains("南湖校区 · 南院  [2/11]"));
        assertTrue(text.contains("鉴湖校区（南湖校区北院）"));
        assertTrue(text.contains("马房山校区 · 西院"));
        assertTrue(text.contains("马房山校区 · 东院"));
        assertTrue(text.contains("你在「" + current.getShortDescription() + "」。当前出口："));
        assertTrue(text.contains("提示：输入“前往 方向”移动"));
        for(Room room : rooms)
        {
            assertTrue(text.contains(room.getShortDescription()), room.getShortDescription());
        }
    }

    /** 英文导览与欢迎语可工作，英文名称不会混入中文片区标题。 */
    @Test
    void englishMapAndWelcomeAreLocalized()
    {
        CampusMap map = new CampusMap(GameText.ENGLISH, new Random(0L));
        String text = map.render(map.startRoom(), Set.of(map.startRoom()), GameText.ENGLISH);
        assertTrue(text.contains("=== WUT THREE-CAMPUS TEXT MAP ==="));
        assertTrue(text.contains("Explored 1 / 43 places"));
        assertTrue(text.contains("NANHU CAMPUS · SOUTH COURT  [1/11]"));
        assertTrue(text.contains("Available exits:"));
        assertTrue(text.contains("●the South Gate of Nanhu South Court"));
        assertTrue(map.welcome(GameText.ENGLISH).contains("43 places"));
        assertTrue(map.welcome(GameText.CHINESE).contains("43 个地点"));
    }
}
