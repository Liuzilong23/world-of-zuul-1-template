package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * 三校区冒险玩法：体力、食堂补货、负重、老师回合、八种魔法物品与三电脑合成。
 */
class CampusAdventureTest
{
    private CampusMap map;
    private GameSession session;
    private Player player;

    private void fresh()
    {
        Random random = new Random(7L);
        map = new CampusMap(GameText.CHINESE, random);
        session = new GameSession(random, GameText.CHINESE, map);
        player = session.getPlayer();
    }

    private Room room(String name)
    {
        return map.rooms().stream().filter(r -> r.getShortDescription().equals(name)).findFirst().orElseThrow();
    }

    private void isolateTeachers()
    {
        List<Teacher> teachers = session.getTeachers();
        teachers.get(0).relocate(room("东院南门"));
        teachers.get(1).relocate(room("西院体育馆"));
    }

    /** 非追捕主题的移动测试：每一步前把老师放远，避免密集新出口下随机追到玩家。 */
    private String safeMove(String command)
    {
        isolateTeachers();
        return session.execute(command);
    }

    private int distance(Room from, Room to)
    {
        java.util.IdentityHashMap<Room, Integer> d = new java.util.IdentityHashMap<>();
        java.util.ArrayDeque<Room> q = new java.util.ArrayDeque<>();
        d.put(from, 0);
        q.add(from);
        while(!q.isEmpty())
        {
            Room r = q.poll();
            if(r == to) return d.get(r);
            for(String s : r.getExitDirections())
            {
                Room n = r.getExit(s);
                if(!d.containsKey(n)) { d.put(n, d.get(r) + 1); q.add(n); }
            }
        }
        return 999;
    }

    @Test
    void startsWithFifteenStaminaAndTwoTeachersAtSafeDistance()
    {
        fresh();
        assertEquals(15.0, player.getStamina());
        assertEquals(15.0, player.getMaxStamina());
        assertEquals(2, session.getTeachers().size());
        assertNotEquals(session.getTeachers().get(0).getName(), session.getTeachers().get(1).getName());
        assertNotEquals(session.getTeachers().get(0).getCurrentRoom(), session.getTeachers().get(1).getCurrentRoom());
        for(Teacher t : session.getTeachers())
        {
            assertNotEquals(map.startRoom(), t.getCurrentRoom());
            assertTrue(distance(map.startRoom(), t.getCurrentRoom()) >= 2);
        }
    }

    @Test
    void eachMoveCostsOneStaminaAndFoodRestoresTenCappedAtFifteen()
    {
        fresh();
        isolateTeachers();
        assertTrue(session.execute("前往 北").contains("你位于厚德楼。"));
        assertEquals(14.0, player.getStamina());
        assertEquals(1, session.getStepsTaken());
        player.consumeMoveStamina();
        player.consumeMoveStamina();
        player.consumeMoveStamina();
        assertEquals(11.0, player.getStamina());
        Item food = new Item("热干面", "测试食物", 0.4, Item.Kind.FOOD, 10.0);
        assertTrue(player.takeItem(food));
        String eaten = session.execute("吃 热干面");
        assertTrue(eaten.contains("恢复 4 格体力"), eaten);
        assertEquals(15.0, player.getStamina());
        assertTrue(player.findItem("热干面").isEmpty());
        assertTrue(session.execute("吃 热干面").contains("你没有携带"));
    }

    @Test
    void canteensRestockAnEmptyCounterOnlyEveryFiveSuccessfulMoves()
    {
        fresh();
        isolateTeachers();
        Room canteen = room("雅苑食堂");
        assertTrue(canteen.getItems().stream().anyMatch(i -> i.getKind() == Item.Kind.FOOD));
        canteen.removeItem("三明治");
        assertTrue(canteen.getItems().stream().noneMatch(i -> i.getKind() == Item.Kind.FOOD));
        safeMove("前往 北");
        safeMove("前往 南");
        safeMove("前往 北");
        safeMove("前往 南");
        assertTrue(canteen.getItems().stream().noneMatch(i -> i.getKind() == Item.Kind.FOOD));
        safeMove("前往 北");
        assertEquals(5, session.getStepsTaken());
        assertEquals(1, canteen.getItems().stream().filter(i -> i.getKind() == Item.Kind.FOOD).count());
        for(int i = 0; i < 5; i++) { safeMove(i % 2 == 0 ? "回退" : "前往 北"); }
        assertEquals(1, canteen.getItems().stream().filter(i -> i.getKind() == Item.Kind.FOOD).count());
    }

