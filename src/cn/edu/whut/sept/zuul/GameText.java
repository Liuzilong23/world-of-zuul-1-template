package cn.edu.whut.sept.zuul;

import java.util.Locale;

/**
 * 集中提供游戏面向用户的文本，支持英文与简体中文两种语言。
 *
 * <p>{@link #ENGLISH} 保留原始模板输出，供 {@link Main} 控制台、既有测试及
 * {@link Game} 默认构造器使用；{@link #CHINESE} 为图形汉化版提供完整的房间、
 * 物件、提示、清单与帮助文本，同时接受中文命令别名并映射到内部规范命令词。
 * 游戏状态、命令词协议与领域规则不随语言改变。</p>
 *
 * @since 2.2
 */
public final class GameText
{
    /** 原始英文文本。 */
    public static final GameText ENGLISH = new GameText(false);

    /** 简体中文文本。 */
    public static final GameText CHINESE = new GameText(true);

    /** 当前实例是否使用简体中文。 */
    private final boolean chinese;

    /**
     * 创建指定语言的文本提供者。
     *
     * @param chinese {@code true} 表示简体中文，{@code false} 表示英文
     */
    private GameText(boolean chinese)
    {
        this.chinese = chinese;
    }

    /**
     * 判断是否为简体中文文本。
     *
     * @return 中文返回 {@code true}
     */
    public boolean isChinese()
    {
        return chinese;
    }

    /**
     * 按当前语言在两个文本中选择。
     *
     * @param english 英文文本
     * @param chineseText 中文文本
     * @return 当前语言对应的文本
     */
    private String choose(String english, String chineseText)
    {
        return chinese ? chineseText : english;
    }

    /**
     * 按当前语言格式化带参数模板。
     *
     * @param englishFormat 英文格式模板
     * @param chineseFormat 中文格式模板
     * @param args 格式参数
     * @return 格式化后的文本
     */
    private String format(String englishFormat, String chineseFormat, Object... args)
    {
        return String.format(Locale.ROOT, chinese ? chineseFormat : englishFormat, args);
    }

    // ---------- 固定提示 ----------

    /**
     * 返回退出时的告别语。
     *
     * @return 退出时的告别语
     */
    public String farewell()
    {
        return choose("Thank you for playing.  Good bye.", "感谢游玩，再见！");
    }

    /**
     * 返回欢迎标题。
     *
     * @return 欢迎标题
     */
    public String welcomeTitle()
    {
        return choose("Welcome to the World of Zuul!", "欢迎来到 World of Zuul！");
    }

    /**
     * 返回欢迎副标题。
     *
     * @return 欢迎副标题
     */
    public String welcomeSubtitle()
    {
        return choose("World of Zuul is a new, incredibly boring adventure game.",
                "World of Zuul 是一款全新而奇妙的无聊冒险游戏。");
    }

    /**
     * 返回使用帮助的提示。
     *
     * @return 使用帮助的提示
     */
    public String welcomeHint()
    {
        return choose("Type 'help' if you need help.", "需要帮助时，请输入“帮助”。");
    }

    /**
     * 返回未知命令提示。
     *
     * @return 未知命令提示
     */
    public String unknownCommand()
    {
        return choose("I don't know what you mean...", "我不明白你的意思……");
    }

    /**
     * 返回帮助界面的背景说明。
     *
     * @return 帮助界面的背景说明
     */
    public String helpStory()
    {
        return choose("You are lost. You are alone. You wander\naround at the university.",
                "你迷路了。你孤身一人，在校园里徘徊。");
    }

    /**
     * 返回帮助界面的命令列表标题。
     *
     * @return 帮助界面的命令列表标题
     */
    public String helpCommandsHeading()
    {
        return choose("Your command words are:", "你可以使用以下指令：");
    }

    /**
     * 返回当前语言下显示的命令行帮助列表，末尾保留两个空格和换行。
     *
     * @return 当前语言下显示的命令行帮助列表，末尾保留两个空格和换行
     */
    public String commandList()
    {
        return choose("help  go  quit  look  back  take  drop  items  eat  map  use  \n",
                "帮助  前往  退出  查看  回退  拾取  丢弃  物品  吃  地图  使用  \n");
    }

    /**
     * 返回 go 缺少方向参数时的提示。
     *
     * @return go 缺少方向参数时的提示
     */
    public String goWhere()
    {
        return choose("Go where?", "要去哪里？");
    }

    /**
     * 返回 go 方向不存在时的提示。
     *
     * @return go 方向不存在时的提示
     */
    public String noDoor()
    {
        return choose("There is no door!", "这个方向没有门！");
    }

