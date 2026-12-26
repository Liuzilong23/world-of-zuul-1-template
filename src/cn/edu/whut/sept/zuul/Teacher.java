package cn.edu.whut.sept.zuul;

import java.util.Objects;

/**
 * 在校园地图上巡查的老师。每次玩家成功走一步，老师沿一个合法出口走一步。
 */
final class Teacher
{
    /** 用于地图标记的短名。 */
    private final String name;
    /** 当前所在房间。 */
    private Room currentRoom;
    /** 正常移动前所在房间，用于护盾抵挡后的退回。 */
    private Room previousRoom;

    /**
     * 创建老师。
     *
     * @param name 名称
     * @param room 初始房间
     */
    Teacher(String name, Room room)
    {
        this.name = Objects.requireNonNull(name);
        this.currentRoom = Objects.requireNonNull(room);
        this.previousRoom = room;
    }

    /** @return 名称 */
    String getName()
    {
        return name;
    }

    /** @return 当前房间 */
    Room getCurrentRoom()
    {
        return currentRoom;
    }

    /** @return 上一步所在房间 */
    Room getPreviousRoom()
    {
        return previousRoom;
    }

    /**
     * 正常巡逻一步。
     *
     * @param next 下一房间
     */
    void moveTo(Room next)
    {
        previousRoom = currentRoom;
        currentRoom = Objects.requireNonNull(next);
    }

    /**
     * 由魔法直接搬走，重置退回位置以当前所在地为准。
     *
     * @param destination 新位置
     */
    void relocate(Room destination)
    {
        currentRoom = Objects.requireNonNull(destination);
        previousRoom = destination;
    }

    /**
     * 被护盾挡下后回到上一步；若上一步不安全则原地。
     *
     * @param forbidden 玩家所在房间
     */
    void retreatFrom(Room forbidden)
    {
        if(previousRoom != null && previousRoom != forbidden)
        {
            currentRoom = previousRoom;
        }
    }
}
