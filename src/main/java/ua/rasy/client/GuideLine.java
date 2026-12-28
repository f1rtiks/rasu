package ua.rasy.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import ua.rasy.*;
import ua.rasy.client.gfx.Races;

/**
 * Лінія над землею, що веде до мети квесту. Уся робота на клієнті: сервер каже лише, де мета.
 * Кінець лінії стоїть, доки до нього більше ніж NEAR блоків, а тоді плавно тікає на FAR. Відійшов далі ніж LOST або довго не бачить лінії — стара тане, нова росте від гравця.
 */
@EventBusSubscriber(modid = Rasy.ID, value = Dist.CLIENT)
public final class GuideLine {
    static final int COUNT = 3;
    static final KeyMapping KEY = new KeyMapping("key.rasy.guide", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, InputConstants.KEY_H, "key.categories.rasy");
    private static final double FAR = 15, NEAR = 5, LOST = 15, LIFT = .07, FROM = 1.2, HOLD = .5, DRAIN = .3, MELT = .6;
    /** Скільки тактів між пошуками й скільки клітинок за такт. */
    private static final int REST = 10, CELLS = 500;

    /** Лінія на своєму шляху: s — де гравець, head — де кінець, k — наскільки ще видно, seed — свій малюнок розривів. */
    private static final class Line {
        final LinePath path;
        final double seed = Math.random() * 1000;
        double s, head, speed, k = 1;
        boolean go = true;
        private final List<double[]> bits = new ArrayList<>();

        Line(LinePath path) { this.path = path; }

        /** Чи є тут шматок лінії: вони різної довжини, між ними короткі розриви. */
        boolean solid(double u) {
            while (bits.isEmpty() || bits.getLast()[1] < u) {
                int i = bits.size();
                double a = i == 0 ? 0 : bits.getLast()[1] + .3 + .45 * hash(i + seed, 8);
                bits.add(new double[]{a, a + 4 + 5 * hash(i + seed, 3)});
            }
            for (int i = bits.size() - 1; i >= 0; i--) if (u > bits.get(i)[0]) return u < bits.get(i)[1];
            return false;
        }

        /** Де починається лінія: у польоті далі від обличчя. */
        double from() { return path.air ? 3 : FROM; }

        /** Наскільки початок лінії в польоті опущено чи піднято, щоб він був під гравцем; за join блоків різниця рівно сходить на нуль: зазвичай аж на кінці, а перед деревом чи схилом раніше, щоб пройти над ними. */
        double shift, join;
        double y(double u) { return path.y(u) + (path.air ? shift * c1(1 - (u - s) / Math.max(1, Math.min(join, head - s))) : 0); }

        /** У польоті далека частина товща, щоб її було видно. */
        double wide(double u) { return path.air ? 1 + Math.max(0, u - s) / 110 : 1; }

        /** Товщина в точці: розриви, тонший початок біля гравця й кінець. */
        double size(double u) {
            if (u < s + from() - 1e-6 || u > head + 1e-6 || !solid(u)) return 0;
            return ease(k) * (.5 + .5 * ease((u - s - from()) / (path.air ? 8 : 1.5))) * (.5 + .5 * ease((head - u) / 1.8));
        }
    }

    private static Line now, old;
    private static LinePath.Search search;
    /** Для чого шукаємо: новий шлях від гравця чи продовження теперішнього. */
    private static boolean fresh;
    private static BlockPos begin;
    private static double beginX, beginZ, held, before, speed, time;
    /** Що купуємо й скільки ще тактів чекати відповіді сервера: пошук споруди триває до кількох секунд. */
    private static RasyNet.Offer asked;
    private static int waiting;
    private static final int PATIENCE = 300;
    /** Скільки тактів поспіль лінії не видно і скільки з цим миримося. */
    private static int unseen;
    private static final int BLIND = 30;
    private static int rest, gx, gz;
    /** Скільки шляху тримати порахованим за кінцем лінії й скільки з нього вже не чіпати. */
    private static final double AHEAD = 36, HIDDEN = 8;
    /** Стик, від якого рахуємо продовження. */
    private static Integer joint;
    private static boolean aimed, sent, lost;
    private static int gy = RasyNet.Quest.FLAT;
    private static int[] demo;
    private static Vec3 was;
    private static Level world;
    private static long last;

