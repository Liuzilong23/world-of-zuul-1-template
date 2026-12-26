package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

/**
 * 依据武汉理工大学校园命名方案整理的南湖、鉴湖、马房山三校区文字世界。
 *
 * <p>空间是用于文字探索的简化示意图，不是测绘地图或导航产品。官方现行称谓中，
 * 鉴湖校区属于南湖校区北院（原鉴湖教学区）；本类保留“鉴湖校区”这一通行叫法。
 * 房间使用真实建筑、道路、景观与校门名称，出口抽象为相互连通的步行方向，
 * 距离与支路被压缩。官方资料见 {@code docs/campus-map-sources.md}。</p>
 *
 * @since 4.0
 */
public final class CampusMap
{
    /**
     * 地图片区。前三个对应用户指定的南湖、鉴湖、马房山，后两个是马房山两院的细分。
     */
    public enum Area
    {
        /** 南湖校区南院。 */
        NANHU_SOUTH("南湖校区 · 南院", "NANHU CAMPUS · SOUTH COURT"),
        /** 鉴湖校区，官方现称南湖校区北院。 */
        JIANHU("鉴湖校区（南湖校区北院）", "JIANHU CAMPUS (NANHU NORTH COURT)"),
        /** 马房山校区西院。 */
        MAFANG_WEST("马房山校区 · 西院", "MAFANGSHAN CAMPUS · WEST COURT"),
        /** 马房山广场/马房山通道，两院之间的连接。 */
        MAFANG_LINK("马房山校区 · 两院连廊", "MAFANGSHAN CAMPUS · CENTRAL LINK"),
        /** 马房山校区东院。 */
        MAFANG_EAST("马房山校区 · 东院", "MAFANGSHAN CAMPUS · EAST COURT");

        /** 中文片区名。 */
        private final String chineseName;
        /** 英文片区名。 */
        private final String englishName;

        /**
         * 创建片区。
         *
         * @param chineseName 中文名
         * @param englishName 英文名
         */
        Area(String chineseName, String englishName)
        {
            this.chineseName = chineseName;
            this.englishName = englishName;
        }

        /**
         * 返回当前语言的片区名称。
         *
         * @param text 语言资源
         * @return 片区名
         */
        public String displayName(GameText text)
        {
            return text.isChinese() ? chineseName : englishName;
        }
    }

    /**
     * 单个地点的稳定标识、所属片区及双语显示名。
     *
     * @param id 稳定的英文标识
     * @param area 所属片区
     * @param room 房间领域对象
     * @param chineseName 中文名
     * @param englishName 英文名
     */
    private record Node(String id, Area area, Room room, String chineseName, String englishName)
    {
    }

    /** 按片区声明顺序保留的全部房间。 */
    private final List<Room> rooms;
    /** 按 id 查找节点。 */
    private final Map<String, Node> nodes = new LinkedHashMap<>();
    /** 从房间对象反查节点。 */
    private final Map<Room, Node> nodesByRoom = new IdentityHashMap<>();
    /** 起始房间。 */
    private final Room start;
    /** 双语资源，用于创建正确语言的房间与说明。 */
    private final GameText language;