    @Test
    void bagAddsCapacityOnlyWhileCarriedAndDroppingCannotCauseOverweight()
    {
        fresh();
        Item bag = new Item("书包", "测试书包", 0.8, Item.Kind.BAG, 5.0);
        player.getCurrentRoom().addItem(bag);
        session.execute("拾取 书包");
        assertEquals(10.0, player.getCarryingCapacity(), 1e-9);
        assertTrue(session.execute("丢弃 书包").contains("失去书包的容量加成"));
        assertEquals(5.0, player.getCarryingCapacity(), 1e-9);
        session.execute("拾取 书包");
        assertTrue(player.takeItem(new Item("测试重物", "占位", 8.0)));
        String result = session.execute("丢弃 书包");
        assertTrue(result.contains("超重"), result);
        assertTrue(player.findItem("书包").isPresent());
        assertEquals(10.0, player.getCarryingCapacity(), 1e-9);
    }

    @Test
    void threeComponentTriplesAutoAssembleThreeComputersAndWin()
    {
        fresh();
        player.increaseCarryingCapacity(50.0);
        for(int n = 1; n <= 3; n++)
        {
            for(Item.Kind kind : new Item.Kind[] {Item.Kind.BATTERY, Item.Kind.MAINBOARD, Item.Kind.MONITOR})
            {
                String name = kind == Item.Kind.BATTERY ? "电池" : kind == Item.Kind.MAINBOARD ? "主板" : "显示器";
                double w = kind == Item.Kind.BATTERY ? 1.0 : kind == Item.Kind.MAINBOARD ? 0.5 : 2.0;
                player.getCurrentRoom().addItem(new Item(name, "测试零件", w, kind, 0.0));
                session.execute("拾取 " + name);
            }
            assertEquals(n, player.getComputersBuilt());
        }
        assertTrue(session.isWon());
        assertEquals(3, player.getComputersBuilt());
        assertEquals(3, player.getInventory().stream().filter(i -> i.getKind() == Item.Kind.COMPUTER).count());
        assertTrue(player.getInventory().stream().noneMatch(i -> i.getKind() == Item.Kind.BATTERY));
        assertEquals(7.5, player.getInventoryWeight(), 1e-9);
        assertTrue(session.execute("查看").contains("本局已结束"));
    }

    @Test
    void nonMoveCommandsDoNotMoveTeachersButEachWalkDoes()
    {
        fresh();
        isolateTeachers();
        Teacher a = session.getTeachers().get(0);
        Teacher b = session.getTeachers().get(1);
        Room a0 = a.getCurrentRoom();
        Room b0 = b.getCurrentRoom();
        session.execute("查看");
        session.execute("拾取 地图");
        session.execute("物品");
        assertEquals(a0, a.getCurrentRoom());
        assertEquals(b0, b.getCurrentRoom());
        Room playerAfterMove = player.getCurrentRoom().getExit("north");
        int distanceA = distance(a0, playerAfterMove);
        int distanceB = distance(b0, playerAfterMove);
        assertTrue(distanceA > 1 && distanceB > 1);
        session.execute("前往 北");
        assertTrue(a0.getExitDirections().stream().anyMatch(d -> a0.getExit(d) == a.getCurrentRoom()));
        assertTrue(b0.getExitDirections().stream().anyMatch(d -> b0.getExit(d) == b.getCurrentRoom()));
        assertNotEquals(a0, a.getCurrentRoom());
        assertNotEquals(b0, b.getCurrentRoom());
        // 每个老师都在所有合法出口中选择离玩家更近的一步，到玩家的图距离严格减少恰好 1。
        assertEquals(distanceA - 1, distance(a.getCurrentRoom(), playerAfterMove));
        assertEquals(distanceB - 1, distance(b.getCurrentRoom(), playerAfterMove));
    }

    @Test
    void walkingIntoTeacherIsCaughtAndShieldBlocksOneCapture()
    {
        fresh();
        Teacher t = session.getTeachers().get(0);
        t.relocate(room("厚德楼"));
        String hit = session.execute("前往 北");
        assertTrue(hit.contains("被老师抓住了"), hit);
        assertTrue(session.isCaught());
        assertTrue(session.execute("查看").contains("本局已结束"));

        fresh();
        isolateTeachers();
        t = session.getTeachers().get(0);
        t.relocate(room("厚德楼"));
        player.addShield();
        String blocked = session.execute("前往 北");
        assertTrue(blocked.contains("护盾挡下了老师"), blocked);
        assertFalse(session.isCaught());
        assertEquals("南院南门（卓越门）", player.getCurrentRoom().getShortDescription());
        assertEquals(0, player.getShieldCount());
        assertEquals(15.0, player.getStamina());
    }

    @Test
    void teacherWalkingIntoCampusGateIsBlockedByShieldAndRetreats()
    {
        fresh();
        isolateTeachers();
        Teacher guard = session.getTeachers().get(0);
        Teacher far = session.getTeachers().get(1);
        guard.relocate(room("雅苑食堂"));
        far.relocate(room("东院南门"));
        player.moveTo(room("鉴湖"));
        player.addShield();
        // 鉴湖 -> 东到鉴湖大门；雅苑食堂只有一个南出口，老师必然走到鉴湖大门。
        String result = session.execute("前往 东");
        assertTrue(result.contains("护盾碎裂"), result);
        assertFalse(session.isCaught());
        assertEquals(0, player.getShieldCount());
        assertEquals("雅苑食堂", guard.getCurrentRoom().getShortDescription());
        assertNotEquals(player.getCurrentRoom(), guard.getCurrentRoom());
    }

