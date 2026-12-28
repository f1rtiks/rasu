package ua.rasy;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Одна річ квесту, яку малює клієнт: модель, позначка на істоті чи край екрана. Сервер шле лише стан, а весь рух рахує клієнт.
 * Постійні речі квест повторює щосекунди: щойно він замовк, клієнт сам ховає річ, тож прибирати за собою не треба.
 * Разові (від {@link #SEAL}) шлються один раз.
 * entity — номер істоти, до якої річ прив'язана, або -1; a, b, n — те, що описано біля виду; age — скільки тактів річ уже існує.
 */
public record Look(int kind, int entity, Vec3 at, float yaw, float a, float b, int n, int age) {
    /** Упир. GAZE a поступ. CARRY a близькість світанку. COFFIN — поставлена домовина. ANCESTOR n 0 виходить, 1 людина, 2 кажан, a здоров'я. */
    public static final int GAZE = 1, BITTEN = 2, CARRY = 3, COFFIN = 4, ANCESTOR = 5;
    /** Склеп Упиря. SEALED домовина на печаті, age — коли відчиняться сходи. NICHE a відчинена. BOWL a повна. BATTED гравець у формі кажана. */
    public static final int SEALED = 6, NICHE = 7, BOWL = 8, BATTED = 9;
    /** Мавка. SPROUT a ріст, b здоров'я. SONG — звідки пісня. WISP a настрій -1..1, n хто з трьох. DEER a здоров'я, b чим зайнятий: 0 іде, 1 страх, 2 квітка, 3 метелики, 4 вода;
     *  n цвіт, від'ємний — спить. OAK живе дерево: yaw куди дивиться, a цілість стовбура, b тривога, n по два біти на гілку: 0 жива, 1 тліє, 2 горить, 3 згоріла.
     *  GROW n частина дерева, b секунд. VEINS n скільки пір. LURE n те саме, що b в оленя. */
    public static final int SPROUT = 10, EYES = 11, SONG = 12, WISP = 13, DEER = 14, OAK = 15, GROW = 16, VEINS = 17, LURE = 18;
    /** Мольфар. ROD a заряд, b як близько небесна блискавка. ALTAR n стихія, a поступ випробування, 1 — вівтар прокинувся, b — воно триває. PILLAR — промінь у небо, n стихія, a 1 — туди веде лінія.
     *  RITE — річ випробування: n стихія, з другого біта номер; жарівня a горить; дзеркало yaw куди дивиться, a світиться, b довжина променя; брила; перо a видно; кристал a звучить. */
    public static final int ROD = 20, ALTAR = 21, PILLAR = 22, RITE = 23;
    /** Разові. BITE n номер Упиря. KNOCK yaw бік світу. SHAKE a сила. GIFT n дар, з восьмого біта хто з трьох. FALL — гілка. WAVE n стихія: помилка. FLY n стихія. */
    public static final int SEAL = 40, BITE = 41, KNOCK = 42, KNEEL = 43, BATS = 44, PETAL = 45, GIFT = 46, FALL = 47, STEAM = 48, BLOOM = 50, FLASH = 51, WAVE = 52, FLY = 53, SHAKE = 54;

    /** Вовкулака. STUMP n скільки кілець згасло. GHOST n розмір 0..2. SCENT n перший біт: 1 рівний слід, 0 рваний, далі вид сліду. ALPHA a чи ліг, n 1 вовк зі зграї. HUNTER n біт 1 смолоскип, 2 прапор. THREAD n кого лікує.
     *  WERE гравець у подобі звіра. TRAP капкан, a чи зімкнувся, b кров на снігу. WHITE білий олень, a вільний, b наскільки розтиснуто. SNARED гравець у сітці. PACK зграя довкола двобою, a альфа ліг. */
    public static final int STUMP = 100, GHOST = 101, SCENT = 102, ALPHA = 103, HUNTER = 104, THREAD = 105, WERE = 106, TRAP = 107, WHITE = 108, SNARED = 109, PACK = 119;
    /** Чугайстер. TRACK a чи прокинувся, yaw куди далі, n номер. BELL — дзвін на плечах. DANCE n номер танцю, з 4 біта період, з 12 рух (0 присісти, 1 стрибнути, 2 плита), з 14 плита, з 16 наступний рух; a поступ, b перерва. BELT n пояс гори, a сила вітру чи задухи. */
    public static final int TRACK = 110, BELL = 111, DANCE = 112, BELT = 113;
    /** Чугайстер далі. SISTER кам'яна сестра, n 0 вітається, 1 прокидається на вершині. BELFRY n скільки дзвонів висить, a дзвонять. CAMP n 0 намет, 1 вогнище, 2 дзвін на козлах. RIVAL n скільки щитів ціле. MENHIR a розбитий. */
    public static final int SISTER = 114, BELFRY = 115, CAMP = 116, RIVAL = 117, MENHIR = 118;
    /** Разові Чугайстра. THUMPED — гупання. TIMBER дерево падає: n блок колоди, a висота, b блок листя, yaw куди. HUNG дзвін від at на a, yaw, b. BARTKA топірець летить туди й назад, n такти в один бік. SHOCK a до скількох блоків котиться хвиля. HURLED брила, n такти. SPLIT на супернику: злетів щит n. TOPPLED менгір, yaw куди. */
    public static final int THUMPED = 1240, TIMBER = 1241, HUNG = 1242, BARTKA = 1243, SHOCK = 1244, HURLED = 1245, SPLIT = 1246, TOPPLED = 1247;
    /** Морозник. FROST a чи замерзло. HEART a запас холоду. SNOW a сила хурделиці. EYES2 — очі боса крізь сніг. GEYSER n черговість, a крига, yaw і b — де наступне джерело. */
    public static final int FROST = 120, HEART = 121, SNOW = 122, GLARE = 123, GEYSER = 124;
    /** Морозник далі. SNIZHKA — серце зими, n 0 знайшлася в снігу, 1 дивиться на пустелю, 2 дякує. CHUM — чум паливод. WHIRL хуртовина довкола гравця, a радіус. ICECROWN n скільки зубців ціле. ZHAROVAR n скільки криги, a чи замерз. */
    public static final int SNIZHKA = 125, CHUM = 126, WHIRL = 127, ICECROWN = 128, ZHAROVAR = 129;
    /** Разові Морозника. IGNITED — багаття роздмухали. SPEWED жар летить від at на a, yaw, b за n тактів. LANDING — тінь стрибка, n такти. CHILLED на Жароварі, n скільки криги, 0 — вирвався. SHIELDED — панцир на гравцеві. TOOTH — зубець вінця тріснув, n скільки лишилося. */
    public static final int IGNITED = 1250, SPEWED = 1251, LANDING = 1252, CHILLED = 1253, SHIELDED = 1254, TOOTH = 1255;
    /** Чорт. CLOUD n предмет, a 1 хитрун. SAY n слова й кого стосуються, a чи нахилилась свічка. POTS yaw бік, n де вогник від одиниці. CROWN на п'єдесталі. CROWNED на голові, a близькість погоні. GAZER n 0 спить, 1 шукає, 2 бачить. SLAB n обрані прокляття. BRANDS те саме на тілі. */
    public static final int CLOUD = 130, SAY = 131, POTS = 132, CROWN = 133, CROWNED = 134, GAZER = 135, SLAB = 136, BRANDS = 137;
    /** Чорт далі. KUTSYI n 0 сам, 1..3 у чужій подобі, біт 8 — рогата тінь, a оглушений. KETTLE a чи горить, b скільки зварено, n чого просить. STALL — ятка, n чия. CLERK — Писар пекла, n 0 біля договору, a чи пише, 1 прийшов по підпис. DEALT — на гравцеві діє Угода. */
    public static final int KUTSYI = 138, KETTLE = 139, STALL = 290, CLERK = 291, DEALT = 292;
    /** TOWER — мідна вежа автомата, n яка з трьох. GLADE — чарівне коло духа, n чий дух. */
    public static final int TOWER = 293, GLADE = 294;
    /** Разові Чорта. DROPPED річ n летить у казан: від at на a, yaw, b. SPLASHED a чи вдало, b готово. POOFED n 0 двійник, 1 скинув подобу, 2 спалах. RAMMED — смуга удару: a довжина, n за скільки тактів. COINED — сиплеться золото, n 1 купою. GATED вогняна брама, n 1 вихід. STRUCK — угоду вкладено. */
    public static final int DROPPED = 1260, SPLASHED = 1261, POOFED = 1262, RAMMED = 1263, COINED = 1264, GATED = 1265, STRUCK = 1266;
    /** Спільне для рас механізмів: CONE — погляд вартового, a чи бачить, b тривога. RAIL yaw напрям, a перепад, b довжина. BARREL n бік. TRAIN a швидкість, b нахил, n вагони й жар від шістнадцяти. BANDITS a швидкість. */
    public static final int CONE = 140, RAIL = 141, BARREL = 142, TRAIN = 143, BANDITS = 144;
    /** Мідний автомат. WOUND a завод, b чи крутять. CRATE n номер. MILL a поступ, b 1 — заклинило. PART n деталь. PRINT n знайдені. PRESS — {@link ua.rasy.folk.Dial}. GEAR n передача, a чи гаразд. SHAFT n швидкість, a чи гаразд. BOILER a жар, b міцність. */
    public static final int WOUND = 150, CRATE = 151, MILL = 152, PART = 153, PRINT = 154, PRESS = 155, GEAR = 156, SHAFT = 157, BOILER = 158;
    /** Автомат далі. PUP — Гвинтик, n: 0 завмер, 1 біжить поруч, 2 копає, 3 крутить млин, 4 радіє, 5 заводить гравця; a скільки заведено. JACK — ящик-стрибунець, n скільки стрибків лишилося. SONGBOX a чи відчинена, n скільки сходинок мелодії. BELLS n котрий. SENTRY n: біт 1 зламана, біт 2 помітила; age веде поворот {@link ua.rasy.folk.craft.CogTrials#turn}. SLEEPER — Дзиґар спить, n скільки валів готово. DZYHAR n скільки обертів заводу лишилося, a 1 застряг, 2 розкрутився. LEAK n скільки ударів ще треба, 0 ціла. */
    public static final int PUP = 145, JACK = 146, SONGBOX = 147, BELLS = 148, SENTRY = 149, SLEEPER = 159, DZYHAR = 168, LEAK = 169;
    /** Разові автомата. HOPPED від at на a, yaw, b — ящик стрибає. SPRUNG — ящик розчинився, n 1 — зі стрибунцем. RUNG n — ударив дзвін, a 1 — невлад. TOOK n — деталь летить від at на a, yaw, b. ZAPPED від at на a, yaw, b — турель вистрелила. KEYED на Дзиґареві, n — ключ повернуто, скільки лишилося. SWEPT на Дзиґареві, yaw — звідки пішла стрілка. BIRD від at на a, yaw, b за n тактів. VENTED — пара з котла. PATCHED — трубу залатано, n скільки ще. DUG — Гвинтик викопав ящик. */
    public static final int HOPPED = 1270, SPRUNG = 1271, RUNG = 1272, TOOK = 1273, ZAPPED = 1274, KEYED = 1275, SWEPT = 1276, BIRD = 1277, VENTED = 1278, PATCHED = 1279, DUG = 1280;
    /** Гремлін. COG n 1 зайва, a швидкість. ENGINE n черговість, a зламано, b і yaw — де наступна. DOMINO yaw куди, n вид, a спрацював. BUTTON. KEG. LOOT n річ. BUNDLE a шум. SCALES a скільки лусок. */
    public static final int COG = 160, ENGINE = 161, DOMINO = 162, BUTTON = 163, KEG = 164, LOOT = 165, BUNDLE = 166, SCALES = 167;
    /** Домовик. DOOR n 0 тихо, 1 друг, 2 чужий, a чи відчинено. THING n річ. PLACE n річ, a чи на місці. GUEST n натяк, a настрій. STOVE a жар, b міцність. HUT a цілі стіни. */
    public static final int DOOR = 170, THING = 171, PLACE = 172, GUEST = 173, STOVE = 174, HUT = 175;
    /** Коваль. BUG a скільки зірок збито. HEARTH a жар. ANVIL a жар, b удари. TROUGH. RUBBLE a скільки лишилося. SCRAP n клапоть. FORGE a жар, b міцність. TEMPER n загартовані частини. */
    public static final int BUG = 180, HEARTH = 181, ANVIL = 182, TROUGH = 183, RUBBLE = 184, SCRAP = 185, FORGE = 186, TEMPER = 187;
    /** Паровик. STATION a скільки до розкладу, b де ми, n чи прибули. STRETCHER a спокій. STOP n хто чекає. BREAK — розбита колія. */
    public static final int STATION = 190, STRETCHER = 191, STOP = 192, BREAK = 193;
    /** Разові рас механізмів. */
    public static final int STOKE = 1040, CRASH = 1041, CLICK = 1042, WIND = 1043, SPARK = 1044, BOOM = 1045, STEAL = 1046, TAP = 1047, FEED = 1048, FORGED = 1049, QUENCH = 1050, REPAIR = 1051, REBUILT = 1052;
    /** Разові цих чотирьох рас. */
    public static final int CLANG = 1000, PULL = 1001, SMOKE = 1002, CAW = 1003, MERCY = 1004, ASH = 1005, SNAP = 1006, MORPH = 1007, STOMPED = 1010, DONG = 1011, BEAT = 1012, ROCK = 1013,
            FREEZE = 1020, SHATTER = 1021, TRADE = 1030, HORNS = 1031, SWAP = 1032, OPEN = 1033, ALARM = 1034, BRAND = 1035, SIGN = 1036;

    /** Небо. SHIP a цілий, b швидкість, n див. Sail.style. YARD a скільки зібрано. PUFF — хмарка. PIER. HOOP n 0 наступне, 1 далі, 2 пройдене, 3 повз, вище біта 4 вид: 0 вітрило, 1 вітер. CHART n клапоть. PIRATE a ціла. CAPTAIN. TREASURE — скарб острова. BURNT — розбитий корабель. */
    public static final int SHIP = 200, YARD = 201, PUFF = 202, PIER = 203, HOOP = 204, CHART = 205, PIRATE = 206, CAPTAIN = 207, TREASURE = 208;
    /** Грифон. FEATHER n яка. THERMAL n висота стовпа. NEST n 1 порожнє, 2 з пташеням. EGG a тріщини, b переляк. CHICK — пташеня на плечі. WINDY — дух вітру. ALOFT a скільки ще можна стояти. */
    public static final int FEATHER = 210, THERMAL = 211, NEST = 212, EGG = 213, CHICK = 214, WINDY = 215, ALOFT = 216;
    /** Громовик. SPARKS n ударів. MARKED — той, що світиться. AIM a скільки до удару, n 1 золоте. PYLON n номер, від'ємний — уже віддано. CHARGE a заряд. GIANT a здоров'я. HEXES n пластин. */
    public static final int SPARKS = 220, MARKED = 221, AIM = 222, PYLON = 223, CHARGE = 224, GIANT = 225, HEXES = 226;
    /** Левітан. SCALE n вантажі по два біти, a вага. LEVEL — світна площина. BURDEN n що в руках. PULL n куди тягне, a скільки лишилось. TILT a і b нахил. LOAD a висота, b вага. LOCK n три кільця. ISLE a піднявся, b цілий. */
    public static final int SCALE = 230, LEVEL = 231, BURDEN = 232, PULLED = 233, TILT = 234, LOAD = 235, LOCK = 236, ISLE = 237;
    /** Разові рас неба. Постріли: at — куди влучить, n — за скільки тактів. */
    public static final int SPLINTER = 1060, CANNON = 1061, MAST = 1062, BURST = 1063, PIECE = 1064, WRECK = 1065, HOOKED = 1066, SLAPPED = 1067, HATCH = 1070, CRACKED = 1071, FLAP = 1072, DIVED = 1073, SHRIEK = 1074, ZAP = 1080, RISEN = 1081, PLATED = 1082,
            FLIP = 1090, CHIME = 1091, FREED = 1092, SHOVE = 1093;

    /** Разові Вовкулаки. MORPH n 0 стає звіром, 1 людиною. HOWLED — виття гравця. NETTED сітка летить за n тактів, SOUL і HEARTED летять від at на a, yaw, b. FLIPPED — перекинувся через пеньок. SNAPPED капкан, TORN вирвався, GONEWHITE олень пішов. */
    public static final int HOWLED = 1008, NETTED = 1009, FLIPPED = 1014, SOUL = 1015, SNAPPED = 1016, TORN = 1017, GONEWHITE = 1018, HEARTED = 1019;

    /** Космос. SKY n світ, a радіус/100 — небо над майданчиком. MASTER n хто з {@link ua.rasy.folk.Masters}, a здоров'я, b друга половина бою. */
    public static final int SKY = 240, MASTER = 241;
    /** Зорянин. STARS yaw — куди дивився на початку, n п'ять бітів запалених і яка зараз під прицілом, a скільки втримано. PIT a скільки ще світиться. HULK n які частини стоять, a скільки полагоджено. SCRAPS і HAUL n частина.
     *  SCOPE n який малюнок шукати. SKIES yaw, n чотири малюнки по чотири біти й п'яте — котрий під прицілом. PULSAR n послання, довжина з п'ятого біта, коло з восьмого, age — такт. KEYS n 0 коротко, 1 довго. */
    public static final int STARS = 250, PIT = 251, HULK = 252, SCRAPS = 253, HAUL = 254, SCOPE = 255, SKIES = 256, PULSAR = 257, KEYS = 258;
    /** Селеніт. LEDGE n 0 справжній, 1 хибний, 2 невідомо, 3 під ногами. STONE yaw — куди тінь. MIRROR n 1 чи 2. GEM n який, a світить. RAY yaw, a довжина/100, b сила, n номер. */
    public static final int LEDGE = 260, STONE = 261, MIRROR = 262, GEM = 263, RAY = 264, BEAMER = 265;
    /** Порожняк. HOLDER a скільки до стрибка. WALLS a скільки до зсуву, b прозора. SPOT n 1 — є де стати. RIFT n чого хоче, a закрито. MASK n хто, з четвертого біта про кого, з восьмого каже «бреше». */
    public static final int HOLDER = 270, WALLS = 271, SPOT = 272, RIFT = 273, MASK = 274;
    /** Магмар. WARMTH a близько, b остиг. SLAG a скільки ще триматиметься. SMELTER a жар, b час. PUMP n 0 міх, 1 вода. SEALS n відчинено. RUNE n знак. */
    public static final int WARMTH = 280, SLAG = 281, SMELTER = 282, PUMP = 283, SEALS = 284, RUNE = 285;
    /** Разові космосу; у прийомів майстрів n — за скільки тактів, з восьмого біта хто б'є. */
    public static final int METEOR = 1100, STARLIT = 1101, FIXED = 1102, LIFTOFF = 1103, TREMBLE = 1104, VANISH = 1110, MOONBEAM = 1111, TURNED = 1112, BLINKED = 1120, CAUGHT = 1121, GIVEN = 1122, FOUND = 1130, SUNK = 1131, STOKED = 1132,
            RINGED = 1140, FALLING = 1141, LANCED = 1142, DRAWN = 1143, SPUN = 1144, GAZED = 1145, FELLED = 1146;

    /** GUISE на істоті спроби: n раса, з восьмого біта роль — у чому її малювати. */
    public static final int GUISE = 300;
    /** Кінець речей квесту. GONE на гравцеві: усе його розпадається, a 1 — виконано, n раса. PUFFED — щезла істота, a зріст. LIFTED — щез блок n, a 1 — виконано, b раса. SPENT — щез предмет із рук, n раса. */
    public static final int GONE = 1200, PUFFED = 1201, LIFTED = 1202, SPENT = 1203;
    /** Разові склепу. ANCIENT на Предкові, n — прийом із {@link ua.rasy.upyr.Crypt}. BLED від істоти до чаші: a, b, yaw — зсув по x, z, y. SPIKED n — за скільки тактів удар. */
    public static final int ANCIENT = 1210, BLED = 1211, SPIKED = 1212, SIPPED = 1213, CREAK = 1214, ENTERED = 1215;

    /** ACTED на істоті: n — прийом, далі рухає модель. POTTED летить від at на a, yaw, b по x, y, z за n тактів. SMASH — корені б'ють тут. SCATTER — паросток прощається, n 1 — стає деревом. JET — струмінь води на a, yaw, b. */
    public static final int ACTED = 1220, POTTED = 1221, SMASH = 1222, SCATTER = 1223, JET = 1224;

    /** Разові вівтарів. HOP від at на a, yaw, b — вогонь перестрибнув, n такти. GUST a, b — куди дме, n — за скільки тактів. NOTED n — нота кристала. TURNS — дзеркало повернулося. */
    public static final int HOP = 1230, GUST = 1231, NOTED = 1232, TURNS = 1233;

    /** CHARGED на гравцеві: стихія зарядила його удар, n 0 вогонь, 1 мороз, 2 отрута, 3 пара. */
    public static final int CHARGED = 310;
    /** Разові навичок. HAMMER падає сюди за n тактів. ORE шип руди: n — за скільки тактів, з восьмого біта яка руда, a зріст. STUNNED і RELEASED на істоті, a її зріст, n такти чи стихія. DUSTED хмара пилу, a радіус.
     *  KITCHEN летить від at на a, yaw, b за n тактів, з восьмого біта що саме. UNSCREWED на істоті, a її зріст, n щабель. DOORWAY двері серед поля, yaw куди. */
    public static final int HAMMER = 1300, ORE = 1301, STUNNED = 1302, RELEASED = 1303, DUSTED = 1304, KITCHEN = 1305, UNSCREWED = 1306, DOORWAY = 1307;

    private static final double RANGE = 96;

    public static Look at(int kind, Vec3 at) { return new Look(kind, -1, at, 0, 0, 0, 0, 0); }
    public static Look at(int kind, BlockPos at) { return at(kind, at.getBottomCenter()); }
    public static Look on(int kind, Entity e) { return new Look(kind, e.getId(), e.position(), e.getYRot(), 0, 0, 0, 0); }

    public Look v(double a, double b) { return new Look(kind, entity, at, yaw, (float) a, (float) b, n, age); }
    public Look at(Vec3 to) { return new Look(kind, entity, to, yaw, a, b, n, age); }
    public Look n(int n) { return new Look(kind, entity, at, yaw, a, b, n, age); }
    public Look yaw(double y) { return new Look(kind, entity, at, (float) y, a, b, n, age); }
    public Look age(int t) { return new Look(kind, entity, at, yaw, a, b, n, t); }

    /** Від точки до точки: зсув лягає в a, yaw і b. */
    public static Look from(int kind, Vec3 at, Vec3 to) { return at(kind, at).v(to.x - at.x, to.z - at.z).yaw(to.y - at.y); }

    /** Та сама річ щосекунди має той самий ключ. */
    public long key() { return kind * 1_000_003L ^ (kind == LOAD || kind == RAY ? (n & 0xfffff) * 131L + 11 : kind == BANDITS || kind == WINDY ? 3 : entity >= 0 ? entity * 31L + 7 : BlockPos.containing(at).asLong()); }
    public boolean cue() { return kind >= 1000 || kind >= SEAL && kind < 100; }

    /** Показує всім поруч; сам гравець бачить завжди. */
    public static void show(ServerPlayer p, List<Look> all) {
        if (all.isEmpty()) return;
        for (ServerPlayer o : p.serverLevel().players()) {
            if (o == p) { tell(p, all); continue; }
            List<Look> near = all.stream().filter(l -> l.at.distanceToSqr(o.position()) < RANGE * RANGE).toList();
            if (!near.isEmpty()) PacketDistributor.sendToPlayer(o, new RasyNet.Scene(p.getId(), near));
        }
    }

    public static void show(ServerPlayer p, Look... all) { show(p, List.of(all)); }

    /** Показує лише цьому гравцеві. */
    public static void tell(ServerPlayer p, List<Look> all) { PacketDistributor.sendToPlayer(p, new RasyNet.Scene(p.getId(), all)); }

    static final StreamCodec<RegistryFriendlyByteBuf, Look> CODEC = StreamCodec.of((b, l) -> {
        b.writeVarInt(l.kind); b.writeVarInt(l.entity + 1); b.writeVec3(l.at); b.writeFloat(l.yaw); b.writeFloat(l.a); b.writeFloat(l.b); b.writeInt(l.n); b.writeVarInt(l.age);
    }, b -> new Look(b.readVarInt(), b.readVarInt() - 1, b.readVec3(), b.readFloat(), b.readFloat(), b.readFloat(), b.readInt(), b.readVarInt()));
}
