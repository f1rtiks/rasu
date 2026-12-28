package ua.rasy;

import java.util.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.*;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Пакети дерева навичок і сповіщень: клієнт просить або тисне кнопку, сервер усе перевіряє й надсилає стан. */
@EventBusSubscriber(modid = Rasy.ID, bus = EventBusSubscriber.Bus.MOD)
public final class RasyNet {
    public static final int OPEN = 0, START = 1, CANCEL = 2, EVOLVE = 3, LEVEL = 4, WHEEL = 5, GUIDE = 6, ANSWER = 7;
    public static final int IDLE = 0, ACTIVE = 1, DONE = 2;
    /** Види сповіщень; NOTE — дрібна підказка без власного звуку. */
    public static final int TAKEN = 0, STEP = 1, FINISHED = 2, FAIL = 3, TIER = 4, NOTE = 5;

    /** arg — номер навички для LEVEL; для WHEEL 1 — вроджені закляття в колі Iron's Spells, 0 — на клавішах раси. */
    public record Action(int what, int arg) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(Rasy.id("action"));
        static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Action::what, ByteBufCodecs.VAR_INT, Action::arg, Action::new);
        @Override public Type<Action> type() { return TYPE; }
    }

    /**
     * tier 0 — гравець не з наших рас. first — квест «Перша кров» пройдено; steps — біти виконаних кроків квесту;
     * costs — ціни ступенів II–V; words — пари замін для текстів дерева: числа з налаштувань і боси, яких немає на сервері.
     */
    public record State(boolean open, int race, int tier, boolean first, int state, int steps, int[] levels, int[] costs, List<String> words) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(Rasy.id("state"));
        static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.of((b, s) -> {
            b.writeBoolean(s.open); b.writeVarInt(s.race); b.writeVarInt(s.tier); b.writeBoolean(s.first); b.writeVarInt(s.state); b.writeVarInt(s.steps);
            b.writeVarIntArray(s.levels); b.writeVarIntArray(s.costs); b.writeCollection(s.words, (o, w) -> o.writeUtf(w));
        }, b -> new State(b.readBoolean(), b.readVarInt(), b.readVarInt(), b.readBoolean(), b.readVarInt(), b.readVarInt(),
                b.readVarIntArray(32), b.readVarIntArray(8), b.readList(o -> o.readUtf())));
        @Override public Type<State> type() { return TYPE; }
    }

    /** Віконце над хотбаром: race — номер раси, tier — орб, про який мова. */
    public record Toast(int race, int event, int tier, Component head, Component text) implements CustomPacketPayload {
        public static final Type<Toast> TYPE = new Type<>(Rasy.id("toast"));
        static final StreamCodec<RegistryFriendlyByteBuf, Toast> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Toast::race, ByteBufCodecs.VAR_INT, Toast::event, ByteBufCodecs.VAR_INT, Toast::tier,
                ComponentSerialization.STREAM_CODEC, Toast::head, ComponentSerialization.STREAM_CODEC, Toast::text, Toast::new);
        @Override public Type<Toast> type() { return TYPE; }
    }

    /** Рядок над хотбаром; kind — як у {@link Say}, value — поступ шкали. */
    public record Line(Component text, int kind, float value) implements CustomPacketPayload {
        public static final Type<Line> TYPE = new Type<>(Rasy.id("line"));
        static final StreamCodec<RegistryFriendlyByteBuf, Line> CODEC = StreamCodec.composite(ComponentSerialization.STREAM_CODEC, Line::text, ByteBufCodecs.VAR_INT, Line::kind, ByteBufCodecs.FLOAT, Line::value, Line::new);
        @Override public Type<Line> type() { return TYPE; }
    }

    /** Чиїсь слова на картці; з options це питання, а ids — що відповісти серверу за кожну кнопку. */
    public record Talk(List<Say.Voice> all, List<Component> options, List<Integer> ids) implements CustomPacketPayload {
        public static final Type<Talk> TYPE = new Type<>(Rasy.id("talk"));
        private static final StreamCodec<RegistryFriendlyByteBuf, Say.Voice> VOICE = StreamCodec.composite(ComponentSerialization.STREAM_CODEC, Say.Voice::who, ComponentSerialization.STREAM_CODEC, Say.Voice::text, Say.Voice::new);
        static final StreamCodec<RegistryFriendlyByteBuf, Talk> CODEC = StreamCodec.composite(VOICE.apply(ByteBufCodecs.list(8)), Talk::all, ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list(9)), Talk::options,
                ByteBufCodecs.VAR_INT.<RegistryFriendlyByteBuf>cast().apply(ByteBufCodecs.list(9)), Talk::ids, Talk::new);
        @Override public Type<Talk> type() { return TYPE; }
    }

    /** Стан для оверлея, якого клієнт сам не знає. Невмирущий у тактах: скільки лишилося та яка вся перезарядка, all 0 — навички немає; bat — форма кажана. */
    public record Status(int left, int all, boolean bat) implements CustomPacketPayload {
        public static final Type<Status> TYPE = new Type<>(Rasy.id("status"));
        static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Status::left, ByteBufCodecs.VAR_INT, Status::all, ByteBufCodecs.BOOL, Status::bat, Status::new);
        @Override public Type<Status> type() { return TYPE; }
    }

    /** Перезарядка активної навички без закляття, у тактах: node — номер у дереві, on — скільки ще діє. */
    public record Cool(int node, int left, int all, int on) implements CustomPacketPayload {
        public static final Type<Cool> TYPE = new Type<>(Rasy.id("cool"));
        static final StreamCodec<RegistryFriendlyByteBuf, Cool> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Cool::node, ByteBufCodecs.VAR_INT, Cool::left,
                ByteBufCodecs.VAR_INT, Cool::all, ByteBufCodecs.VAR_INT, Cool::on, Cool::new);
        @Override public Type<Cool> type() { return TYPE; }
    }

    /** Вроджені закляття для кола Iron's Spells; порожньо — гравець користується клавішами раси. */
    public record Innate(List<Wheel.Entry> list) implements CustomPacketPayload {
        public static final Type<Innate> TYPE = new Type<>(Rasy.id("innate"));
        static final StreamCodec<RegistryFriendlyByteBuf, Innate> CODEC = StreamCodec.of(
                (b, i) -> b.writeCollection(i.list, (o, e) -> { o.writeVarInt(e.skill()); o.writeUtf(e.spell()); o.writeVarInt(e.level()); }),
                b -> new Innate(b.readList(o -> new Wheel.Entry(o.readVarInt(), o.readUtf(), o.readVarInt()))));
        @Override public Type<Innate> type() { return TYPE; }
    }

    /** Речі квестів навколо гравця. */
    /** owner — номер гравця, чий це квест. */
    public record Scene(int owner, List<Look> all) implements CustomPacketPayload {
        public static final Type<Scene> TYPE = new Type<>(Rasy.id("scene"));
        static final StreamCodec<RegistryFriendlyByteBuf, Scene> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Scene::owner, Look.CODEC.apply(ByteBufCodecs.list()), Scene::all, Scene::new);
        @Override public Type<Scene> type() { return TYPE; }
    }

    /** Крок квесту; percent — показувати у відсотках (здоров'я боса); need 0 — здоров'я підопічного. */
    public record Step(Component name, int have, int need, boolean percent) {}

    /** Рядок про лінію під підказкою: price понад 0 — її можна купити за стільки рівнів, on — уже куплено; text порожній — рядка немає. */
    public record Offer(Component text, int price, boolean on) {
        public static final Offer NONE = new Offer(Component.empty(), 0, false);
        static Offer sell(Component text, int price) { return new Offer(text, price, false); }
        static Offer on(Component text) { return new Offer(text, 0, true); }
        static Offer info(Component text) { return new Offer(text, 0, false); }
    }

    /**
     * Стан квесту для оверлея. name порожня — квесту немає. time — підпис відліку, left — секунди до його кінця (-1 — відліку немає);
     * goal — чи треба кудись іти, тоді x і z — куди, y — висота або FLAT; hint — що робити зараз.
     */
    public record Quest(Component name, List<Step> steps, Component time, int left, boolean goal, int x, int z, int y, Component hint, Offer offer) implements CustomPacketPayload {
        /** Висота мети невідома або неважлива. */
        public static final int FLAT = Integer.MIN_VALUE;
        public static final Quest NONE = new Quest(Component.empty(), List.of(), Component.empty(), -1, false, 0, 0, FLAT, Component.empty(), Offer.NONE);
        public static final Type<Quest> TYPE = new Type<>(Rasy.id("quest"));
        static final StreamCodec<RegistryFriendlyByteBuf, Quest> CODEC = StreamCodec.of((b, q) -> {
            text(b, q.name);
            b.writeVarInt(q.steps.size());
            for (Step s : q.steps) { text(b, s.name); b.writeVarInt(s.have); b.writeVarInt(s.need); b.writeBoolean(s.percent); }
            text(b, q.time); b.writeInt(q.left); b.writeBoolean(q.goal); b.writeInt(q.x); b.writeInt(q.z); b.writeInt(q.y); text(b, q.hint);
            text(b, q.offer.text); b.writeVarInt(q.offer.price); b.writeBoolean(q.offer.on);
        }, b -> {
            Component name = text(b);
            List<Step> steps = new ArrayList<>();
            for (int i = b.readVarInt(); i > 0; i--) steps.add(new Step(text(b), b.readVarInt(), b.readVarInt(), b.readBoolean()));
            return new Quest(name, steps, text(b), b.readInt(), b.readBoolean(), b.readInt(), b.readInt(), b.readInt(), text(b),
                    new Offer(text(b), b.readVarInt(), b.readBoolean()));
        });
        private static void text(RegistryFriendlyByteBuf b, Component c) { ComponentSerialization.STREAM_CODEC.encode(b, c); }
        private static Component text(RegistryFriendlyByteBuf b) { return ComponentSerialization.STREAM_CODEC.decode(b); }
        @Override public Type<Quest> type() { return TYPE; }
    }

    /** До клієнта: відкрити барабан для зміни раси (race = -1). До сервера: номер обраної раси. */
    public record Heart(int race) implements CustomPacketPayload {
        public static final Type<Heart> TYPE = new Type<>(Rasy.id("heart"));
        static final StreamCodec<RegistryFriendlyByteBuf, Heart> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Heart::race, Heart::new);
        @Override public Type<Heart> type() { return TYPE; }
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("14");
        r.playToServer(Action.TYPE, Action.CODEC, (a, ctx) -> {
            if (!(ctx.player() instanceof ServerPlayer p)) return;
            if (a.what == WHEEL) { Wheel.set(p, a.arg != 0); return; }
            if (a.what == ANSWER) { ua.rasy.folk.Folks.answer(p, a.arg); return; }
            switch (a.what) {
                case START -> Quests.start(p);
                case CANCEL -> Quests.cancel(p);
                case EVOLVE -> Quests.evolve(p);
                case LEVEL -> Quests.upgrade(p, a.arg);
                case GUIDE -> { Guide.buy(p); Quests.second(p); return; }           // відповідь потрібна й тоді, коли не купилося
                default -> { }
            }
            Quests.sendState(p, a.what == OPEN);
        });
        r.playBidirectional(Heart.TYPE, Heart.CODEC, (h, ctx) -> {
            if (ctx.player() instanceof ServerPlayer p) RaceChange.change(p, h.race);
            else ua.rasy.client.RaceScreen.openChange();
        });
        r.playToClient(Scene.TYPE, Scene.CODEC, (s, ctx) -> ua.rasy.client.scene.Props.receive(s.owner, s.all));
        r.playToClient(State.TYPE, State.CODEC, (s, ctx) -> ua.rasy.client.EvoScreen.show(s));
        r.playToClient(Toast.TYPE, Toast.CODEC, (t, ctx) -> ua.rasy.client.Toasts.add(t));
        r.playToClient(Line.TYPE, Line.CODEC, (l, ctx) -> ua.rasy.client.Speech.line(l));
        r.playToClient(Talk.TYPE, Talk.CODEC, (t, ctx) -> ua.rasy.client.Speech.talk(t));
        r.playToClient(Quest.TYPE, Quest.CODEC, (q, ctx) -> ua.rasy.client.QuestOverlay.show(q));
        r.playToClient(Cool.TYPE, Cool.CODEC, (c, ctx) -> ua.rasy.client.Overlay.cool(c));
        r.playToClient(Innate.TYPE, Innate.CODEC, (i, ctx) -> ua.rasy.client.Overlay.innate(i.list));
        r.playToClient(Status.TYPE, Status.CODEC, (s, ctx) -> ua.rasy.client.Overlay.status(s));
    }

    private RasyNet() {}
}