    /**
     * 创建一座完整的三校区文字地图，并在房间中放置普通物品与唯一魔法饼干。
     *
     * @param text 英文或中文文本资源
     * @param random 决定魔法饼干位置的随机源
     * @throws NullPointerException 当任一参数为 {@code null} 时抛出
     */
    public CampusMap(GameText text, Random random)
    {
        this.language = Objects.requireNonNull(text, "text must not be null");
        Objects.requireNonNull(random, "random must not be null");

        Node southGate = add(Area.NANHU_SOUTH, "south_gate", "南院南门（卓越门）",
                "the South Gate of Nanhu South Court (Zhuoyue Gate)",
                "文治街旁的南院正门，也是卓越路的起点。向北是厚德片区，向西是南湖体育中心。",
                "The main south gate on Wenzhi Street and the start of Zhuoyue Road. Houde District lies north and the sports centre west.");
        Node sports = add(Area.NANHU_SOUTH, "sports_centre", "南湖体育中心",
                "Nanhu Sports Centre",
                "由南湖体育场、体育馆和游泳馆组成的运动区。沿西侧的步道可向龙韵湖方向走。",
                "The sports grounds, indoor stadium and swimming hall; a western path continues toward Longyun Lake.");
        Node houdeBuilding = add(Area.NANHU_SOUTH, "houde_building", "厚德楼",
                "Houde Building",
                "厚德片区的教学楼，与厚德广场、厚德路共同呼应校训中的“厚德”。",
                "A teaching building in Houde District, named for the virtue of integrity in the university motto.");
        Node houdeSquare = add(Area.NANHU_SOUTH, "houde_square", "厚德广场",
                "Houde Square",
                "厚德片区的开阔广场。由此向北可达心至楼，向南接厚德楼。",
                "An open square south of the library axis, linking Houde Building to Xinzhi Library.");
        Node library = add(Area.NANHU_SOUTH, "xinzhi_library", "心至楼（南湖图书馆）",
                "Xinzhi Library (Nanhu Library)",
                "南湖校区南院的标志建筑，命名取意“心所至，无所不至”。向北步行进入博学片区。",
                "The landmark library of Nanhu South Court; its name expresses reaching any height with a whole heart.");
        Node boxueSquare = add(Area.NANHU_SOUTH, "boxue_square", "博学广场",
                "Boxue Square",
                "博学楼群前的中心广场。向西通往龙韵湖，向东是大创园，向北是博学主楼。",
                "The central square of the Boxue quarter: Longyun Lake lies west, the innovation park east and the main teaching building north.");
        Node boxueMain = add(Area.NANHU_SOUTH, "boxue_main", "博学主楼",
                "Boxue Main Building",
                "博学楼群的主楼，和东、西、北楼共同承担公共教学。北面的缓坡通向梅岭。",
                "The principal building of the Boxue teaching group, with a slope leading north to Meiling.");
        Node meiling = add(Area.NANHU_SOUTH, "meiling", "梅岭",
                "Meiling Ridge",
                "南湖校区保留的传统地名与校园高地。梅岭路由此经过，向东可到南湖地下通道。",
                "A traditional campus ridge whose road leads east to the Nanhu Underpass.");
        Node longyun = add(Area.NANHU_SOUTH, "longyun_lake", "龙韵湖",
                "Longyun Lake",
                "博学片区西侧的校园湖景，保留“龙韵湖”这一传统地名。湖东是博学广场，南侧步道通往体育中心。",
                "A traditional lake landscape west of Boxue Square, with a path south toward the sports centre.");
        Node dachuang = add(Area.NANHU_SOUTH, "dachuang_park", "大创园",
                "Innovation and Entrepreneurship Park",
                "大学生创新创业园区，由立德、立功、立言、立行、立心五栋楼组成。北面连接南湖地下通道。",
                "The student innovation park with five buildings named after virtue, achievement, words, action and heart; the underpass is north.");
        Node tunnel = add(Area.NANHU_SOUTH, "nanhu_underpass", "南湖地下通道",
                "Nanhu Underpass",
                "穿过雄楚大道的地下通道，将南湖校区南院和北院（鉴湖）连成一个整体。向北走出通道就是鉴湖大门。",
                "The underpass beneath Xiongchu Avenue joins Nanhu South Court to the North Court (Jianhu); Jianhu Gate is to the north.");

        Node jianhuGate = add(Area.JIANHU, "jianhu_gate", "鉴湖大门",
                "Jianhu Gate",
                "临雄楚大道的北院校门。南接南湖地下通道，向西沿校园小路可到鉴湖。",
                "The North Court gate on Xiongchu Avenue, south of which lies the Nanhu Underpass and west of which lies the lake.");
        Node jianhuLake = add(Area.JIANHU, "jianhu_lake", "鉴湖",
                "Jianhu Lake",
                "鉴湖校区的中心水景，湖名也是校区的传统名称。沿湖向东到鉴湖大门，向北是北院第一教学楼。",
                "The lake that gives the old Jianhu teaching area its name; the gate is east and the first teaching building north.");
        Node jianhuOne = add(Area.JIANHU, "jianhu_teaching_1", "北院第一教学楼（北教一）",
                "North Court Teaching Building 1",
                "原鉴一教学楼，现为北院第一教学楼。南望鉴湖，东侧连接北教二。",
                "Formerly Jian 1, now the first North Court teaching building, east of Jianhu Lake.");
        Node jianhuTwo = add(Area.JIANHU, "jianhu_teaching_2", "北院第二教学楼（北教二）",
                "North Court Teaching Building 2",
                "原鉴二教学楼，夹在北教一与北教三之间，是一条实用的东西向步行轴。",
                "Formerly Jian 2, forming a convenient east-west walkway between the other two teaching buildings.");
        Node jianhuThree = add(Area.JIANHU, "jianhu_teaching_3", "北院第三教学楼（北教三）",
                "North Court Teaching Building 3",
                "原鉴三教学楼，东侧与北院的地标爱特楼相邻，向南可折回鉴湖。",
                "Formerly Jian 3, beside the IT landmark Aite Building and north of Jianhu Lake.");
        Node aite = add(Area.JIANHU, "aite_building", "爱特楼（IT楼）",
                "Aite Building (IT Building)",
                "北院主要地标，原名鉴主教学楼/IT楼，“爱特”谐音 IT 又含有@的现代网络符号。",
                "Jianhu's landmark IT building: its Chinese name sounds like IT and recalls the @ symbol.");
        Node xuehai = add(Area.JIANHU, "xuehai_building", "学海楼",
                "Xuehai Building",
                "原鉴四教学楼，隔工大路与学海园区相望。南接爱特楼，北到学海园区。",
                "Formerly Jian 4, facing Xuehai Park across Gongda Road, between Aite Building and the student village.");
        Node xuehaiPark = add(Area.JIANHU, "xuehai_park", "学海园区",
                "Xuehai Park",
                "北院的学生生活区。沿学海路向北出北院，经洪达巷方向可步行到马房山校区西院。",
                "The North Court student residence area; going north and crossing the Hongda Lane area leads to Mafangshan West Court.");
        Node yayuan = add(Area.JIANHU, "yayuan_canteen", "雅苑食堂",
                "Yayuan Canteen",
                "北院的食堂之一，紧邻鉴湖大门一侧，是补给和歇脚的地方。",
                "One of the North Court canteens near Jianhu Gate; a handy spot to rest.");
        Node yunyuan = add(Area.JIANHU, "yunyuan_canteen", "韵苑食堂",
                "Yunyuan Canteen",
                "北院东侧的爱特楼附近有另一座食堂——韵苑食堂。",
                "The North Court canteen by Aite Building on the east side of campus.");

        Node westGate = add(Area.MAFANG_WEST, "west_south_gate", "西院南1门",
                "Mafangshan West Court, South Gate 1",
                "西院南侧临洪达巷的校门，向南可走到鉴湖校区学海园区。北面是工大楼，西侧是西院体育馆。",
                "South Gate 1 of the West Court by Hongda Lane, facing Xuehai Park to the south; Gongda Building is north and the gym west.");
        Node flyingHorse = add(Area.MAFANG_WEST, "feima_square", "飞马广场",
                "Feima Square",
                "西院的中心广场，飞马雕像周围环绕着教学、图书与历史建筑。",
                "The central square of the West Court, with its flying-horse statue surrounded by teaching and library buildings.");
        Node tengfei = add(Area.MAFANG_WEST, "tengfei_building", "腾飞楼",
                "Tengfei Building",
                "原第一行政楼，以飞马腾飞之意命名。位于飞马广场以北，西接教学楼群。",
                "Formerly the first administration building, named for soaring aspiration north of Feima Square.");
        Node westLibrary = add(Area.MAFANG_WEST, "west_library", "西院图书馆",
                "West Court Library",
                "西院的图书馆，东邻飞马广场。由此向北是教学楼群，向南可到恬苑食堂。",
                "The West Court library west of Feima Square, with the canteen to the south and teaching buildings north.");
        Node westTeaching = add(Area.MAFANG_WEST, "west_teaching", "西院教学楼群",
                "West Court Teaching Complex",
                "东教学楼、西教学楼、东实验楼、西实验楼与东品、西品等历史建筑群，保留东西对称的命名传统。",
                "The historic east-west symmetric group of teaching and laboratory buildings.");
        Node gongda = add(Area.MAFANG_WEST, "gongda_building", "工大楼（材料学院）",
                "Gongda Building (Materials)",
                "原机电大楼、现材料学院办公与教学科研场所，与东院武工楼遥相呼应。",
                "The former electromechanical building, now the materials college building, paired with Wugong Building in the East Court.");
        Node desheng = add(Area.MAFANG_WEST, "desheng_building", "德生楼（光纤中心）",
                "Desheng Building (Optical Fiber Centre)",
                "光纤中心所在地，以学校本土院士姜德生教授命名，是西院历史名人楼群的一员。",
                "The optical fibre centre, named for WUT academician Jiang Desheng, part of the West Court heritage buildings.");
        Node yifu = add(Area.MAFANG_WEST, "yifu_building", "逸夫楼",
                "Yifu Building",
                "西院保留的传统楼名，与润章楼、修吉楼、德生楼共同组成历史文化名人楼群。向东越过马房山广场就是东院。",
                "A traditional West Court building beside the named-scholar buildings. East across Mafangshan Square is the East Court.");
        Node westGym = add(Area.MAFANG_WEST, "west_gymnasium", "西院体育馆",
                "West Court Gymnasium",
                "西院南侧的运动场馆。东邻西院南1门，北侧沿步道可到恬苑食堂。",
                "The West Court sports hall by South Gate 1, north of which is Tianyuan Canteen.");
        Node tianyuan = add(Area.MAFANG_WEST, "tianyuan_canteen", "恬苑食堂",
                "Tianyuan Canteen",
                "西院的食堂，原名恬园食堂，位于工大楼和体育馆之间的生活区。",
                "The West Court canteen (formerly Tianyuan) between Gongda Building and the gym.");

        Node mafangSquare = add(Area.MAFANG_LINK, "mafangshan_square", "马房山广场（马房山通道）",
                "Mafangshan Square (Mafangshan Passage)",
                "珞狮路两侧马房山校区的连接广场，也称理工广场。西通西院逸夫楼，东通东院思源广场。",
                "The ground-level square of the Mafangshan passage across Luoshi Road, also called Ligong Square, linking both courts.");

        Node siyuan = add(Area.MAFANG_EAST, "siyuan_square", "思源广场",
                "Siyuan Square",
                "东院西门内的广场，与思源楼同名，取饮水思源之意。西接马房山广场，北是求实楼，南是东院体育馆。",
                "The square just inside the East Court entrance, linking Mafangshan Square, Qiushi Building and the gym.");
        Node wugong = add(Area.MAFANG_EAST, "wugong_building", "武工楼",
                "Wugong Building",
                "东院历史建筑，与西院工大楼相呼应，承载原武汉工业大学等办学记忆。",
                "A historic East Court building echoing Gongda Building in the West Court.");
        Node eastLibrary = add(Area.MAFANG_EAST, "east_library", "东院图书馆",
                "East Court Library",
                "东院同学们借阅和自习的图书馆，西接武工楼，北到致远楼，南临玉成楼。",
                "The East Court library for reading and study, between Wugong Building, Zhiyuan Building and Yucheng Building.");
        Node eastGym = add(Area.MAFANG_EAST, "east_gymnasium", "东院体育馆",
                "East Court Gymnasium",
                "东院的室内体育馆，许多球赛在这里举行。北接思源广场，南到汽车学院楼。",
                "The East Court indoor sports venue south of Siyuan Square and north of the Automotive College.");
        Node zhiyuan = add(Area.MAFANG_EAST, "zhiyuan_building", "致远楼（东院第一教学楼）",
                "Zhiyuan Building (East Court Teaching Building 1)",
                "原东院第一教学楼，取自“非淡泊无以明志，非宁静无以致远”。西邻求实楼，东接弘毅楼。",
                "Formerly East Court Teaching Building 1, named for reaching far through tranquility; beside Qiushi and Hongyi buildings.");
        Node hongyi = add(Area.MAFANG_EAST, "hongyi_building", "弘毅楼（东院第四教学楼）",
                "Hongyi Building (East Court Teaching Building 4)",
                "原东院第四教学楼，取“士不可以不弘毅，任重而道远”。西侧致远楼，南侧玉成楼。",
                "Formerly East Court Teaching Building 4, named for broad-minded perseverance; west is Zhiyuan and south Yucheng.");
        Node yucheng = add(Area.MAFANG_EAST, "yucheng_building", "玉成楼（东院第五教学楼）",
                "Yucheng Building (East Court Teaching Building 5)",
                "原东院第五教学楼，取“玉汝于成”，寓意成大器须经磨炼。北接弘毅楼，西连图书馆。",
                "Formerly East Court Teaching Building 5, named for completion through tempering; north is Hongyi and west the library.");
        Node qiushi = add(Area.MAFANG_EAST, "qiushi_building", "求实楼（东院综合楼）",
                "Qiushi Building (East Court Complex)",
                "原东院综合楼，以“求实”命名，传承踏实实干的传统。南接思源广场，东到致远楼。",
                "Formerly the East Court complex, named for seeking truth and practical work; east is Zhiyuan Building.");
        Node automotive = add(Area.MAFANG_EAST, "automotive_college", "汽车学院楼",
                "Automotive College Building",
                "东院南侧的汽车学科教学科研楼。北侧是东院体育馆，东侧是机电学院楼。",
                "The automotive college building south of the gym, west of the electromechanical college.");
        Node electromechanical = add(Area.MAFANG_EAST, "electromechanical_college", "机电学院楼",
                "Electromechanical College Building",
                "东院机电学科楼，西接汽车学院楼，北邻玉成楼，向南出东院南门。",
                "The electromechanical college building, west of the south gate and south of Yucheng Building.");
        Node eastSouthGate = add(Area.MAFANG_EAST, "east_south_gate", "东院南门",
                "Mafangshan East Court South Gate",
                "马房山校区东院的南侧校门，沿此门向北可回到机电学院楼。",
                "The south gate of the East Court; heading north leads back to the engineering buildings.");

        // 南湖校区南院：校门—厚德—心至—博学—梅岭，以及体育中心和两个可回环的侧枝。
        link(southGate, "north", houdeBuilding, "south");
        link(southGate, "west", sports, "east");
        link(houdeBuilding, "north", houdeSquare, "south");
        link(houdeSquare, "north", library, "south");
        link(library, "north", boxueSquare, "south");
        link(boxueSquare, "north", boxueMain, "south");
        link(boxueSquare, "west", longyun, "east");
        link(boxueSquare, "east", dachuang, "west");
        link(boxueMain, "north", meiling, "south");
        link(meiling, "east", tunnel, "west");
        link(dachuang, "north", tunnel, "south");
        link(sports, "north", longyun, "south");

        // 鉴湖校区（南湖校区北院）。
        link(tunnel, "north", jianhuGate, "south");
        link(jianhuGate, "west", jianhuLake, "east");
        link(jianhuGate, "north", yayuan, "south");
        link(jianhuLake, "north", jianhuOne, "south");
        link(jianhuOne, "east", jianhuTwo, "west");
        link(jianhuTwo, "east", jianhuThree, "west");
        link(jianhuThree, "north", aite, "south");
        link(aite, "north", xuehai, "south");
        link(aite, "east", yunyuan, "west");
        link(xuehai, "north", xuehaiPark, "south");

        // 马房山校区西院，经洪达巷方向与鉴湖学海园区相连。
        link(xuehaiPark, "north", westGate, "south");
        link(westGate, "north", gongda, "south");
        link(westGate, "west", westGym, "east");
        link(westGym, "north", tianyuan, "south");
        link(tianyuan, "north", westLibrary, "south");
        link(tianyuan, "east", gongda, "west");
        link(westLibrary, "east", flyingHorse, "west");
        link(westLibrary, "north", westTeaching, "south");
        link(westTeaching, "east", tengfei, "west");
        link(tengfei, "south", flyingHorse, "north");
        link(flyingHorse, "south", gongda, "north");
        link(flyingHorse, "east", desheng, "west");
        link(desheng, "north", yifu, "south");
        link(yifu, "east", mafangSquare, "west");

        // 马房山两院连接与东院。
        link(mafangSquare, "east", siyuan, "west");
        link(siyuan, "north", qiushi, "south");
        link(siyuan, "east", wugong, "west");
        link(siyuan, "south", eastGym, "north");
        link(wugong, "east", eastLibrary, "west");
        link(wugong, "north", zhiyuan, "south");
        link(qiushi, "east", zhiyuan, "west");
        link(zhiyuan, "east", hongyi, "west");
        link(hongyi, "south", yucheng, "north");
        link(yucheng, "west", eastLibrary, "east");
        link(eastLibrary, "south", qiushi, "north");
        link(eastGym, "south", automotive, "north");
        link(automotive, "east", electromechanical, "west");
        link(electromechanical, "north", yucheng, "south");
        link(electromechanical, "south", eastSouthGate, "north");

        // 为主动追捕玩法增加29条校园内部捷径（游戏平衡连边，不是官方新增道路）。
        // 与原有51条边合并后：43个地标全部为三向或四向出口，其中31处四向（72.1%）、12处三向（27.9%）。
        // 四条候选最短路进行图匹配时只保留同片区捷径；仅东院图书馆—马房山广场和厚德楼—西院教学楼群跨片区。
        link(xuehaiPark, "east", aite, "west");
        link(jianhuOne, "north", yunyuan, "south");
        link(xuehai, "east", jianhuOne, "west");
        link(jianhuTwo, "north", jianhuLake, "south");
        link(yunyuan, "east", yayuan, "west");
        link(yunyuan, "north", jianhuTwo, "south");
        link(jianhuThree, "east", xuehai, "west");
        link(yayuan, "east", xuehaiPark, "west");
        link(yayuan, "north", jianhuThree, "south");
        link(eastGym, "east", eastSouthGate, "west");
        link(zhiyuan, "north", automotive, "south");
        link(hongyi, "east", qiushi, "west");
        link(hongyi, "north", wugong, "south");
        link(eastLibrary, "north", mafangSquare, "south");
        link(eastSouthGate, "east", automotive, "west");
        link(westTeaching, "north", westGym, "south");
        link(tengfei, "east", yifu, "west");
        link(tengfei, "north", desheng, "south");
        link(westGate, "east", westLibrary, "west");
        link(desheng, "east", westGym, "west");
        link(longyun, "north", southGate, "south");
        link(meiling, "north", dachuang, "south");
        link(boxueMain, "east", longyun, "west");
        link(library, "east", houdeBuilding, "west");
        link(houdeSquare, "east", sports, "west");
        link(houdeBuilding, "east", westTeaching, "west");
        link(southGate, "east", houdeSquare, "west");
        link(tunnel, "east", boxueMain, "west");
        link(dachuang, "east", library, "west");

        // 原七件物件留作三校区彩蛋/食物；电池和新增物品接入校园冒险规则。
        addItem(southGate, text, "map", 0.5);
        addItem(boxueMain, text, "notebook", 1.0);
        yayuan.room.addItem(new Item(text.itemName("sandwich"), text.isChinese() ? "雅苑食堂的招牌三明治，吃下恢复10格体力" : "A signature sandwich from Yayuan Canteen; restores 10 stamina.", 0.3, Item.Kind.FOOD, 10.0));
        addItem(dachuang, text, "laptop", 4.5);
        aite.room.addItem(new Item(text.itemName("battery"), text.isChinese() ? "一块为拼装电脑准备的高能电池" : "A power cell for building a computer.", 1.0, Item.Kind.BATTERY, 0.0));
        addItem(eastLibrary, text, "printer", 7.0);
        addSpecial(yunyuan, "热干面", "Hot dry noodles", "韵苑食堂的武汉热干面，吃下恢复10格体力", "Wuhan hot dry noodles from Yunyuan Canteen; restores 10 stamina.", 0.4, Item.Kind.FOOD, 10.0);
        addSpecial(tianyuan, "排骨藕汤", "Lotus root pork rib soup", "恬苑食堂的排骨藕汤，吃下恢复10格体力", "Lotus root and pork rib soup from Tianyuan Canteen; restores 10 stamina.", 0.6, Item.Kind.FOOD, 10.0);

        // 电脑零件：三套固定逻辑点位。
        addSpecial(dachuang, "电池", "Battery", "大创园创客空间的高能电池零件", "A battery component from the maker space.", 1.0, Item.Kind.BATTERY, 0.0);
        addSpecial(electromechanical, "电池", "Battery", "机电学院实训室的高能电池零件", "A battery component from the engineering laboratory.", 1.0, Item.Kind.BATTERY, 0.0);
        for(Node node : new Node[] {aite, dachuang, electromechanical})
        {
            addSpecial(node, "主板", "Mainboard", "带有插槽的电脑主板零件", "A computer mainboard with sockets.", 0.5, Item.Kind.MAINBOARD, 0.0);
        }
        for(Node node : new Node[] {boxueMain, jianhuOne, westTeaching})
        {
            addSpecial(node, "显示器", "Monitor", "一台还能点亮的小型显示器", "A compact monitor that still powers on.", 2.0, Item.Kind.MONITOR, 0.0);
        }

        // 每局只有一个书包，随机落在八栋教学楼之一。
        Node[] teachingBuildings = {boxueMain, jianhuOne, jianhuTwo, jianhuThree, westTeaching, zhiyuan, hongyi, yucheng};
        addSpecial(teachingBuildings[random.nextInt(teachingBuildings.length)], "书包", "Schoolbag",
                "一只结实的双肩书包，放在背包中可增加5.0 kg负重上限", "A sturdy backpack that adds 5.0 kg of carrying capacity while carried.",
                0.8, Item.Kind.BAG, 5.0);

        List<Room> created = new ArrayList<>();
        for(Node node : nodes.values())
        {
            created.add(node.room);
        }
        this.rooms = Collections.unmodifiableList(created);
        this.start = southGate.room;
        // 八种魔法物品每局各一件，位置完全随机且互不相同、避开起点。
        List<Node> magicRooms = new ArrayList<>(nodes.values());
        magicRooms.remove(southGate);
        Collections.shuffle(magicRooms, random);
        addSpecial(magicRooms.get(0), "传送门", "Portal", "使用后随机传送到与两位老师距离都至少2格的房间", "Use it to teleport at least 2 graph steps away from both teachers.", 1.5, Item.Kind.PORTAL, 0.0);
        addSpecial(magicRooms.get(1), "护盾", "Shield", "自动抵消一次老师的捕捉", "Automatically blocks one capture event.", 1.0, Item.Kind.SHIELD, 0.0);
        addSpecial(magicRooms.get(2), "暂停怀表", "Pause Watch", "让两位老师下一次行动停住", "Freezes both teachers for their next movement turn.", 0.7, Item.Kind.WATCH, 0.0);
        addSpecial(magicRooms.get(3), "调虎离山铃", "Decoy Bell", "立即把两位老师引到离玩家至少3格远的随机房间", "Moves both teachers at least 3 graph steps away from the player.", 1.1, Item.Kind.LURE_BELL, 0.0);
        addSpecial(magicRooms.get(4), "寻物罗盘", "Finder Compass", "使用后在地图上显示尚未拾取的电脑零件", "Reveals all uncollected computer components on the map.", 0.5, Item.Kind.COMPASS, 0.0);
        addSpecial(magicRooms.get(5), "百宝零件盒", "Parts Mystery Box", "开出一件你当前缺少的电脑零件", "Yields one computer component type you currently lack.", 1.2, Item.Kind.PARTS_BOX, 0.0);
        addSpecial(magicRooms.get(6), "回神香囊", "Reviving Sachet", "立刻把体力恢复到15格", "Immediately restores stamina to 15.", 0.4, Item.Kind.TONIC, 0.0);
        addSpecial(magicRooms.get(7), "轻身羽毛", "Light Feather", "接下来五次普通移动不消耗体力", "Your next five normal moves cost no stamina.", 0.3, Item.Kind.FEATHER, 0.0);

        int cookieIndex = random.nextInt(rooms.size());
        rooms.get(cookieIndex).addItem(new Item(text.magicCookieName(), text.itemDescription("cookie"), 0.2, Item.Kind.COOKIE, MAGIC_COOKIE_CAPACITY_BONUS));
    }

