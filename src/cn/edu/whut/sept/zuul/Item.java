package cn.edu.whut.sept.zuul;

import java.util.Locale;

/**
 * 表示可以放在房间中或由玩家携带的物件。
 *
 * <p>物件是带名称、描述和重量的不可变值对象。名称用于输入命令时定位物件，
 * 描述用于向玩家解释物件，重量以千克为单位并参与房间总重和玩家负重计算。
 * 物件本身不关心自己位于房间还是背包中，位置的改变由 {@link Room} 和
 * {@link Player} 协作完成。</p>
 *
 * @since 2.0
 */
public final class Item
{
    /**
     * 物件在增强版校园游戏中的用途。原有物件默认是 {@link #RELIC}。
     */
    public enum Kind
    {
        /** 普通纪念物，没有特殊效果。 */
        RELIC,
        /** 可在校园中吃掉的普通食物。 */
        FOOD,
        /** 增加负重的书包。 */
        BAG,
        /** 魔法饼干，保留原 -/+ 负重扩容效果。 */
        COOKIE,
        /** 电脑电池零件。 */
        BATTERY,
        /** 电脑主板零件。 */
        MAINBOARD,
        /** 电脑显示器零件。 */
        MONITOR,
        /** 自动合成的成品电脑。 */
        COMPUTER,
        /** 传送到远离老师地点的魔法门。 */
        PORTAL,
        /** 自动抵消一次捕捉的护盾。 */
        SHIELD,
        /** 让老师停一回合的暂停怀表。 */
        WATCH,
        /** 把两位老师引开的铃铛。 */
        LURE_BELL,
        /** 显示全部剩余电脑零件的寻物罗盘。 */
        COMPASS,
        /** 随机开出一种缺失零件的百宝盒。 */
        PARTS_BOX,
        /** 回复满体力的魔药香囊。 */
        TONIC,
        /** 五步不耗体力的羽毛。 */
        FEATHER
    }

    /** 物件名称，同一位置内的名称查找不区分大小写。 */
    private final String name;

    /** 向玩家展示的英文描述。 */
    private final String description;

    /** 物件重量，单位为千克，必须为正的有限数。 */
    private final double weight;

    /** 物件用途。 */
    private final Kind kind;

    /** 用途数值：食物恢复量、书包容量奖励等。 */
    private final double effectValue;

    /**
     * 创建一个不可变物件。
     *
     * @param name 非空物件名称
     * @param description 非空物件描述
     * @param weight 正的有限重量，单位为千克
     * @throws IllegalArgumentException 当名称或描述为空，或重量不是正有限数时抛出
     */
    public Item(String name, String description, double weight)
    {
        this(name, description, weight, Kind.RELIC, 0.0);
    }

    /**
     * 创建具有校园增强玩法效果的物件。
     *
     * @param name 非空名称
     * @param description 非空描述
     * @param weight 正的有限重量
     * @param kind 用途
     * @param effectValue 用途数值，没有数值时为 0
     */
    public Item(String name, String description, double weight, Kind kind, double effectValue)
    {
        if(name == null || name.trim().isEmpty())
        {
            throw new IllegalArgumentException("Item name must not be blank.");
        }
        if(description == null || description.trim().isEmpty())
        {
            throw new IllegalArgumentException("Item description must not be blank.");
        }
        if(!Double.isFinite(weight) || weight <= 0.0)
        {
            throw new IllegalArgumentException("Item weight must be a positive finite number.");
        }
        this.name = name.trim();
        this.description = description.trim();
        this.weight = weight;
        this.kind = java.util.Objects.requireNonNull(kind, "kind must not be null");
        this.effectValue = effectValue;
    }

    /**
     * 返回物件名称。
     *
     * @return 物件名称
     */
    public String getName()
    {
        return name;
    }

    /**
     * 返回物件描述。
     *
     * @return 英文描述文本
     */
    public String getDescription()
    {
        return description;
    }

    /**
     * 返回物件重量。
     *
     * @return 正的重量值，单位千克
     */
    public double getWeight()
    {
        return weight;
    }

    /**
     * 返回物件的校园玩法用途。
     *
     * @return 物件用途
     */
    public Kind getKind()
    {
        return kind;
    }

    /**
     * 返回效果数值，例如食物恢复量或书包容量奖励。
     *
     * @return 效果数值
     */
    public double getEffectValue()
    {
        return effectValue;
    }

    /**
     * 生成供房间和库存列表展示的单行说明。
     *
     * @return 形如 {@code cookie - a magic cookie (0.2 kg)} 的文本
     */
    @Override
    public String toString()
    {
        return String.format(Locale.ROOT, "%s - %s (%.1f kg)", name, description, weight);
    }
}