    @Test
    void portalFindsFarRoomWatchFreezesAndLureBellMovesBothTeachers()
    {
        fresh();
        isolateTeachers();
        Teacher a = session.getTeachers().get(0);
        Teacher b = session.getTeachers().get(1);
        Room a0 = a.getCurrentRoom();
        Room b0 = b.getCurrentRoom();
        assertTrue(player.takeItem(new Item("传送门", "测试", 1.5, Item.Kind.PORTAL, 0)));
        String result = session.execute("使用 传送门");
        assertTrue(result.contains("传送门把你送到了"), result);
        assertEquals(15.0, player.getStamina());
        assertEquals(0, session.getStepsTaken());
        assertTrue(distance(player.getCurrentRoom(), a0) >= 2);
        assertTrue(distance(player.getCurrentRoom(), b0) >= 2);
        assertFalse(session.isCaught());
        isolateTeachers();
        Room a1 = a.getCurrentRoom();
        Room b1 = b.getCurrentRoom();
        assertTrue(player.takeItem(new Item("暂停怀表", "测试", 0.7, Item.Kind.WATCH, 0)));
        session.execute("使用 暂停怀表");
        Room here = player.getCurrentRoom();
        String exit = here.getExitDirections().iterator().next();
        Room target = here.getExit(exit);
        if(target == a.getCurrentRoom() || target == b.getCurrentRoom()) { target = null; }
        if(target != null)
        {
            String dir = null;
            for(String d : here.getExitDirections()) if(here.getExit(d) == target) dir = d;
            String moved = session.execute("前往 " + text(dir));
            assertTrue(moved.contains("暂停怀表生效"), moved);
            assertEquals(a1, a.getCurrentRoom());
            assertEquals(b1, b.getCurrentRoom());
            player.takeItem(new Item("调虎离山铃", "测试", 1.1, Item.Kind.LURE_BELL, 0));
            session.execute("使用 调虎离山铃");
            assertTrue(distance(player.getCurrentRoom(), a.getCurrentRoom()) >= 3);
            assertTrue(distance(player.getCurrentRoom(), b.getCurrentRoom()) >= 3);
            assertNotEquals(a.getCurrentRoom(), b.getCurrentRoom());
        }
    }

    private static String text(String dir)
    {
        return switch(dir) { case "north" -> "北"; case "south" -> "南"; case "east" -> "东"; default -> "西"; };
    }

    @Test
    void sixRemainingMagicItemsHaveWeightsAndDistinctEffects()
    {
        fresh();
        player.increaseCarryingCapacity(20.0);
        player.consumeMoveStamina();
        player.consumeMoveStamina();
        assertTrue(player.takeItem(new Item("回神香囊", "测试", 0.4, Item.Kind.TONIC, 0)));
        assertTrue(session.execute("使用 回神香囊").contains("15 / 15"));
        assertEquals(15.0, player.getStamina());
        assertTrue(player.takeItem(new Item("轻身羽毛", "测试", 0.3, Item.Kind.FEATHER, 0)));
        assertTrue(session.execute("使用 轻身羽毛").contains("5次"));
        assertEquals(5, player.getFeatherMoves());
        assertTrue(session.execute("使用 寻物罗盘").contains("你没有携带"));
        assertTrue(player.takeItem(new Item("寻物罗盘", "测试", 0.5, Item.Kind.COMPASS, 0)));
        session.execute("使用 寻物罗盘");
        assertTrue(session.isCompassActive());
        int before = player.getInventory().size();
        assertTrue(player.takeItem(new Item("百宝零件盒", "测试", 1.2, Item.Kind.PARTS_BOX, 0)));
        String box = session.execute("使用 百宝零件盒");
        assertTrue(box.contains("百宝零件盒里开出了"), box);
        long components = player.getInventory().stream().filter(i -> i.getKind() == Item.Kind.BATTERY
                || i.getKind() == Item.Kind.MAINBOARD || i.getKind() == Item.Kind.MONITOR).count();
        assertEquals(1, components);
        assertEquals(before + 1, player.getInventory().size());
        assertTrue(player.takeItem(new Item("护盾", "测试", 1.0, Item.Kind.SHIELD, 0)));
        assertTrue(session.execute("使用 护盾").contains("自动抵挡"));
        assertTrue(session.execute("使用 不存在").contains("你没有携带"));
        assertTrue(session.execute("使用").contains("要使用什么"));
    }
}
