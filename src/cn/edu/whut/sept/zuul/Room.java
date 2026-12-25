package cn.edu.whut.sept.zuul;

import java.util.Set;
import java.util.HashMap;

/**
 * 表示游戏地图中的一个房间。
 *
 * <p>房间保存一段短描述、各方向对应的相邻房间，以及位于房间内的物件。
 * 出口用方向单词到另一个 {@code Room} 的映射表示，因此房间之间通过对象
 * 引用构成可双向通行的地图；房间本身不负责决定玩家是否允许移动。</p>
 *
 * @author Michael Kölling and David J. Barnes
 * @version 1.0
 */
public class Room
{
    /** 房间的简短描述，用于拼接“You are ...”格式的完整说明。 */
    private String description;

    /** 出口方向到目标房间的映射；方向为小写英文单词。 */
    private HashMap<String, Room> exits;

    /**
     * 创建一个没有出口、没有物件的房间。
     *
     * @param description 房间的简短描述
     */
    public Room(String description)
    {
        this.description = description;
        exits = new HashMap<>();
    }

    /**
     * 为一个方向设置相邻房间；已有同方向出口时会被覆盖。
     *
     * @param direction 出口方向单词
     * @param neighbor 该方向通向的房间
     */
    public void setExit(String direction, Room neighbor)
    {
        exits.put(direction, neighbor);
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
     * @return 由所在位置描述和出口列表组成的字符串
     */
    public String getLongDescription()
    {
        return "You are " + description + ".\n" + getExitString();
    }

    /**
     * 将全部出口方向拼接为易读字符串。
     *
     * @return 以 {@code Exits:} 开头、方向以空格分隔的文本
     */
    private String getExitString()
    {
        String returnString = "Exits:";
        Set<String> keys = exits.keySet();
        for(String exit : keys) {
            // 逐项追加当前出口方向。
            returnString += " " + exit;
        }
        return returnString;
    }

    /**
     * 按方向查找相邻房间。
     *
     * @param direction 要查询的出口方向
     * @return 对应方向的相邻房间；该方向没有出口时返回 {@code null}
     */
    public Room getExit(String direction)
    {
        return exits.get(direction);
    }
}

