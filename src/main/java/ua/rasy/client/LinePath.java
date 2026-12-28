package ua.rasy.client;

import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.longs.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.tags.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import ua.rasy.RasyNet;

/**
 * Шлях лінії в завантаженій частині світу. Пошук кроками обходить стіни й провалля, а знайдене стає плавною кривою:
 * відліки за STEP блока, місце двічі згладжене, висота — найвищий блок поруч, теж двічі згладжений, тож лінія не ріже землю.
 * Показані відліки більше не міняються, а ще не показаний хвіст перераховується наново, коли видно далі: так обхід починається завчасу, без зламів.
 */
final class LinePath {
    static final double STEP = .2;
    /** Радіус згладжування у відліках і скільки відліків наприкінці ще може змінити продовження. */
    private static final double STEEP = 3.5;
    private static final int R = 6, TAIL = R * 2, LAST = TAIL + R * 2;

    private final Level level;
    int goalX, goalZ;
    /** Ламана за клітинками, зглажене місце, висота землі під ним і висота лінії. */
    private final DoubleArrayList rx = new DoubleArrayList(), ry = new DoubleArrayList(), rz = new DoubleArrayList(),
            x = new DoubleArrayList(), z = new DoubleArrayList(), h = new DoubleArrayList(), y = new DoubleArrayList();
    private BlockPos last;
    /** Далі шляху немає: мета тут або глухий кут. */
    boolean closed;
    /** Дійшли до мети, а не до глухого кута. */
    boolean there;
    /** Урвище на шляху: де, скільки блоків угору (вниз менше нуля) і земля біля краю. */
    record Cliff(double u, int up, double ground) {}
    final List<Cliff> cliffs = new ArrayList<>();

    LinePath(Level level, BlockPos from, double px, double pz, int goalX, int goalZ) {
        this.level = level; this.goalX = goalX; this.goalZ = goalZ; last = from;
        rx.add(px); ry.add(ground(level, from)); rz.add(pz);
    }

    // ── у повітрі ──────────────────────────────────────────────────────────

    /** Лінія для польоту: не шукає дороги по землі, а йде до мети прямо й на одній висоті; лише над горами рівно піднімається, а біля мети спускається. */
    boolean air;
    /** Напрям кінця, радіани, його нахил і чи відомо землю попереду. */
    private double way, tilt;
    /** Просвіт над землею, найкрутіший підйом чи спуск і на скільки блоків дивитися вперед. */
    private static final double CLEAR = 8, STEEPEST = .8, AHEAD = 200;

    /** Верх землі під цим місцем. */
    static double floorAt(Level level, double px, double py, double pz) { return new LinePath(level, BlockPos.containing(px, py, pz), px, pz, 0, 0).roof(px, py, pz); }

    static LinePath sky(Level level, double px, double py, double pz, int goalX, int goalZ) {
        LinePath w = new LinePath(level, BlockPos.containing(px, py, pz), px, pz, goalX, goalZ);
        w.air = true; w.way = Math.atan2(goalZ + .5 - pz, goalX + .5 - px);
        w.x.add(px); w.y.add(py); w.z.add(pz);
        return w;
    }

    /** Домальовує політ до місця to; deep — висота мети. */
    void fly(double to, int gx, int gz, int deep) {
        goalX = gx; goalZ = gz;
        double need = 0;
        for (int i = 0; end() < to && !closed; i++) {
            int n = y.size() - 1;
            double px = x.getDouble(n), py = y.getDouble(n), pz = z.getDouble(n), left = Math.hypot(gx + .5 - px, gz + .5 - pz);
            if (left < 1.5) { closed = there = true; return; }
            // біля мети повертаємо крутіше, щоб не кружляти довкола неї
            double off = Math.IEEEremainder(Math.atan2(gz + .5 - pz, gx + .5 - px) - way, Math.PI * 2), max = STEP * Math.max(.05, 3 / left);
            way += Math.max(-max, Math.min(max, off));
            if (i % 10 == 0) need = climb(px, py, pz, left, deep);
            // спуск починається здалеку, щоб його можна було пролетіти
            double low = goal(deep, py) + 2 - py, flat = left < Math.max(50, -low * 2.5) ? Math.max(-1.2, low / left) : 0;
            tilt += (Math.min(STEEPEST, Math.max(need, flat)) - tilt) * .1;
            double nx = px + Math.cos(way) * STEP, nz = pz + Math.sin(way) * STEP, top = roof(nx, py, nz);
            if (top < -1e8 && !known(nx, nz)) return;          // далі світ ще не завантажено
            x.add(nx); y.add(Math.max(py + tilt * STEP, top + 1.5)); z.add(nz);
        }
    }