    /** 魔法饼干增加的负重上限。 */
    private static final double MAGIC_COOKIE_CAPACITY_BONUS = 5.0;

    /**
     * 添加增强版双语物件。
     *
     * @param node 目标地点
     * @param zh 中文名
     * @param en 英文名
     * @param zhDesc 中文描述
     * @param enDesc 英文描述
     * @param weight 重量
     * @param kind 用途
     * @param value 效果数值
     */
    private void addSpecial(Node node, String zh, String en, String zhDesc, String enDesc,
                            double weight, Item.Kind kind, double value)
    {
        boolean chinese = language.isChinese();
        node.room.addItem(new Item(chinese ? zh : en, chinese ? zhDesc : enDesc, weight, kind, value));
    }

    /**
     * 每五步检查三所食堂：已被拿空（没有 FOOD 类物品）的食堂补回一份招牌食物。
     *
     * @return 本次补货的食堂数量
     */
    public int restockCanteens()
    {
        int restocked = 0;
        for(String[] entry : new String[][] {{"yayuan_canteen", "sandwich"}, {"yunyuan_canteen", "hot"}, {"tianyuan_canteen", "soup"}})
        {
            Node node = nodes.get(entry[0]);
            boolean hasFood = node.room.getItems().stream().anyMatch(item -> item.getKind() == Item.Kind.FOOD);
            if(hasFood)
            {
                continue;
            }
            if(language.isChinese())
            {
                if("sandwich".equals(entry[1]))
                {
                    addSpecial(node, language.itemName("sandwich"), "Sandwich", "雅苑食堂的招牌三明治，吃下恢复10格体力", "A signature sandwich; restores 10 stamina.", 0.3, Item.Kind.FOOD, 10.0);
                }
                else if("hot".equals(entry[1]))
                {
                    addSpecial(node, "热干面", "Hot dry noodles", "韵苑食堂的武汉热干面，吃下恢复10格体力", "Wuhan hot dry noodles; restores 10 stamina.", 0.4, Item.Kind.FOOD, 10.0);
                }
                else
                {
                    addSpecial(node, "排骨藕汤", "Lotus root pork rib soup", "恬苑食堂的排骨藕汤，吃下恢复10格体力", "Lotus root and pork rib soup; restores 10 stamina.", 0.6, Item.Kind.FOOD, 10.0);
                }
            }
            else
            {
                if("sandwich".equals(entry[1]))
                {
                    addSpecial(node, "三明治", "Sandwich", "", "A signature sandwich; restores 10 stamina.", 0.3, Item.Kind.FOOD, 10.0);
                }
                else if("hot".equals(entry[1]))
                {
                    addSpecial(node, "热干面", "Hot dry noodles", "", "Wuhan hot dry noodles; restores 10 stamina.", 0.4, Item.Kind.FOOD, 10.0);
                }
                else
                {
                    addSpecial(node, "排骨藕汤", "Lotus root pork rib soup", "", "Lotus root and pork rib soup; restores 10 stamina.", 0.6, Item.Kind.FOOD, 10.0);
                }
            }
            restocked++;
        }
        return restocked;
    }