    private static double hash(double x, double y) { double s = Math.sin(x * 127.1 + y * 311.7) * 43758.5453; return s - Math.floor(s); }
    private static double c1(double v) { return Math.max(0, Math.min(1, v)); }
    private static double ease(double k) { k = c1(k); return k * k * (3 - 2 * k); }

    /** Чи є зараз лінія. */
    static boolean shown() { return now != null; }
    static String keyName() { return KEY.getTranslatedKeyMessage().getString(); }
    /** Скільки клавішу купівлі вже утримують, 0..1. */
    static double held() { return before + (held - before) * Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true); }
    /** Чи купівлю вже надіслано, а сервер ще шукає місце. */
    static boolean waiting() { return waiting > 0; }

    // ── такт ───────────────────────────────────────────────────────────────

    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level != world) { drop(); old = null; was = null; world = mc.level; held = before = 0; waiting = 0; if (p == null) return; }
        if (mc.isPaused()) return;
        hold(mc, p);
        aim(p);
        if (!aimed) { if (now != null) melt(); search = null; rest = 0; aloft = 0; return; }
        if (flying(p)) { sky(p); return; }
        if (rest > 0) rest--;
        if (search != null && search.run(CELLS)) found();
        if (search != null) return;
        if (now == null) { if (rest == 0) seek(p); return; }
        LinePath w = now.path;
        if (w.air) { if (rest == 0) land(p); return; }
        double me = Math.hypot(p.getX() - w.x(now.s), p.getZ() - w.z(now.s)), high = p.onGround() ? w.off(now.s, p.getY()) : 0;
        double shift = Math.hypot(gx - w.goalX, gz - w.goalZ), left = Math.hypot(gx - p.getX(), gz - p.getZ());
        boolean moved = shift > Math.max(4, left * .25);
        if (p.tickCount % 5 == 0) unseen = me < 2.5 && high < 2 || seen(p, now) ? 0 : unseen + 5;
        // біля глухого кута шукаємо знову, лише коли гравець відійшов: інакше лінія метушилася б туди-сюди
        boolean stuck = w.closed && !w.there && now.head - now.s < NEAR && Math.hypot(p.getX() - beginX, p.getZ() - beginZ) > 6;
        boolean stale = p.tickCount % 20 == 0 && w.stale(now.s, now.head + 2);
        lost = Math.hypot(me, high) > LOST || unseen >= BLIND || moved && left < FAR * 3 || stale;
        if (rest > 0) return;
        if (lost || stuck) seek(p);
        else if (moved || !w.closed && w.end() - now.head < AHEAD) more(p);
    }

    /** Скільки тактів поспіль під ногами немає землі. */
    private static int aloft;
    /** Довжина лінії в польоті й відхід убік та за висотою, після якого вона росте заново. */
    private static final double LONG = 160, DRIFT = 24, SINK = 32, UNDER = 4;

    /** Елітри, літальні навички, корабель чи дракон; звичайний стрибок або падіння зі сходинки не рахується. */
    private static boolean flying(LocalPlayer p) {
        var ride = p.getRootVehicle();
        if (p.isFallFlying() || p.getAbilities().flying) aloft = LinePath.start(p.level(), p.blockPosition()) == null ? 25 : aloft + 2;      // підстрибнув над самою землею — ще не політ
        else if (ride.onGround() || ride.isInWater() || p.onClimbable() || LinePath.start(p.level(), p.blockPosition()) != null) aloft = 0;
        else aloft++;
        return aloft >= 25;
    }

    /** Лінія в польоті: тягнеться від гравця повітрям, а намальоване лишається на місці. */
    private static void sky(LocalPlayer p) {
        search = null;
        if (now == null || !now.path.air || strayed(p)) {
            LinePath w = LinePath.sky(p.level(), p.getX(), Math.max(p.getY() - UNDER, low(p)), p.getZ(), gx, gz);
            melt();
            now = new Line(w);
            now.speed = speed;
            w.fly(LONG + HIDDEN, gx, gz, gy);
            now.head = Math.min(w.end(), LONG * .4);
            unseen = 0;
        }
        now.path.fly(now.head + HIDDEN + speed * .3, gx, gz, gy);
    }

    /** Найнижче місце для лінії під гравцем. */
    private static double low(LocalPlayer p) { return LinePath.floorAt(p.level(), p.getX(), p.getY(), p.getZ()) + 1.2; }

    private static boolean strayed(LocalPlayer p) {
        LinePath w = now.path;
        return Math.hypot(p.getX() - w.x(now.s), p.getZ() - w.z(now.s)) > DRIFT || Math.abs(p.getY() - UNDER - w.y(now.s)) > SINK;
    }

    /** Приземлився: повітряна лінія тане, щойно знайдено дорогу по землі. */
    private static void land(LocalPlayer p) { lost = true; seek(p); if (begin == null) search = null; }

    /** Перераховує хвіст шляху, якого ще не видно, щоб лінія дивилася далеко вперед. */
    private static void more(LocalPlayer p) {
        LinePath w = now.path;
        joint = w.joint(now.head + HIDDEN + speed * 2);
        if (joint == null) joint = w.tail();
        if (joint < 0) { rest = REST; return; }
        fresh = false;
        search = new LinePath.Search(p.level(), w.cell(joint), w.before(joint), gx, gz);
    }

    /** Мета з пакета квесту або зразок, поки відкрито вкладку лінії в меню. */
    private static void aim(LocalPlayer p) {
        RasyNet.Quest q = QuestOverlay.quest();
        boolean menu = OverlayScreen.showsLine();
        gy = q.goal() ? q.y() : RasyNet.Quest.FLAT;
        aimed = OverlayConfig.LINE_SHOW.get() && !p.isSpectator() && (q.goal() || menu);
        if (q.goal()) { demo = null; gx = q.x(); gz = q.z(); }
        else if (menu) {
            if (demo == null) { double a = Math.toRadians(p.getYRot()); demo = new int[]{Mth.floor(p.getX() - Math.sin(a) * 40), Mth.floor(p.getZ() + Math.cos(a) * 40)}; }
            gx = demo[0]; gz = demo[1];
        } else demo = null;
        if (aimed && Math.hypot(gx + .5 - p.getX(), gz + .5 - p.getZ()) < 3) aimed = false;
    }

    /** Чи є між очима гравця й хоч якимось шматком лінії чиста дорога; куди він дивиться, байдуже. */
    private static boolean seen(LocalPlayer p, Line l) {
        Vec3 eye = p.getEyePosition();
        double to = Math.min(l.head, l.path.end());
        for (double u = Math.min(to, l.s + FROM); u <= to; u += 1.5) {
            Vec3 at = new Vec3(l.path.x(u), l.y(u) + .3, l.path.z(u));
            if (p.level().clip(new ClipContext(eye, at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS) return true;
        }
        return false;
    }

    private static void seek(LocalPlayer p) {
        rest = REST;
        unseen = 0;
        begin = LinePath.start(p.level(), p.blockPosition());
        if (begin == null) return;
        beginX = p.getX(); beginZ = p.getZ();
        fresh = true;
        search = new LinePath.Search(p.level(), begin, null, gx, gz);
    }

    private static void found() {
        LinePath.Search f = search;
        search = null;
        rest = REST;
        List<LinePath.Point> cells = f.road();
        if (!f.worth()) return;                                   // далі світ ще не завантажено, спитаємо згодом
        boolean end = f.there || !f.far;                          // не дійшли ні до мети, ні до межі пошуку: далі не пройти
        if (!fresh) {
            if (now == null) return;
            LinePath w = now.path;
            // лінія за час пошуку вже дійшла до стику: спробуємо далі
            if (joint != w.tail() && w.safe(joint) <= now.head + .5) return;
            // далі не пройти: лишаємо старий хвіст, якщо новий не ближчий до мети
            if (end && !f.there) { rest = 60; if (cells.isEmpty() || left(cells.getLast().cell()) > left(w.last()) - 2) return; }
            w.cut(joint);
            w.goalX = gx; w.goalZ = gz;
            w.add(cells, end, f.there);
            return;
        }
        if (cells.size() < 2) { rest = 60; return; }
        // новий глухий кут не ближчий за старий: лишаємо стару лінію
        if (end && !f.there && !lost && now != null && now.path.closed && left(cells.getLast().cell()) > left(now.path.last()) - 2) { rest = 60; return; }
        LinePath w = new LinePath(world, begin, beginX, beginZ, gx, gz);
        w.add(cells, end, f.there);
        // мета лише посунулась: нова лінія одразу тієї ж довжини
        boolean same = now != null && Math.hypot(w.x(3) - now.path.x(now.s + 3), w.z(3) - now.path.z(now.s + 3)) < 2.5;
        double gap = same ? now.head - now.s : 1.5, v = same ? now.speed : speed;
        melt();
        now = new Line(w);
        now.head = Math.min(w.end(), gap);
        now.speed = v;
        if (end && !f.there) rest = 60;
    }

    private static double left(BlockPos a) { return Math.hypot(gx - a.getX(), gz - a.getZ()); }

    private static void melt() { if (now != null) old = now; now = null; }
    private static void drop() { now = null; search = null; rest = 0; }

    /** Клавішу справді тримають: інший мод на тій самій клавіші або щойно закрите вікно не мають її відбирати. */
    private static boolean pressed(Minecraft mc) {
        if (mc.screen != null) return false;
        InputConstants.Key k = KEY.getKey();
        return KEY.isDown() || k.getType() == InputConstants.Type.KEYSYM && k != InputConstants.UNKNOWN && mc.isWindowActive() && InputConstants.isKeyDown(mc.getWindow().getWindow(), k.getValue());
    }

    /** Утримана клавіша купує шлях; щоб купити ще раз, її треба відпустити. Відпущена раніше — кнопка плавно спадає, а не гасне. */
    private static void hold(Minecraft mc, LocalPlayer p) {
        RasyNet.Offer o = QuestOverlay.quest().offer();
        boolean down = pressed(mc);
        before = held;
        if (waiting > 0) {                                        // сервер шукає місце: кнопка лишається повною, доки він не відповість
            if (--waiting > 0 && o.equals(asked)) { held = 1; return; }
            waiting = 0;
            before = held = 0;
        }
        if (!down) sent = false;
        if (!down || sent || o.price() <= 0 || p.experienceLevel < o.price()) { held = Math.max(0, held - .05 / DRAIN); return; }
        held = Math.min(1, held + .05 / HOLD);
        if (held < 1) return;
        sent = true;
        asked = o;
        waiting = PATIENCE;
        PacketDistributor.sendToServer(new RasyNet.Action(RasyNet.GUIDE, 0));
    }

    // ── кадр ───────────────────────────────────────────────────────────────

    /** Рух гравця вздовж шляху й кінця лінії. */
    private static void move(Vec3 at, double dt) {
        if (was != null && dt > 0) {
            double v = Math.hypot(at.x - was.x, at.z - was.z) / dt;
            speed += (Math.min(v, 40) - speed) * Math.min(1, dt * 6);
        }
        was = at;
        if (old != null && (old.k -= dt / MELT) <= 0) old = null;
        Line n = now;
        if (n == null) return;
        double best = 1e9, s = n.s, far = n.path.air ? LONG : FAR, near = n.path.air ? far - 6 : NEAR;
        // гравець може йти осторонь і зрізати кут, тож дивимось далеко вперед, але дальше місце має бути помітно ближчим
        for (double u = Math.max(0, n.s - 3); u <= Math.min(n.path.end(), n.s + (n.path.air ? 40 : far + near)); u += n.path.air ? .4 : .1) {
            double d = Math.hypot(n.path.x(u) - at.x, n.path.z(u) - at.z) + .3 * Math.max(0, Math.abs(u - n.s) - 1);
            if (d < best) { best = d; s = u; }
        }
        n.s += (s - n.s) * Math.min(1, dt * 15);
        if (n.path.air) n.shift += (Math.max(at.y - UNDER, n.path.roof(at.x, at.y, at.z) + 1.2) - n.path.y(n.s) - n.shift) * Math.min(1, dt * 4);
        double gap = n.head - n.s;
        if (n.path.air) {
            double to = n.shift < 0 ? n.path.rise(n.s, -n.shift, Math.max(4, gap)) : gap;
            n.join = n.join == 0 ? to : n.join + (to - n.join) * Math.min(1, dt * (to < n.join ? 8 : 1.5));
        }
        if (gap <= near) n.go = true;
        if (gap >= far - .35) n.go = false;
        // гравець зрізав кут і опинився біля кінця лінії: кінець тікає швидше
        double want = n.go ? speed + Math.min(8 + 4 * Math.max(0, near - 1 - gap), (far - gap) * 1.5 + .6) : 0;
        n.speed += (want - n.speed) * (1 - Math.exp(-dt * (n.go ? 3.6 : 5)));
        if (n.speed < .005) n.speed = 0;
        n.head = Math.max(n.head, Math.min(n.path.end(), n.head + n.speed * dt));
    }

    @SubscribeEvent
    static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level != world) return;
        long t = System.nanoTime();
        double dt = Math.min(.05, (t - last) / 1e9);
        last = t;
        if (!mc.isPaused()) { time += dt; move(mc.player.getPosition(e.getPartialTick().getGameTimeDeltaPartialTick(true)), dt); }
        if (mc.options.hideGui) return;
        List<Sign> signs = signs(mc.player);
        if (now == null && old == null && signs.isEmpty()) return;
        Vec3 c = e.getCamera().getPosition();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (Line l : new Line[]{now, old}) if (l != null) draw(b, l, c);
        for (Sign s : signs) arrow(b, s, c);
        MeshData m = b.build();
        if (m == null) return;
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        BufferUploader.drawWithShader(m);
        RenderSystem.enableCull();
        for (Sign s : signs) label(mc, e.getCamera(), s.x, s.y - .55, s.z, Rasy.t(s.up > 0 ? "guide.up" : "guide.down", Math.abs(s.up)).getString(), s.k);
    }

    // ── спуск і підйом ─────────────────────────────────────────────────────

    /** Стрілка над місцем, де треба вгору чи вниз; up — на скільки блоків, k — наскільки видно. */
    private record Sign(double x, double y, double z, int up, double k) {}

    /** Відстань, з якої мета вважається просто над чи під гравцем, і найменший перепад, вартий стрілки. */
    static final double OVER = 8, TALL = 5;

    /** Скільки блоків угору чи вниз до мети, коли гравець уже над нею або під нею; 0 — рівно чи невідомо. */
    static int climb(LocalPlayer p) {
        RasyNet.Quest q = QuestOverlay.quest();
        if (!q.goal() || q.y() == RasyNet.Quest.FLAT || Math.hypot(q.x() + .5 - p.getX(), q.z() + .5 - p.getZ()) > OVER) return 0;
        double d = q.y() - p.getY();
        return Math.abs(d) < TALL ? 0 : (int) Math.round(d);
    }

    private static List<Sign> signs(LocalPlayer p) {
        List<Sign> o = new ArrayList<>();
        if (!OverlayConfig.LINE_SHOW.get()) return o;
        if (now != null) for (LinePath.Cliff c : now.path.cliffs) {
            double k = Math.min(ease((now.head - c.u()) / 1.5), ease((c.u() - now.s + 1.5) / 1.5)) * ease(now.k);
            double u = c.up() > 0 ? Math.max(0, c.u() - 2.8) : c.u();                 // перед стіною, щоб лінія не перекривала напис
            if (k > .05) o.add(new Sign(now.path.x(u), c.ground() + 1.9, now.path.z(u), c.up(), k));
        }
        int up = climb(p);
        if (up != 0) o.add(new Sign(gx + .5, p.getY() + 1.9, gz + .5, up, 1));
        return o;
    }

    private static final String[] ARROW = {"..###..", "..###..", "..###..", "#######", ".#####.", "..###..", "...#..."};

    /** Піксельна стрілка обличчям до гравця, що похитується туди, куди треба. */
    private static void arrow(BufferBuilder b, Sign s, Vec3 c) {
        double x = s.x - c.x, z = s.z - c.z, far = Math.max(.01, Math.hypot(x, z)), sx = -z / far, sz = x / far, px = .11 * s.k * Math.max(1, far / 10), dir = s.up > 0 ? -1 : 1;
        double y = s.y - c.y + .35 - dir * .12 * Math.sin(time * 5);
        int color = Races.ALL[Math.max(0, InventoryButton.race())].color;
        for (int pass = 0; pass < 2; pass++) for (int j = 0; j < 7; j++) for (int i = 0; i < 7; i++) if (ARROW[j].charAt(i) == '#') {
            double g = pass == 0 ? .9 : 0, back = pass == 0 ? .02 : 0, u0 = (i - 3.5 - g) * px, u1 = (i - 2.5 + g) * px, v0 = y - dir * (j - 3.5 - g) * px, v1 = y - dir * (j - 2.5 + g) * px;
            double ox = x + x / far * back, oz = z + z / far * back;
            int col = pass == 0 ? 0xFF140A0C : tone(0, color, j / 8.0 * -dir, i == 2 || j == 3 ? 1 : 0, 0, hash(i, j));
            quad(b, col, new double[]{ox + sx * u0, v0, oz + sz * u0}, new double[]{ox + sx * u1, v0, oz + sz * u1}, new double[]{ox + sx * u1, v1, oz + sz * u1}, new double[]{ox + sx * u0, v1, oz + sz * u0});
        }
    }

    /** Напис у світі обличчям до гравця; здалеку більшає, щоб читався. */
    private static void label(Minecraft mc, net.minecraft.client.Camera cam, double wx, double wy, double wz, String s, double k) {
        if (k < .1) return;
        Vec3 c = cam.getPosition();
        double x = wx - c.x, y = wy - c.y, z = wz - c.z;
        float size = (float) (.025 * Math.max(1, Math.sqrt(x * x + y * y + z * z) / 7));
        PoseStack m = new PoseStack();
        m.translate(x, y, z);
        m.mulPose(cam.rotation());
        m.scale(size, -size, size);
        var text = net.minecraft.network.chat.Component.literal(s).getVisualOrderText();
        var buffers = mc.renderBuffers().bufferSource();
        int a = (int) (255 * k) << 24;
        mc.font.drawInBatch8xOutline(text, -mc.font.width(text) / 2f, 0, a | 0xFFE08A, a | 0x140A0C, m.last().pose(), buffers, 0xF000F0);
        buffers.endBatch();
    }

    // ── вигляд ─────────────────────────────────────────────────────────────

    /** Тон клітинки малюнка, як у текстур гри: шість сходинок; світла хвиля біжить до мети. face: 0 верх, 1 боки, 2 торці, 3 низ. */
    private static int tone(int look, int color, double u, int cell, int face, double r) {
        int a = (int) Math.floor(u * 8);
        double z = .5 + .5 * Math.sin(a * .16 - time * 4), n = look == 0 ? (cell == 0 || cell == 3 ? .34 : .62) + .24 * (r - .5)
                : look == 1 ? Math.floorMod(a / 2, 2) == 0 ? .68 : .3 : .32 + .36 * hash(Math.floor(u * 4 + .01), 9) + .16 * (r - .5);
        n = Math.floor((n + .4 * z * z * z * z) * 6 + .5) / 6;
        double shade = face == 0 ? 1 : face == 1 ? .72 : .84;
        int o = 0xFF;
        for (int i = 16; i >= 0; i -= 8) {
            double v = (color >> i & 255) / 255.0;
            v = n < .5 ? v * (.55 + .45 * n * 2) : v + (1 - v) * Math.min(1, (n - .5) * 1.15);
            o = o << 8 | (int) Math.round(255 * c1(v * shade));
        }
        return o;
    }

    private static void quad(BufferBuilder b, int color, double[] p, double[] q, double[] r, double[] s) {
        for (double[] v : new double[][]{p, q, r, s}) b.addVertex((float) v[0], (float) v[1], (float) v[2]).setColor(color);
    }

    private static double[] mix(double[] a, double[] b, double k) { return new double[]{a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k}; }

    private static void draw(BufferBuilder b, Line l, Vec3 c) {
        int look = OverlayConfig.LINE_VARIANT.get() - 1, color = Races.ALL[Math.max(0, InventoryButton.race())].color;
        double big = OverlayConfig.LINE_SIZE.get() / 100.0 * (l.path.air ? 3.5 : 1), grid = l.path.air ? 2 : 8, from = l.s + l.from(), to = Math.min(l.head, l.path.end());
        if (to <= from) return;
        if (look == 2) { cubes(b, l, c, color, big, from, to); return; }
        double wide = big * (look == 1 ? .055 : .115), tall = big * (look == 1 ? .1 : .15);
        int cells = look == 1 ? 2 : 4;
        double[][] prev = null;
        double pu = 0;
        for (double u = from; ; u = Math.min(to, (Math.floor(u * grid + 1e-6) + 1) / grid)) {
            double k = l.size(u) * l.wide(u);
            double[][] cut = null;
            if (k > .02) {
                double a = l.path.turn(u), w = wide * k, h = tall * k, x = l.path.x(u) - c.x, z = l.path.z(u) - c.z, y = l.y(u) - c.y + LIFT + (tall - h) * .3, nx = -Math.sin(a) * w, nz = Math.cos(a) * w;
                cut = new double[][]{{x - nx, y, z - nz}, {x - nx, y + h, z - nz}, {x + nx, y + h, z + nz}, {x + nx, y, z + nz}};
            }
            if (prev != null && cut != null) {
                int[][] sides = {{1, 2, 0}, {0, 1, 1}, {2, 3, 1}, {3, 0, 3}};
                double mid = (pu + u) / 2;
                for (int[] f : sides) for (int i = 0; i < cells; i++) {
                    double k0 = i / (double) cells, k1 = (i + 1) / (double) cells;
                    int col = tone(look, color, mid, i, f[2], hash(Math.floor(mid * 8), i + f[2] * 7));
                    quad(b, col, mix(prev[f[0]], prev[f[1]], k0), mix(cut[f[0]], cut[f[1]], k0), mix(cut[f[0]], cut[f[1]], k1), mix(prev[f[0]], prev[f[1]], k1));
                }
            }
            // рівні торці, як у блоків
            if (prev == null != (cut == null) || cut != null && u >= to) { double[][] q = cut == null ? prev : cut; quad(b, tone(look, color, u, 1, 2, .5), q[0], q[1], q[2], q[3]); }
            prev = cut;
            pu = u;
            if (u >= to) return;
        }
    }

    private static final int[][] BOX = {{0, 1, 0, 0, 1, 1, 1, 1, 1, 1, 1, 0, 0}, {1, 0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1}, {0, 0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0, 1},
            {0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1, 2}, {0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0, 0, 2}, {0, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1, 3}};

    /** Кубики різного розміру, що ледь гойдаються. */
    private static void cubes(BufferBuilder b, Line l, Vec3 c, int color, double big, double from, double to) {
        // на урвищі кубиків більше, щоб між ними не було дірок
        double per = l.path.air ? 1 : 4;
        for (int i = (int) Math.ceil(from * per); i < to * per; i++) for (int more = (int) Math.max(1, Math.min(16, Math.abs(l.y((i + 1) / per) - l.y(i / per)) / (l.path.air ? 1 : .3))), part = 0; part < more; part++) {
            double u = (i + part / (double) more) / per, k = l.size(u) * ease((to - u) / .9) * ease((u - from) / .5);
            if (k < .12) continue;
            double a = l.path.turn(u), cos = Math.cos(a), sin = Math.sin(a), s = big * (.085 + .035 * hash(i % 97, 2)) * (.35 + .65 * k) * l.wide(u), off = .09 * (hash(i % 89, 5) - .5);
            double x = l.path.x(u) - c.x, z = l.path.z(u) - c.z, y = l.y(u) - c.y + LIFT + .025 + .02 * Math.sin(time * 2.2 + i * .7);
            for (int[] f : BOX) {
                double[][] v = new double[4][];
                for (int q = 0; q < 4; q++) { double dx = (f[q * 3] * 2 - 1) * s, dz = (f[q * 3 + 2] * 2 - 1) * s + off; v[q] = new double[]{x + dx * cos - dz * sin, y + f[q * 3 + 1] * s * 2, z + dx * sin + dz * cos}; }
                quad(b, tone(2, color, u, 0, f[12], hash(i, f[12] * 7)), v[0], v[1], v[2], v[3]);
            }
        }
    }

    private GuideLine() {}
}