    /** Найменший нахил, з яким лінія пройде над усім, що попереду. */
    private double climb(double px, double py, double pz, double left, int deep) {
        double need = -STEEPEST;
        for (double d = 2; d <= Math.min(AHEAD, left - 4); d += d < 40 ? 3 : 6) {
            double top = crest(px + Math.cos(way) * d, py, pz + Math.sin(way) * d, way), gap = Math.min(CLEAR, 2 + left * .1);
            if (top < -1e8) return Math.max(need, 0);              // далі не видно: не знижуємось, раптом там гора
            need = Math.max(need, (top + gap - py) / d);
        }
        return need;
    }

    private double goal(int deep, double py) { double t = roof(goalX + .5, py, goalZ + .5); return t < -1e8 ? py - 2 : level.dimensionType().hasCeiling() && deep != RasyNet.Quest.FLAT ? deep : t; }

    /** Найвище місце під лінією та обабіч неї: крона збоку теж її закриває. */
    private double crest(double px, double py, double pz, double way) {
        double sx = -Math.sin(way) * 1.5, sz = Math.cos(way) * 1.5;
        return Math.max(roof(px, py, pz), Math.max(roof(px + sx, py, pz + sz), roof(px - sx, py, pz - sz)));
    }

    /** На якій відстані від s лінія, опущена на deep, має вже повернутися на свій шлях, щоб не зачепити крон і схилів; не більше за max. */
    double rise(double s, double deep, double max) {
        double best = max;
        for (double d = 3; d < best; d += 2) {
            double u = s + d, top = crest(x(u), y(u), z(u), Math.atan2(z(u + 1) - z(u - 1), x(u + 1) - x(u - 1))), room = Math.max(0, y(u) - top - 1.5);
            if (top > -1e8 && room < deep) best = Math.min(best, d / (1 - room / deep));
        }
        return Math.max(4, best);
    }

    /** Чи завантажено це місце; hasChunkAt на клієнті завжди каже «так». */
    private boolean known(double px, double pz) { return level.isLoaded(BlockPos.containing(px, level.getSeaLevel(), pz)); }

