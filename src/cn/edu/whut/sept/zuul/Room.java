package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * 表示游戏地图中的一个房间。
 *
 * <p>房间保存一段短描述、各方向对应的相邻房间，以及位于房间内的物件。
 * 出口使用方向到 {@code Room} 的有序映射保存，物件使用列表保存，因此同一房间
 * 可以存放任意数量的物件或同名物品。房间只管理自身状态，玩家位置与负重规则由
 * {@link Player} 负责，命令交互由 {@link Game} 协调。</p>
 *
 * @author Michael Kölling and David J. Barnes
 * @version 2.0
 */
public class Room
{
    /** 房间的简短描述，用于生成“You are ...”格式的完整说明。 */
    private final String description;

    /** 出口方向到目标房间的有序映射，保证帮助输出顺序稳定。 */
    private final Map<String, Room> exits;

    /** 当前位于房间内的物件，允许重复添加同类物件。 */
    private final List<Item> items;

    /** 当前房间使用的界面语言，用于生成位置、出口和物品标题。 */
    private final GameText text;

    /** 可选的校园地标背景说明；旧版房间没有附加说明时为空串。 */
    private final String lore;

    /**
     * 创建一个没有出口、没有物件的房间。
     *
     * @param description 非空房间描述
     * @throws IllegalArgumentException 当描述为空白字符串时抛出
     */
    public Room(String description)
    {
        this(description, GameText.ENGLISH);
    }

    /**
     * 创建使用指定语言的房间。
     *
     * @param description 非空房间描述
     * @param text 输出文本语言，不能为 {@code null}
     * @throws IllegalArgumentException 当描述为空白字符串时抛出
     * @throws NullPointerException 当语言对象为 {@code null} 时抛出
     */
    public Room(String description, GameText text)
    {
        this(description, text, "");
    }

    /**
     * 创建带校园地标说明的房间。
     *
     * @param description 非空房间描述
     * @param text 输出文本语言，不能为 {@code null}
     * @param lore 地标背景说明；{@code null} 按空串处理
     * @throws IllegalArgumentException 当描述为空白字符串时抛出
     * @throws NullPointerException 当语言对象为 {@code null} 时抛出
     */
    public Room(String description, GameText text, String lore)
    {
        if(description == null || description.trim().isEmpty())
        {
            throw new IllegalArgumentException("Room description must not be blank.");
        }
        this.text = Objects.requireNonNull(text, "text must not be null");
        this.description = description.trim();
        this.lore = lore == null ? "" : lore.trim();
        exits = new LinkedHashMap<>();
        items = new ArrayList<>();
    }

    /**
     * 为一个方向设置相邻房间；已有同方向出口时会被覆盖。
     *
     * @param direction 非空出口方向，保存前统一转为小写
     * @param neighbor 该方向通向的房间，不能为 {@code null}
     * @throws IllegalArgumentException 当方向为空时抛出
     * @throws NullPointerException 当目标房间为 {@code null} 时抛出
     */
    public void setExit(String direction, Room neighbor)
    {
        if(direction == null || direction.trim().isEmpty())
        {
            throw new IllegalArgumentException("Exit direction must not be blank.");
        }
        Objects.requireNonNull(neighbor, "neighbor must not be null");
        exits.put(direction.trim().toLowerCase(Locale.ROOT), neighbor);
    }

    /**
     * 返回房间的简短描述。
     *
     * @return 创建房间时提供的描述文本
     */
    public String getShortDescription()
    {
        return description;
    }

    /**
     * 生成用于展示给玩家的房间完整说明。
     *
     * <p>说明依次包含所在位置、出口列表，以及房间内每个物件的名称、描述和重量。
     * 没有物件时明确显示 {@code Items: none}。</p>
     *
     * @return 房间位置、出口与物件信息组成的多行文本
     */
    public String getLongDescription()
    {
        String introduction = lore.isEmpty() ? "" : lore + "\n";
        return text.youAre(description) + "\n" + introduction + getExitString() + "\n" + getItemString();
    }

    /**
     * 返回房间的地标背景说明。
     *
     * @return 说明文字；无附加说明时为空串
     */
    public String getLore()
    {
        return lore;
    }

    /**
     * 将全部出口方向拼接为易读字符串。
     *
     * @return 以 {@code Exits:} 开头、方向以空格分隔的文本
     */
    private String getExitString()
    {
        StringBuilder result = new StringBuilder(text.exitsLabel());
        for(String exit : exits.keySet())
        {
            // 每个方向前保留一个空格，与原样例输出格式一致。
            result.append(' ').append(text.directionName(exit));
        }
        return result.toString();
    }

    /**
     * 将房间内全部物件格式化为多行说明。
     *
     * @return 有物件时每行一个物件，没有物件时返回 {@code Items: none}
     */
    private String getItemString()
    {
        if(items.isEmpty())
        {
            return text.noItems();
        }
        StringBuilder result = new StringBuilder(text.itemsLabel());
        for(Item item : items)
        {
            result.append("\n  ").append(item);
        }
        return result.toString();
    }

    /**
     * 按方向查找相邻房间，方向比较不区分大小写。
     *
     * @param direction 要查询的出口方向，可以为 {@code null}
     * @return 对应方向的相邻房间；该方向没有出口时返回 {@code null}
     */
    public Room getExit(String direction)
    {
        if(direction == null)
        {
            return null;
        }
        return exits.get(direction.trim().toLowerCase(Locale.ROOT));
    }

    /**
     * 返回当前房间全部出口方向的只读副本。
     *
     * <p>结果保留出口的添加顺序，供图形界面展示可选方向或其它调用者遍历；
     * 修改返回集合不会影响房间自身。</p>
     *
     * @return 出口方向单词的不可修改有序集合
     */
    public Set<String> getExitDirections()
    {
        return Collections.unmodifiableSet(new LinkedHashSet<>(exits.keySet()));
    }

    /**
     * 将一个物件放入房间。
     *
     * @param item 要添加的物件，不能为 {@code null}
     * @throws NullPointerException 当物件为 {@code null} 时抛出
     */
    public void addItem(Item item)
    {
        items.add(Objects.requireNonNull(item, "item must not be null"));
    }

    /**
     * 按名称查找房间内的第一个匹配物件。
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
        for(Item item : items)
        {
            if(item.getName().equalsIgnoreCase(itemName))
            {
                return Optional.of(item);
            }
        }
        return Optional.empty();
    }

    /**
     * 按名称移出房间内的第一个匹配物件。
     *
     * @param itemName 要移出的物件名称，不区分大小写
     * @return 被移出的物件；未找到时返回 {@code null} 且房间不变
     */
    public Item removeItem(String itemName)
    {
        Optional<Item> found = findItem(itemName);
        if(found.isEmpty())
        {
            return null;
        }
        Item item = found.get();
        items.remove(item);
        return item;
    }

    /**
     * 返回当前房间中的全部物件。
     *
     * @return 不可修改的物件列表快照，按放入顺序排列
     */
    public List<Item> getItems()
    {
        return List.copyOf(items);
    }

    /**
     * 计算房间内全部物件的总重量。
     *
     * @return 房间物件总重，单位千克
     */
    public double getTotalWeight()
    {
        double total = 0.0;
        for(Item item : items)
        {
            total += item.getWeight();
        }
        return total;
    }
}
