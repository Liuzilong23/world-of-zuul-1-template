package cn.edu.whut.sept.zuul;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 表示参与游戏的玩家，集中保存位置、移动历史、随身物件和负重限制。
 *
 * <p>玩家从起始房间出发，每次成功移动时旧房间被压入历史栈，因此
 * {@link #goBack()} 可以逐层回退到此前访问过的房间。随身物件总重量不得超过
 * {@link #getCarryingCapacity()}；吃掉魔法饼干后通过
 * {@link #increaseCarryingCapacity(double)} 永久提高上限。</p>
 *
 * @since 2.0
 */
public class Player
{
    /** 比较浮点重量时允许的极小误差，避免十进制小数累加造成误判。 */
    private static final double WEIGHT_TOLERANCE = 1.0e-9;

    /** 玩家名称。 */
    private final String name;

    /** 玩家当前所在房间。 */
    private Room currentRoom;

    /** 当前负重上限，单位为千克。 */
    private double carryingCapacity;

    /** 玩家随身携带的物件，按拾取顺序保存并允许重复名称。 */
    private final List<Item> inventory = new ArrayList<>();

    /** 访问过的房间栈，栈顶是最近一次离开的房间。 */
    private final Deque<Room> previousRooms = new ArrayDeque<>();

    /**
     * 在指定起始房间创建玩家。
     *
     * @param name 非空玩家名称
     * @param startRoom 起始房间，不能为 {@code null}
     * @param carryingCapacity 初始负重上限，必须为正的有限数
     * @throws IllegalArgumentException 当名称或容量不合法时抛出
     * @throws NullPointerException 当起始房间为 {@code null} 时抛出
     */
    public Player(String name, Room startRoom, double carryingCapacity)
    {
        if(name == null || name.trim().isEmpty())
        {
            throw new IllegalArgumentException("Player name must not be blank.");
        }
        if(!Double.isFinite(carryingCapacity) || carryingCapacity <= 0.0)
        {
            throw new IllegalArgumentException("Carrying capacity must be a positive finite number.");
        }
        this.name = name.trim();
        this.currentRoom = Objects.requireNonNull(startRoom, "startRoom must not be null");
        this.carryingCapacity = carryingCapacity;
    }

    /**
     * 返回玩家名称。
     *
     * @return 玩家名称
     */
    public String getName()
    {
        return name;
    }

    /**
     * 返回玩家当前所在房间。
     *
     * @return 当前房间
     */
    public Room getCurrentRoom()
    {
        return currentRoom;
    }

    /**
     * 返回当前负重上限。
     *
     * @return 负重上限，单位千克
     */
    public double getCarryingCapacity()
    {
        return carryingCapacity;
    }

    /**
     * 返回玩家当前随身携带的物件。
     *
     * @return 不可修改的库存视图，顺序与拾取顺序一致
     */
    public List<Item> getInventory()
    {
        return List.copyOf(inventory);
    }

    /**
     * 计算随身所有物件的总重量。
     *
     * @return 库存总重，单位千克
     */
    public double getInventoryWeight()
    {
        double total = 0.0;
        for(Item item : inventory)
        {
            total += item.getWeight();
        }
        return total;
    }

    /**
     * 计算在不超重的前提下还能携带的重量。
     *
     * @return 剩余容量，单位千克；库存为空时等于负重上限
     */
    public double getRemainingCapacity()
    {
        return Math.max(0.0, carryingCapacity - getInventoryWeight());
    }

    /**
     * 判断继续拾取某个物件后是否仍不超过负重上限。
     *
     * @param item 待判断的物件，{@code null} 视为不可携带
     * @return 总重不超过上限时返回 {@code true}
     */
    public boolean canCarry(Item item)
    {
        return item != null
                && getInventoryWeight() + item.getWeight() <= carryingCapacity + WEIGHT_TOLERANCE;
    }

    /**
     * 尝试将一个物件放入背包。
     *
     * @param item 待携带的物件
     * @return 成功放入返回 {@code true}；物件为空或超重时返回 {@code false} 且库存不变
     */
    public boolean takeItem(Item item)
    {
        if(!canCarry(item))
        {
            return false;
        }
        inventory.add(item);
        return true;
    }

    /**
     * 按名称查找随身物件，不区分大小写。
     *
     * @param itemName 要查找的名称，可以为 {@code null}
     * @return 找到的第一个匹配物件；未找到时返回空 {@link Optional}
     */
    public Optional<Item> findItem(String itemName)
    {
        if(itemName == null)
        {
            return Optional.empty();
        }
        for(Item item : inventory)
        {
            if(item.getName().equalsIgnoreCase(itemName))
            {
                return Optional.of(item);
            }
        }
        return Optional.empty();
    }

    /**
     * 按名称丢出一个随身物件。
     *
     * @param itemName 要丢出的物件名称，不区分大小写
     * @return 被移出的物件；未持有时返回 {@code null}
     */
    public Item dropItem(String itemName)
    {
        Optional<Item> found = findItem(itemName);
        if(found.isEmpty())
        {
            return null;
        }
        Item item = found.get();
        inventory.remove(item);
        return item;
    }

    /**
     * 一次移出全部随身物件。
     *
     * @return 被移出的物件列表快照；原库存清空
     */
    public List<Item> dropAllItems()
    {
        List<Item> removed = List.copyOf(inventory);
        inventory.clear();
        return removed;
    }

    /**
     * 永久提高负重上限。
     *
     * @param amount 增加量，必须为正的有限数
     * @return 增加后的负重上限
     * @throws IllegalArgumentException 当增加量不合法时抛出
     */
    public double increaseCarryingCapacity(double amount)
    {
        if(!Double.isFinite(amount) || amount <= 0.0)
        {
            throw new IllegalArgumentException("Capacity increase must be a positive finite number.");
        }
        carryingCapacity += amount;
        return carryingCapacity;
    }

    /**
     * 把当前房间记入历史并移动到目标房间。
     *
     * @param nextRoom 要进入的房间，不能为 {@code null}
     * @throws NullPointerException 当目标房间为 {@code null} 时抛出
     */
    public void moveTo(Room nextRoom)
    {
        Objects.requireNonNull(nextRoom, "nextRoom must not be null");
        previousRooms.push(currentRoom);
        currentRoom = nextRoom;
    }

    /**
     * 判断是否还有可以返回的上一个房间。
     *
     * @return 历史栈非空时返回 {@code true}
     */
    public boolean canGoBack()
    {
        return !previousRooms.isEmpty();
    }

    /**
     * 沿访问历史返回上一个房间。
     *
     * @return 返回后的房间；没有历史可退时返回 {@code null} 且位置不变
     */
    public Room goBack()
    {
        if(previousRooms.isEmpty())
        {
            return null;
        }
        currentRoom = previousRooms.pop();
        return currentRoom;
    }
}