    /**
     * 返回 quit 带多余参数时的提示。
     *
     * @return quit 带多余参数时的提示
     */
    public String quitWhat()
    {
        return choose("Quit what?", "退出什么？");
    }

    /**
     * 返回没有回退历史时的提示。
     *
     * @return 没有回退历史时的提示
     */
    public String noBack()
    {
        return choose("You are at the start of your journey. You cannot go back.",
                "你已经回到旅程的起点，无法继续回退。");
    }

    /**
     * 返回 take 缺少物品参数时的提示。
     *
     * @return take 缺少物品参数时的提示
     */
    public String takeWhat()
    {
        return choose("Take what?", "要拾取什么？");
    }

    /**
     * 生成房间中没有指定物件的提示。
     *
     * @param itemName 用户输入的物品名称
     * @return 提示文本
     */
    public String noSuchItem(String itemName)
    {
        return choose("There is no " + itemName + " here.", "这里没有“" + itemName + "”。");
    }

    /**
     * 生成超重时带重量数值的提示。
     *
     * @param name 物品显示名称
     * @param weight 物品重量
     * @param remaining 当前剩余容量
     * @return 提示文本
     */
    public String cannotCarry(String name, double weight, double remaining)
    {
        return format("You cannot carry the %s. It weighs %.1f kg, but only %.1f kg of capacity remains.",
                "你拿不动%s。它重 %.1f kg，但你只剩 %.1f kg 的负重容量。",
                name, weight, remaining);
    }

    /**
     * 生成成功拾取提示。
     *
     * @param name 物品显示名称
     * @return 提示文本
     */
    public String takeSuccess(String name)
    {
        return choose("You take the " + name + ".", "你拿起了" + name + "。");
    }

    /**
     * 返回 drop 缺少物品参数时的提示。
     *
     * @return drop 缺少物品参数时的提示
     */
    public String dropWhat()
    {
        return choose("Drop what?", "要丢弃什么？");
    }

    /**
     * 返回背包为空时 drop all 的提示。
     *
     * @return 背包为空时 drop all 的提示
     */
    public String notCarryingAnything()
    {
        return choose("You are not carrying anything.", "你身上没有任何物品。");
    }

    /**
     * 返回 drop all 成功提示。
     *
     * @return drop all 成功提示
     */
    public String dropAllSuccess()
    {
        return choose("You drop all your items.", "你放下了所有物品。");
    }

    /**
     * 生成未携带指定物件的提示。
     *
     * @param name 物品名称
     * @return 提示文本
     */
    public String notCarrying(String name)
    {
        return choose("You are not carrying a " + name + ".", "你没有携带" + name + "。");
    }

    /**
     * 生成成功丢弃一个物件的提示。
     *
     * @param name 物品显示名称
     * @return 提示文本
     */
    public String dropSuccess(String name)
    {
        return choose("You drop the " + name + ".", "你放下了" + name + "。");
    }

    /**
     * 返回 items 中房间列表的标题。
     *
     * @return items 中房间列表的标题
     */
    public String itemsRoomHeading()
    {
        return choose("Items in the current room:", "当前房间里的物品：");
    }

    /**
     * 生成房间物件总重说明。
     *
     * @param weight 房间总重
     * @return 总重文本
     */
    public String roomTotalWeight(double weight)
    {
        return format("Room total weight: %.1f kg", "房间物品总重：%.1f kg", weight);
    }

    /**
     * 返回 items 中背包列表的标题。
     *
     * @return items 中背包列表的标题
     */
    public String itemsInventoryHeading()
    {
        return choose("Items you are carrying:", "你随身携带的物品：");
    }

    /**
     * 生成库存总重说明。
     *
     * @param weight 库存总重
     * @return 总重文本
     */
    public String inventoryTotalWeight(double weight)
    {
        return format("Inventory total weight: %.1f kg", "背包总重：%.1f kg", weight);
    }

    /**
     * 生成负重上限说明。
     *
     * @param capacity 当前负重上限
     * @return 容量文本
     */
    public String carryingCapacity(double capacity)
    {
        return format("Carrying capacity: %.1f kg", "负重上限：%.1f kg", capacity);
    }

    /**
     * 生成剩余容量说明。
     *
     * @param remaining 当前剩余容量
     * @return 剩余容量文本
     */
    public String remainingCapacity(double remaining)
    {
        return format("Remaining capacity: %.1f kg", "剩余容量：%.1f kg", remaining);
    }

    /**
     * 返回列表为空时的占位文字，保留两格缩进。
     *
     * @return 列表为空时的占位文字，保留两格缩进
     */
    public String noneInList()
    {
        return choose("  (none)", "  （无）");
    }

    /**
     * 返回 eat 缺少食物参数时的提示。
     *
     * @return eat 缺少食物参数时的提示
     */
    public String eatWhat()
    {
        return choose("Eat what?", "要吃什么？");
    }