    /**
     * 添加一个地点。
     *
     * @param area 所属片区
     * @param id 稳定标识
     * @param chineseName 中文名
     * @param englishName 英文名
     * @param chineseLore 中文地标说明
     * @param englishLore 英文地标说明
     * @return 新节点
     */
    private Node add(Area area, String id, String chineseName, String englishName,
                     String chineseLore, String englishLore)
    {
        boolean chinese = language.isChinese();
        Room room = new Room(chinese ? chineseName : "at " + englishName, language,
                chinese ? chineseLore : englishLore);
        Node node = new Node(id, area, room, chineseName, englishName);
        if(nodes.put(id, node) != null)
        {
            throw new IllegalStateException("Duplicate campus landmark id: " + id);
        }
        nodesByRoom.put(room, node);
        return node;
    }

    /**
     * 写入房间、反查索引并登记出口。
     *
     * @param from 起始节点
     * @param direction 起始方向
     * @param to 目标节点
     * @param opposite 目标返回方向
     */
    private void link(Node from, String direction, Node to, String opposite)
    {
        if(from.room.getExit(direction) != null)
        {
            throw new IllegalStateException("Duplicate exit " + direction + " from " + from.id);
        }
        if(to.room.getExit(opposite) != null)
        {
            throw new IllegalStateException("Duplicate return exit " + opposite + " into " + to.id);
        }
        from.room.setExit(direction, to.room);
        to.room.setExit(opposite, from.room);
    }

