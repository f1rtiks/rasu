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
    /** Упир. GAZE a поступ. CARRY a близькість світанку. COFFIN — поставлена домовина. ANCESTOR n 0 виходить, 1 б'ється. */
    public static final int GAZE = 1, BITTEN = 2, CARRY = 3, COFFIN = 4, ANCESTOR = 5;
    /** Мавка. SPROUT a ріст, b здоров'я. SONG — звідки пісня. WISP a настрій -1..1, n дар або -1. DEER a здоров'я, b страх, n цвіт, від'ємний — спить. FACE yaw куди дивиться, a жар. GROW n частина дерева, b секунд. VEINS n скільки жил. */
    public static final int SPROUT = 10, EYES = 11, SONG = 12, WISP = 13, DEER = 14, FACE = 15, GROW = 16, VEINS = 17;
    /** Мольфар. ROD a заряд, b як близько небесна блискавка. ALTAR n стихія, a чи розкрився. SIGNS n порядок по два біти й поступ від восьмого. */
    public static final int ROD = 20, ALTAR = 21, SIGNS = 22;
    /** Разові. BITE n номер Упиря. KNOCK yaw бік світу. SHAKE a сила. GIFT n дар. FALL — гілка. WAVE n порядок. FLY n стихія. */
    public static final int SEAL = 40, BITE = 41, KNOCK = 42, KNEEL = 43, BATS = 44, PETAL = 45, GIFT = 46, FALL = 47, STEAM = 48, SINK = 49, BLOOM = 50, FLASH = 51, WAVE = 52, FLY = 53, SHAKE = 54;

    private static final double RANGE = 96;

    public static Look at(int kind, Vec3 at) { return new Look(kind, -1, at, 0, 0, 0, 0, 0); }
    public static Look at(int kind, BlockPos at) { return at(kind, at.getBottomCenter()); }
    public static Look on(int kind, Entity e) { return new Look(kind, e.getId(), e.position(), e.getYRot(), 0, 0, 0, 0); }

    public Look v(double a, double b) { return new Look(kind, entity, at, yaw, (float) a, (float) b, n, age); }
    public Look n(int n) { return new Look(kind, entity, at, yaw, a, b, n, age); }
    public Look yaw(double y) { return new Look(kind, entity, at, (float) y, a, b, n, age); }
    public Look age(int t) { return new Look(kind, entity, at, yaw, a, b, n, t); }

    /** Та сама річ щосекунди має той самий ключ. */
    public long key() { return kind * 1_000_003L ^ (entity >= 0 ? entity * 31L + 7 : BlockPos.containing(at).asLong()); }
    public boolean cue() { return kind >= SEAL; }

    /** Показує всім поруч; сам гравець бачить завжди. */
    public static void show(ServerPlayer p, List<Look> all) {
        if (all.isEmpty()) return;
        for (ServerPlayer o : p.serverLevel().players()) {
            if (o == p) { tell(p, all); continue; }
            List<Look> near = all.stream().filter(l -> l.at.distanceToSqr(o.position()) < RANGE * RANGE).toList();
            if (!near.isEmpty()) tell(o, near);
        }
    }

    public static void show(ServerPlayer p, Look... all) { show(p, List.of(all)); }

    /** Показує лише цьому гравцеві. */
    public static void tell(ServerPlayer p, List<Look> all) { PacketDistributor.sendToPlayer(p, new RasyNet.Scene(all)); }

    static final StreamCodec<RegistryFriendlyByteBuf, Look> CODEC = StreamCodec.of((b, l) -> {
        b.writeByte(l.kind); b.writeVarInt(l.entity + 1); b.writeVec3(l.at); b.writeFloat(l.yaw); b.writeFloat(l.a); b.writeFloat(l.b); b.writeInt(l.n); b.writeVarInt(l.age);
    }, b -> new Look(b.readByte(), b.readVarInt() - 1, b.readVec3(), b.readFloat(), b.readFloat(), b.readFloat(), b.readInt(), b.readVarInt()));
}
