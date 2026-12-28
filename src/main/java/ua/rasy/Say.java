package ua.rasy;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Увесь текст мода, який чує гравець: рядок у рамці над хотбаром, картка з чиїмись словами й питання з відповідями. У чат не йде нічого. */
public final class Say {
    /** Звичайний рядок; шкала, що наливається й червоніє; ритм, де позначка біжить до середини. */
    public static final int PLAIN = 0, GAUGE = 1, BEAT = 2;

    /** Чиїсь слова. */
    public record Voice(Component who, Component text) {}

    public static void line(ServerPlayer p, Component c) { send(p, new RasyNet.Line(c, PLAIN, 0)); }
    public static void line(net.minecraft.world.entity.player.Player p, Component c) { if (p instanceof ServerPlayer s) line(s, c); }
    /** v — наповнення шкали 0..1. */
    public static void gauge(ServerPlayer p, Component c, double v) { send(p, new RasyNet.Line(c, GAUGE, (float) v)); }
    /** v — поступ такту 0..1, бити треба посередині. */
    public static void beat(ServerPlayer p, Component c, double v) { send(p, new RasyNet.Line(c, BEAT, (float) v)); }

    public static void talk(ServerPlayer p, Component who, Component text) { talk(p, List.of(new Voice(who, text))); }
    public static void talk(ServerPlayer p, List<Voice> all) { send(p, new RasyNet.Talk(all, List.of(), List.of())); }
    /** Питання з кнопками; ids — числа, які клієнт поверне за кожну відповідь. */
    public static void ask(ServerPlayer p, Component who, Component text, List<Component> options, List<Integer> ids) { send(p, new RasyNet.Talk(List.of(new Voice(who, text)), options, ids)); }

    private static void send(ServerPlayer p, net.minecraft.network.protocol.common.custom.CustomPacketPayload x) { if (p.connection != null) PacketDistributor.sendToPlayer(p, x); }

    private Say() {}
}