    /**
     * 向房间加入原文字模式的普通物品。
     *
     * @param node 节点
     * @param text 文本资源
     * @param key 原物品键
     * @param weight 重量
     */
    private void addItem(Node node, GameText text, String key, double weight)
    {
        node.room.addItem(new Item(text.itemName(key), text.itemDescription(key), weight));
    }

    /**
     * 返回全部房间的只读列表。
     *
     * @return 房间列表
     */
    public List<Room> rooms()
    {
        return rooms;
    }

    /**
     * 返回玩家起始房间。
     *
     * @return 南院南门
     */
    public Room startRoom()
    {
        return start;
    }

    /**
     * 查询房间所属片区。
     *
     * @param room 房间
     * @return 片区
     */
    public Area areaOf(Room room)
    {
        Node node = nodesByRoom.get(room);
        if(node == null)
        {
            throw new IllegalArgumentException("Unknown campus room");
        }
        return node.area;
    }

    /**
     * 生成欢迎语中的一行动线提示。
     *
     * @param text 语言
     * @return 中文或英文引导
     */
    public String welcome(GameText text)
    {
        if(text.isChinese())
        {
            return "欢迎来到武汉理工大学三校区文字导览！你在南院南门（卓越门），"
                    + "共有 " + rooms.size() + " 个地点。输入“地图”查看全图，“帮助”查看命令。";
        }
        return "Welcome to the WUT three-campus text explorer! You are at the South Gate of Nanhu South Court. "
                + rooms.size() + " places await. Type 'map' for the campus map or 'help' for commands.";
    }