    /**
     * 返回尝试吃魔法饼干以外物品时的提示。
     *
     * @return 尝试吃魔法饼干以外物品时的提示
     */
    public String onlyMagicCookie()
    {
        return choose("You can only eat the magic cookie.", "你只能吃魔法饼干。");
    }

    /**
     * 返回未携带魔法饼干时的提示。
     *
     * @return 未携带魔法饼干时的提示
     */
    public String noMagicCookie()
    {
        return choose("You do not have a magic cookie.", "你没有魔法饼干。");
    }

    /**
     * 生成吃掉魔法饼干后的提示。
     *
     * @param newCapacity 新的负重上限
     * @return 提示文本
     */
    public String eatCookieSuccess(double newCapacity)
    {
        return format("You eat the magic cookie. Your carrying capacity is now %.1f kg.",
                "你吃掉了魔法饼干。你的负重上限现在为 %.1f kg。", newCapacity);
    }

    // ---------- 世界数据 ----------

    /**
     * 返回玩家名称。
     *
     * @return 玩家名称
     */
    public String playerName()
    {
        return choose("Explorer", "探险者");
    }

    /**
     * 返回规范名 cookie 在当前语言下对应的魔法饼干名称。
     *
     * @return 规范名 cookie 在当前语言下对应的魔法饼干名称
     */
    public String magicCookieName()
    {
        return choose("cookie", "魔法饼干");
    }

    /**
     * 按规范标识返回本地化房间短描述。
     *
     * @param key outside、theater、pub、lab 或 office
     * @return 房间短描述
     */
    public String roomDescription(String key)
    {
        if(!chinese)
        {
            return switch(key)
            {
                case "outside" -> "outside the main entrance of the university";
                case "theater" -> "in a lecture theater";
                case "pub" -> "in the campus pub";
                case "lab" -> "in a computing lab";
                case "office" -> "in the computing admin office";
                default -> throw new IllegalArgumentException("Unknown room: " + key);
            };
        }
        return switch(key)
        {
            case "outside" -> "大学正门外";
            case "theater" -> "报告厅里";
            case "pub" -> "校园酒馆里";
            case "lab" -> "计算机实验室里";
            case "office" -> "计算机行政办公室里";
            default -> throw new IllegalArgumentException("Unknown room: " + key);
        };
    }

    /**
     * 按规范标识返回本地化物品名称，该名称同时用于命令拾取与显示。
     *
     * @param key map、notebook、sandwich、laptop、battery、printer 或 cookie
     * @return 物品名称
     */
    public String itemName(String key)
    {
        if(!chinese)
        {
            return key;
        }
        return switch(key)
        {
            case "map" -> "地图";
            case "notebook" -> "笔记本";
            case "sandwich" -> "三明治";
            case "laptop" -> "笔记本电脑";
            case "battery" -> "电池";
            case "printer" -> "打印机";
            case "cookie" -> "魔法饼干";
            default -> throw new IllegalArgumentException("Unknown item: " + key);
        };
    }

    /**
     * 按规范标识返回本地化物品描述。
     *
     * @param key 物品规范名称
     * @return 展示用描述
     */
    public String itemDescription(String key)
    {
        if(!chinese)
        {
            return switch(key)
            {
                case "map" -> "a worn campus map";
                case "notebook" -> "a lined notebook for lecture notes";
                case "sandwich" -> "a cheese sandwich";
                case "laptop" -> "a lab laptop";
                case "battery" -> "a spare laptop battery";
                case "printer" -> "a compact office printer";
                case "cookie" -> "a magic cookie that permanently increases carrying capacity";
                default -> throw new IllegalArgumentException("Unknown item: " + key);
            };
        }
        return switch(key)
        {
            case "map" -> "一张破旧的校园地图";
            case "notebook" -> "一本带横线的课堂笔记本";
            case "sandwich" -> "一个奶酪三明治";
            case "laptop" -> "一台实验室的笔记本电脑";
            case "battery" -> "一块备用笔记本电池";
            case "printer" -> "一台小巧的办公打印机";
            case "cookie" -> "一块能永久提升负重上限的魔法饼干";
            default -> throw new IllegalArgumentException("Unknown item: " + key);
        };
    }

    /**
     * 返回地图节点按房间创建顺序使用的短标签。
     *
     * @param index 0 为 outside，依次 theater、pub、lab、office
     * @return 地图短标签
     */
    public String mapLabel(int index)
    {
        String[] labels = chinese
                ? new String[] {"大学正门", "报告厅", "校园酒馆", "计算机实验室", "行政办公室"}
                : new String[] {"OUTSIDE", "THEATER", "CAMPUS PUB", "COMPUTING LAB", "ADMIN OFFICE"};
        if(index < 0 || index >= labels.length)
        {
            return "?";
        }
        return labels[index];
    }