    /** Верх землі або дерев; під стелею Незеру — підлога під лінією. -1e9, поки не завантажено. */
    double roof(double px, double py, double pz) {
        BlockPos at = BlockPos.containing(px, py, pz);
        if (!known(px, pz)) return -1e9;
        if (!level.dimensionType().hasCeiling()) return level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ());
        BlockPos.MutableBlockPos q = at.mutable();
        boolean solid = !level.getBlockState(q).getCollisionShape(level, q).isEmpty();
        // у скелі шукаємо вихід угору, у повітрі — підлогу
        for (int i = 0; i < 40; i++) {
            q.move(solid ? Direction.UP : Direction.DOWN);
            if (level.isOutsideBuildHeight(q)) return -1e9;
            boolean full = !level.getBlockState(q).getCollisionShape(level, q).isEmpty() || !level.getFluidState(q).isEmpty();
            if (full != solid) return solid ? q.getY() : q.getY() + 1;
        }
        return -1e9;
    }

    BlockPos last() { return last; }
    double end() { return Math.max(0, y.size() - 1) * STEP; }

    // ── крива ──────────────────────────────────────────────────────────────

    /** Точка дороги: клітинка й місце в ній, бо пряма йде не лише через середини. */
    record Point(BlockPos cell, double x, double z) {}
    /** Де в ламаній стоїть кожна клітинка: звідси шлях можна продовжити заново. */
    private record Mark(int i, BlockPos cell) {}
    private final List<Mark> marks = new ArrayList<>();

    /** Перше місце не ближче ніж u, звідки можна перерахувати шлях далі; null — такого немає. */
    Integer joint(double u) {
        for (int k = 0; k < marks.size() - 1; k++) if (marks.get(k).i * STEP >= u) return k;
        return null;
    }

    /** Найдальший стик: від нього нічого не відкидаємо. */
    int tail() { return marks.size() - 1; }
    BlockPos cell(int joint) { return marks.get(joint).cell; }
    /** Клітинка трохи перед стиком: щоб продовження не зламалося в інший бік. */
    BlockPos before(int joint) { return marks.get(Math.max(0, joint - 4)).cell; }
    double place(int joint) { return marks.get(joint).i * STEP; }

    /** Доки лінію вже не змінить обрізання на цьому стику. */
    double safe(int joint) { return (marks.get(joint).i + 1 - LAST) * STEP; }

    /** Відкидає ще не показаний хвіст шляху після стику. */
    void cut(int joint) {
        int n = marks.get(joint).i + 1;
        last = marks.get(joint).cell;
        marks.subList(joint + 1, marks.size()).clear();
        for (DoubleArrayList v : List.of(rx, ry, rz)) v.size(n);
        for (DoubleArrayList v : List.of(x, z, h)) v.size(Math.max(0, Math.min(v.size(), n - TAIL)));
        y.size(Math.max(0, Math.min(y.size(), n - LAST)));
        cliffs.removeIf(c -> c.u > (n - 1) * STEP - 1e-6);
    }

    /** Дописує знайдену дорогу; done — далі дороги немає. */
    void add(List<Point> road, boolean done, boolean there) {
        for (Point c : road) {
            double ax = rx.getDouble(rx.size() - 1), ay = ry.getDouble(ry.size() - 1), az = rz.getDouble(rz.size() - 1);
            double bx = c.x, by = ground(level, c.cell), bz = c.z;
            if (Math.abs(by - ay) > STEEP) cliffs.add(new Cliff((rx.size() - 1) * STEP, (int) Math.round(by - ay), ay));
            int n = Math.max(1, (int) Math.round(Math.hypot(bx - ax, bz - az) / STEP));
            for (int i = 1; i <= n; i++) { double k = i / (double) n; rx.add(ax + (bx - ax) * k); ry.add(ay + (by - ay) * k); rz.add(az + (bz - az) * k); }
            last = c.cell;
            marks.add(new Mark(rx.size() - 1, c.cell));
        }
        closed = done;
        this.there = there;
        int n = rx.size();
        for (int i = x.size(); i < (done ? n : n - TAIL); i++) {
            x.add(smooth(rx, i));
            z.add(smooth(rz, i));
            h.add(probe(i));
        }
        for (int i = y.size(); i < (done ? n : n - LAST); i++) {
            double m = 0, w = 0;
            for (int a = -R; a <= R; a++) { int k = R + 1 - Math.abs(a); m += k * top(i + a); w += k; }
            y.add(m / w);
        }
    }

    /** Два проходи коробкового згладжування разом: трикутні ваги на ±2R відліків. Початок і кінець лишаються на місці. */
    private static double smooth(DoubleArrayList v, int i) {
        int reach = Math.min(TAIL, Math.min(i, v.size() - 1 - i));
        double m = 0, w = 0;
        for (int a = -reach; a <= reach; a++) { int k = reach + 1 - Math.abs(a); m += k * v.getDouble(i + a); w += k; }
        return m / w;
    }

    private double top(int i) {
        double m = -1e9;
        for (int a = -R; a <= R; a++) m = Math.max(m, h.getDouble(Math.max(0, Math.min(h.size() - 1, i + a))));
        return m;
    }

    /** Найвища земля під лінією та на пів її товщини обабіч. */
    private double probe(int i) {
        double px = x.getDouble(i), pz = z.getDouble(i), base = ry.getDouble(i), m = -1e9;
        for (int k = 0; k < 5; k++) m = Math.max(m, floor(px + (k == 1 ? .22 : k == 2 ? -.22 : 0), pz + (k == 3 ? .22 : k == 4 ? -.22 : 0), base));
        return m < -1e8 ? base : m;
    }

    /** Верх землі в цій точці, найближчий до висоти base; стіну поруч не рахує. */
    private double floor(double px, double pz, double base) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int q = (int) Math.floor(base + 1.05); q >= base - 4; q--) {
            at.set((int) Math.floor(px), q, (int) Math.floor(pz));
            BlockState s = level.getBlockState(at);
            double t = 0;
            if (!s.getFluidState().isEmpty()) t = s.getFluidState().getHeight(level, at);
            VoxelShape v = shape(level, at, s);
            if (!v.isEmpty()) t = Math.max(t, v.max(Direction.Axis.Y));
            if (t > 0) return q + t > base + 1.3 ? -1e9 : q + t;
        }
        return -1e9;
    }

    /** Чи змінилася земля на відтинку: хтось поставив або зламав блок. */
    boolean stale(double from, double to) {
        if (air) return false;
        for (int i = Math.max(0, (int) (from / STEP)); i < Math.min(h.size(), to / STEP); i += 2) {
            if (!level.isLoaded(BlockPos.containing(x.getDouble(i), ry.getDouble(i), z.getDouble(i)))) continue;
            if (Math.abs(probe(i) - h.getDouble(i)) > .3) return true;
        }
        return false;
    }

    /** На скільки ця висота не збігається з дорогою поруч; на урвищі пасує все від низу до верху. */
    double off(double u, double py) {
        double low = 1e9, top = -1e9;
        for (int i = Math.max(0, (int) ((u - 1.6) / STEP)); i < Math.min(ry.size(), (u + 1.6) / STEP); i++) { low = Math.min(low, ry.getDouble(i)); top = Math.max(top, ry.getDouble(i)); }
        return low > top ? 0 : Math.max(0, Math.max(low - py, py - top));
    }

    private static double at(DoubleArrayList v, double u) {
        if (v.isEmpty()) return 0;
        double f = Math.max(0, Math.min(v.size() - 1, u / STEP));
        int i = (int) f;
        return i + 1 >= v.size() ? v.getDouble(i) : v.getDouble(i) + (v.getDouble(i + 1) - v.getDouble(i)) * (f - i);
    }

    double x(double u) { return at(x, u); }
    double y(double u) { return at(y, u); }
    double z(double u) { return at(z, u); }
    /** Напрям у точці, радіани в площині xz. */
    double turn(double u) { double a = Math.max(0, u - .3), b = Math.min(end(), u + .3); return Math.atan2(z(b) - z(a), x(b) - x(a)); }

    // ── клітинки, де можна йти ─────────────────────────────────────────────

    private static VoxelShape shape(Level l, BlockPos at, BlockState s) {
        // крізь двері й хвіртки гравець пройде
        if (s.getBlock() instanceof FenceGateBlock || s.getBlock() instanceof DoorBlock && s.is(BlockTags.MOB_INTERACTABLE_DOORS)) return net.minecraft.world.phys.shapes.Shapes.empty();
        return s.getCollisionShape(l, at);
    }

    private static boolean free(Level l, BlockPos at) {
        BlockState s = l.getBlockState(at);
        if (s.getFluidState().is(FluidTags.LAVA) || s.is(BlockTags.FIRE) || s.is(Blocks.SWEET_BERRY_BUSH) || s.is(Blocks.COBWEB) || s.is(Blocks.POWDER_SNOW)) return false;
        VoxelShape v = shape(l, at, s);
        return v.isEmpty() || v.max(Direction.Axis.Y) <= .2;           // килим і тонкий сніг не заважають
    }

    private static boolean wet(Level l, BlockPos at) { return l.getFluidState(at).is(FluidTags.WATER); }

    /** Чи можна стояти або плисти в цій клітинці. */
    private static boolean stand(Level l, BlockPos at) {
        BlockPos up = at.above(), down = at.below();
        if (wet(l, at)) return free(l, at) && !wet(l, up) && free(l, up);
        BlockState f = l.getBlockState(down);
        VoxelShape v = f.getCollisionShape(l, down);
        double top = v.isEmpty() ? 0 : v.max(Direction.Axis.Y);
        BlockState s = l.getBlockState(at);
        VoxelShape own = shape(l, at, s);
        // плита чи сходи в самій клітинці: стоїмо на них
        boolean slab = !own.isEmpty() && own.max(Direction.Axis.Y) <= .6;
        if (!slab && (top <= 0 || top > 1 || !free(l, at))) return false;
        if (s.getFluidState().is(FluidTags.LAVA) || f.is(Blocks.MAGMA_BLOCK) || f.is(Blocks.CACTUS) || f.is(BlockTags.CAMPFIRES)) return false;
        return free(l, up);
    }

    private static double ground(Level l, BlockPos at) {
        if (wet(l, at)) return at.getY() + l.getFluidState(at).getHeight(l, at);
        VoxelShape own = shape(l, at, l.getBlockState(at)), v = l.getBlockState(at.below()).getCollisionShape(l, at.below());
        if (!own.isEmpty() && own.max(Direction.Axis.Y) <= .6) return at.getY() + own.max(Direction.Axis.Y);
        return at.getY() - 1 + (v.isEmpty() ? 1 : Math.min(1, v.max(Direction.Axis.Y)));
    }

    /** Де стоїть гравець; null — летить. З-під води лінія починається на поверхні. */
    static BlockPos start(Level l, BlockPos feet) {
        for (int d = 0; d < 48 && wet(l, feet.above(d)); d++) if (stand(l, feet.above(d))) return feet.above(d);
        for (int d = 1; d >= -6; d--) if (stand(l, feet.above(d))) return feet.above(d);
        return null;
    }

    // ── пошук ──────────────────────────────────────────────────────────────

    /** Пошук дороги від клітинки в бік мети; рахує потроху, щоб гра не смикалась. */
    static final class Search {
        private static final int REACH = 72, BUDGET = 24000, FALL = 64, CLIMB = 24;
        /** Плисти майже так само добре, як іти: інакше лінія кидалася б від прямої дороги водою до берега. */
        private static final double SWIM = .1;
        private record Node(BlockPos at, Node from, double cost, double rank) {}

        private final Level l;
        private final BlockPos from;
        private final int gx, gz;
        private final double dx, dz;
        private final PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(Node::rank));
        private final Long2DoubleOpenHashMap best = new Long2DoubleOpenHashMap();
        private Node top;
        private int spent;
        private boolean done;
        /** Дійшли до мети; дійшли до межі пошуку, а далі шукатиме продовження. */
        boolean there, far;

        /** Звідки прийшли до початку; null — напрям будь-який. */
        private final BlockPos back;

        Search(Level l, BlockPos from, BlockPos back, int gx, int gz) {
            this.back = back;
            this.l = l; this.from = from; this.gx = gx; this.gz = gz;
            double d = Math.max(1, left(from));
            dx = (gx - from.getX()) / d; dz = (gz - from.getZ()) / d;
            best.defaultReturnValue(Double.MAX_VALUE);
            top = new Node(from, null, 0, left(from));
            best.put(from.asLong(), 0);
            open.add(top);
        }

        private double left(BlockPos a) { return Math.hypot(gx - a.getX(), gz - a.getZ()); }

        /** Найкоротше кроками по клітинках. З відстанню по прямій пошук спершу йшов би навскіс, а тоді різко звертав. */
        private static double steps(BlockPos a, int bx, int bz) {
            int x = Math.abs(bx - a.getX()), z = Math.abs(bz - a.getZ());
            return Math.max(x, z) + (Math.sqrt(2) - 1) * Math.min(x, z);
        }

        /** Чи зрушили досить, щоб дорогу варто було показати; ні, коли поруч край завантаженого світу. */
        boolean worth() { return !far || left(from) - left(top.at) >= 4; }

        /** Продовжує пошук; true — готово. */
        boolean run(int n) {
            while (!done && n-- > 0) {
                Node a = open.poll();
                // усе навколо обійдено; якщо ж лише забракло часу, а просунулися добре, решту дорахує продовження
                if (a == null || ++spent > BUDGET) { far = a != null && left(from) - left(top.at) > REACH / 3.0; done = true; break; }
                if (a.cost > best.get(a.at.asLong())) continue;
                if (left(a.at) + a.cost * .02 < left(top.at) + top.cost * .02) top = a;
                if (left(a.at) <= 1.5) { top = a; there = done = true; break; }
                if (steps(a.at, from.getX(), from.getZ()) >= REACH) {
                    // край пошуку збоку від мети ще не дорога: інакше перед урвищем лінія тікала б уздовж нього й верталась
                    if (left(from) - left(a.at) < REACH * .6) continue;
                    top = a; far = done = true; break;
                }
                // край завантаженого світу: далі дорогу порахуємо, коли підійдемо, а не йтимемо вздовж краю вбік
                if (left(a.at) <= left(from) && !l.isLoaded(a.at.offset((int) Math.round(dx * 2), 0, (int) Math.round(dz * 2)))) { top = a; far = done = true; break; }
                for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if (i != 0 || j != 0) step(a, i, j);
            }
            return done;
        }

        private void step(Node a, int i, int j) {
            BlockPos to = a.at.offset(i, 0, j);
            if (!l.isLoaded(to)) return;
            if (i != 0 && j != 0 && !(open(a.at.offset(i, 0, 0)) && open(a.at.offset(0, 0, j)))) return;
            BlockPos at = null;
            for (int d = 1; d >= -3 && at == null; d--) {
                BlockPos q = to.above(d);
                if (d == 1 && !free(l, a.at.above(2))) continue;
                if (stand(l, q)) at = q;
                else if (d <= 0 && !free(l, q)) break;                // крізь землю не падаємо
            }
            if (at == null && (i == 0 || j == 0)) at = cliff(a.at, to);
            if (at == null || at.getY() < a.at.getY() && !free(l, to.above(1))) return;
            int up = at.getY() - a.at.getY();
            if (i != 0 && j != 0 && up > 0) return;                   // на блок застрибують прямо, а не через ріг
            // доплати за воду й листя рахуються на блок, а не на крок: інакше навскіс було б дешевше й лінія на воді йшла б зигзагом
            double len = i != 0 && j != 0 ? Math.sqrt(2) : 1;
            double cost = a.cost + len + (up > 1 ? 20 + 2 * up : up > 0 ? .5 : up < -3 ? 12 - .5 * up : -.25 * up);
            if (wet(l, at)) cost += SWIM * len;
            if (l.getBlockState(at.below()).is(BlockTags.LEAVES)) cost += 3 * len;
            for (Direction s : Direction.Plane.HORIZONTAL) if (!free(l, at.relative(s).above())) { cost += .4 * len; break; }
            cost += turn(a, i, j);
            if (cost >= best.get(at.asLong())) return;
            best.put(at.asLong(), cost);
            // трохи тягне до прямої, щоб дорога рівниною не була зубчастою
            double off = Math.abs((at.getX() - from.getX()) * dz - (at.getZ() - from.getZ()) * dx);
            this.open.add(new Node(at, a, cost, cost + steps(at, gx, gz) + off * .05));
        }

        /** Урвище: зістрибнути чи вилізти. Дорого, тож лінія піде так, лише коли поблизу немає обходу. */
        private BlockPos cliff(BlockPos a, BlockPos to) {
            if (free(l, to) && free(l, to.above())) {
                for (int d = -1; d >= -FALL; d--) {
                    BlockPos q = to.above(d);
                    if (stand(l, q)) return q;
                    if (!free(l, q)) return null;
                }
                return null;
            }
            for (int d = 2; d <= CLIMB; d++) {
                if (!free(l, a.above(d))) return null;
                if (stand(l, to.above(d))) return free(l, a.above(d + 1)) ? to.above(d) : null;
            }
            return null;
        }

        private boolean open(BlockPos at) { return free(l, at) && free(l, at.above()); }

        /** Ціна повороту: легкий майже даром, а назад лише тоді, коли іншої дороги немає. */
        private double turn(Node a, int i, int j) {
            BlockPos was = a.from != null ? a.from.at : back;
            if (was == null) return 0;
            double px = a.at.getX() - was.getX(), pz = a.at.getZ() - was.getZ(), d = Math.hypot(px, pz);
            if (d < .5) return 0;
            double cos = (px * i + pz * j) / d / Math.hypot(i, j);
            return cos > .5 ? 0 : cos > -.1 ? 1 : 4;
        }

        /** Скільки клітинок обійшов пошук. */
        int spent() { return spent; }

        /** Знайдена дорога без початку: де можна, навпростець, а не зубцями по клітинках. */
        List<Point> road() {
            List<BlockPos> way = new ArrayList<>();
            for (Node a = top; a != null; a = a.from) way.add(a.at);
            Collections.reverse(way);
            List<Point> o = new ArrayList<>();
            for (int i = 0; i < way.size() - 1; ) {
                List<Point> good = null;
                int next = i + 1;
                for (int j = i + 2, miss = 0; j < Math.min(way.size(), i + REACH) && miss < 3; j++) {
                    List<Point> line = straight(way, i, j);
                    if (line == null) miss++; else { good = line; next = j; miss = 0; }
                }
                BlockPos c = way.get(next);
                if (good == null) o.add(new Point(c, c.getX() + .5, c.getZ() + .5)); else o.addAll(good);
                i = next;
            }
            return o;
        }

        /** Прямий відтинок між двома клітинками дороги; null — навпростець не пройти або там більше підйомів чи листя. */
        private List<Point> straight(List<BlockPos> way, int i, int j) {
            int climb = 1;
            boolean tree = false;
            for (int k = i; k <= j; k++) {
                BlockPos c = way.get(k);
                if (k > i) { int up = Math.abs(c.getY() - way.get(k - 1).getY()); if (up > 3) return null; climb += up; }
                tree |= leaves(c);
            }
            BlockPos a = way.get(i), b = way.get(j), at = a;
            double len = Math.hypot(b.getX() - a.getX(), b.getZ() - a.getZ());
            int n = (int) Math.ceil(len * 2);
            List<Point> o = new ArrayList<>();
            for (int k = 1; k <= n; k++) {
                double x = a.getX() + .5 + (b.getX() - a.getX()) * k / (double) n, z = a.getZ() + .5 + (b.getZ() - a.getZ()) * k / (double) n;
                int i1 = (int) Math.floor(x) - at.getX(), j1 = (int) Math.floor(z) - at.getZ();
                if (i1 == 0 && j1 == 0) { if (k == n) o.add(new Point(at, x, z)); continue; }
                if (i1 != 0 && j1 != 0 && !(open(at.offset(i1, 0, 0)) && open(at.offset(0, 0, j1)))) return null;
                BlockPos q = null;
                for (int d = 1; d >= -2 && q == null; d--) {
                    BlockPos t = at.offset(i1, d, j1);
                    if (d == 1 && (!free(l, at.above(2)) || i1 != 0 && j1 != 0)) continue;
                    if (stand(l, t)) q = t; else if (d <= 0 && !free(l, t)) break;
                }
                if (q == null || q.getY() < at.getY() && !free(l, q.atY(at.getY() + 1))) return null;
                climb -= Math.abs(q.getY() - at.getY());
                if (climb < 0 || !tree && leaves(q)) return null;
                at = q;
                o.add(new Point(q, x, z));
            }
            return at.equals(b) ? o : null;
        }

        private boolean leaves(BlockPos at) { return l.getBlockState(at.below()).is(BlockTags.LEAVES); }
    }
}