    /**
     * 输出按片区组织的文字地图、到访标记与当前出口。
     *
     * @param current 当前房间
     * @param visited 已到访房间集合
     * @param text 语言
     * @return 完整多行地图文本（换行使用系统行分隔符）
     */
    public String render(Room current, Set<Room> visited, GameText text)
    {
        Objects.requireNonNull(current, "current must not be null");
        Objects.requireNonNull(visited, "visited must not be null");
        Objects.requireNonNull(text, "text must not be null");
        boolean chinese = text.isChinese();
        StringBuilder result = new StringBuilder();
        if(chinese)
        {
            result.append("╔══ 武汉理工大学 · 三校区文字地图 ══╗\n");
            result.append("  依据官方校园命名整理的步行示意，非测绘导航\n");
            result.append("  ● 当前所在    ○ 已到访    · 未到访\n");
            result.append("  已探索 ").append(visited.size()).append(" / ").append(rooms.size()).append(" 个地点\n\n");
        }
        else
        {
            result.append("=== WUT THREE-CAMPUS TEXT MAP ===\n");
            result.append("  Schematic walking guide based on the official naming plan; not for navigation.\n");
            result.append("  * current    o visited    . not visited\n");
            result.append("  Explored ").append(visited.size()).append(" / ").append(rooms.size()).append(" places\n\n");
        }
        for(Area area : Area.values())
        {
            List<String> tokens = new ArrayList<>();
            int areaTotal = 0;
            int areaVisited = 0;
            for(Node node : nodes.values())
            {
                if(node.area != area)
                {
                    continue;
                }
                areaTotal++;
                boolean isVisited = visited.contains(node.room);
                if(isVisited)
                {
                    areaVisited++;
                }
                String marker = node.room == current ? "●" : (isVisited ? "○" : "·");
                tokens.add(marker + (chinese ? node.chineseName : node.englishName));
            }
            if(tokens.isEmpty())
            {
                continue;
            }
            if(chinese)
            {
                result.append("━━ ").append(area.displayName(text)).append("  [").append(areaVisited)
                        .append("/").append(areaTotal).append("] ━━\n");
            }
            else
            {
                result.append("--- ").append(area.displayName(text)).append("  [").append(areaVisited)
                        .append("/").append(areaTotal).append("] ---\n");
            }
            for(String line : wrapTokens(tokens, chinese ? 68 : 96))
            {
                result.append("  ").append(line).append('\n');
            }
            result.append('\n');
        }
        if(chinese)
        {
            result.append("你在「").append(current.getShortDescription()).append("」。当前出口：\n");
        }
        else
        {
            result.append("You are at \"").append(current.getShortDescription()).append("\". Available exits:\n");
        }
        for(String direction : current.getExitDirections())
        {
            Room target = current.getExit(direction);
            result.append("  ").append(text.directionName(direction)).append(" → ")
                    .append(target.getShortDescription()).append('\n');
        }
        result.append(chinese ? "提示：输入“前往 方向”移动；输入“地图”可再次查看；输入“退出”结束。\n"
                : "Tip: enter 'go <direction>' to move, 'map' to reopen this guide, or 'quit' to stop.\n");
        return result.toString();
    }

    /**
     * 以显示宽度折行，中文按两列、ASCII 按一列计算。
     *
     * @param tokens 不可拆分的名称项
     * @param maxWidth 每行最大显示宽度
     * @return 每行文本列表
     */
    private List<String> wrapTokens(List<String> tokens, int maxWidth)
    {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        int width = 0;
        for(String token : tokens)
        {
            int tokenWidth = displayWidth(token);
            if(width > 0 && width + 2 + tokenWidth > maxWidth)
            {
                lines.add(line.toString());
                line.setLength(0);
                width = 0;
            }
            if(width > 0)
            {
                line.append("  ");
                width += 2;
            }
            line.append(token);
            width += tokenWidth;
        }
        if(line.length() > 0)
        {
            lines.add(line.toString());
        }
        return lines;
    }

    /**
     * 计算终端显示宽度：非 ASCII 按两列近似。
     *
     * @param value 文本
     * @return 显示宽度
     */
    private int displayWidth(String value)
    {
        int width = 0;
        for(int i = 0; i < value.length(); i++)
        {
            width += value.charAt(i) <= 0x7e ? 1 : 2;
        }
        return width;
    }
}