    /**
     * 返回出口方向或方向按钮使用的本地化名称。
     *
     * @param direction 规范方向 north、east、south、west 或原英文方向
     * @return 英文原词或中文方向
     */
    public String directionName(String direction)
    {
        if(!chinese)
        {
            return direction;
        }
        return switch(direction)
        {
            case "north" -> "北";
            case "east" -> "东";
            case "south" -> "南";
            case "west" -> "西";
            default -> direction;
        };
    }

    // ---------- 文本界面框架 ----------

    /**
     * 生成房间完整说明的第一行。
     *
     * @param description 房间短描述
     * @return “You are ... .” 或“你位于……。”
     */
    public String youAre(String description)
    {
        return choose("You are " + description + ".", "你位于" + description + "。");
    }

    /**
     * 返回出口列表前缀。
     *
     * @return 出口列表前缀
     */
    public String exitsLabel()
    {
        return choose("Exits:", "出口：");
    }

    /**
     * 返回房间物件列表前缀。
     *
     * @return 房间物件列表前缀
     */
    public String itemsLabel()
    {
        return choose("Items:", "物品：");
    }

    /**
     * 返回空房间或空清单的显示文字。
     *
     * @return 空房间或空清单的显示文字
     */
    public String noItems()
    {
        return choose("Items: none", "物品：无");
    }

    /**
     * 返回地图标题。
     *
     * @return 地图标题
     */
    public String mapHeading()
    {
        return choose("C A M P U S   M A P", "校 园 地 图");
    }

    /**
     * 返回地图上当前房间的说明。
     *
     * @return 地图上当前房间的说明
     */
    public String youAreHere()
    {
        return choose("YOU ARE HERE", "当前位置");
    }

    // ---------- 中文命令别名规范化 ----------

    /**
     * 将用户输入的指令词规范化为内部英文命令词。
     *
     * <p>中文模式同时接受中文别名与原始英文命令词，英文模式原样返回。
     * 未知指令词保持原样，最终由 {@link CommandWords} 判定不合法。</p>
     *
     * @param word 已转为小写的原始指令词
     * @return 规范指令词
     */
    public String canonicalCommand(String word)
    {
        if(!chinese || word == null)
        {
            return word;
        }
        return switch(word)
        {
            case "帮助", "帮", "help" -> "help";
            case "前往", "去", "走", "移动", "go" -> "go";
            case "退出", "结束", "离开", "quit" -> "quit";
            case "查看", "看", "环顾", "look" -> "look";
            case "回退", "返回", "后退", "回去", "back" -> "back";
            case "拾取", "拿", "拿取", "捡起", "take" -> "take";
            case "丢弃", "丢", "放下", "扔", "扔掉", "drop" -> "drop";
            case "物品", "背包", "清单", "items" -> "items";
            case "吃", "食用", "eat" -> "eat";
            case "地图", "校园地图", "导览", "map" -> "map";
            case "使用", "用", "use" -> "use";
            default -> word;
        };
    }

    /**
     * 将 go 的方向参数规范化为内部 north/east/south/west。
     *
     * @param word 方向单词
     * @return 规范方向；无法识别时原样返回
     */
    public String canonicalDirection(String word)
    {
        if(!chinese || word == null)
        {
            return word;
        }
        return switch(word)
        {
            case "北", "北边", "北面", "北方", "向北", "north" -> "north";
            case "东", "东边", "东面", "东方", "向东", "east" -> "east";
            case "南", "南边", "南面", "南方", "向南", "south" -> "south";
            case "西", "西边", "西面", "西方", "向西", "west" -> "west";
            default -> word;
        };
    }

    /**
     * 将 drop 的“全部”参数规范化为内部 all。
     *
     * @param word 第二个单词
     * @return all 或原参数
     */
    public String canonicalDropArgument(String word)
    {
        if(!chinese)
        {
            return word;
        }
        return switch(word)
        {
            case "全部", "所有", "一切", "全都", "all" -> "all";
            default -> word;
        };
    }

    /**
     * 判断第二个单词是否指向魔法饼干，兼容中英文名称与简称“饼干”。
     *
     * @param word 用户输入的食物名称
     * @return 是魔法饼干时返回 {@code true}
     */
    public boolean isMagicCookieName(String word)
    {
        if(word == null)
        {
            return false;
        }
        if(!chinese)
        {
            return "cookie".equalsIgnoreCase(word);
        }
        return "魔法饼干".equals(word) || "饼干".equals(word) || "cookie".equalsIgnoreCase(word);
    }
}
