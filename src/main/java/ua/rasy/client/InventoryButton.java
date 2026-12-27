package ua.rasy.client;

import com.cyberday1.neoorigins.client.ClientOriginState;
import com.cyberday1.neoorigins.screen.PickerScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;
import ua.rasy.*;
import ua.rasy.client.gfx.*;

/** Кнопка дерева навичок, що вросла в інвентар праворуч від персонажа. І підміна меню вибору раси на наше. */
@EventBusSubscriber(modid = Rasy.ID, value = Dist.CLIENT)
public final class InventoryButton {
    /** Запас навколо панелі, щоб щупальця могли вилізти за край. */
    private static final int PAD = 16, W = 195 + PAD * 2, H = 166 + PAD * 2;
    private static Sheet sheet;
    private static Tree tree;
    private static Veins veins;
    /** Екран, для якого виросли теперішні щупальця; null — кнопки зараз не видно. */
    private static AbstractContainerScreen<?> grown;
    private static double grow, hover, time;
    private static long last;

    /** Номер раси гравця в Races.ALL або -1. */
    public static int race() {
        Kin k = Kins.of(ClientOriginState.getOrigins().values());
        return k == null ? -1 : k.index;
    }

    @SubscribeEvent
    static void picker(ScreenEvent.Opening e) {
        if (e.getNewScreen() instanceof PickerScreen && !(e.getNewScreen() instanceof RaceScreen))
            e.setNewScreen(e.getCurrentScreen() instanceof RaceScreen r ? r : new RaceScreen());
    }

    @SubscribeEvent
    static void add(ScreenEvent.Init.Post e) {
        if (race() < 0) return;
        if (e.getScreen() instanceof InventoryScreen s) e.addListener(new Btn(s, Veins.SX, Veins.SY));
        else if (e.getScreen() instanceof CreativeModeInventoryScreen s) e.addListener(new Btn(s, Veins.CX, Veins.CY));
    }

    /** Малюємо одразу після тла вікна: предмети й підказки лишаються зверху. */
    @SubscribeEvent
    static void draw(ContainerScreenEvent.Render.Background e) {
        AbstractContainerScreen<?> s = e.getContainerScreen();
        Btn b = s.children().stream().filter(Btn.class::isInstance).map(Btn.class::cast).findFirst().orElse(null);
        int r = race();
        if (b == null || r < 0) return;
        if (!b.shown()) { grown = null; return; }
        if (sheet == null) sheet = new Sheet(W, H);
        if (tree == null || tree.race.index != r) { tree = new Tree(Races.ALL[r]); grown = null; }
        if (grown != s) { grown = s; grow = 0; veins = new Veins(s instanceof CreativeModeInventoryScreen); }
        long n = System.nanoTime();
        double dt = Math.min(.05, (n - last) / 1e9);
        last = n;
        time += dt;
        grow = Math.min(1, grow + dt / 1.2);
        hover += ((b.hot(e.getMouseX(), e.getMouseY()) ? 1 : 0) - hover) * Math.min(1, dt * 12);
        tree.button(sheet.px, time, grow, hover, EvoScreen.news(), veins, PAD, PAD);
        sheet.upload();
        sheet.draw(e.getGuiGraphics(), s.getGuiLeft() - PAD, s.getGuiTop() - PAD, W, H);
    }

    /** Невидима ділянка натискання: вигляд малює draw. */
    static final class Btn extends Button {
        private final AbstractContainerScreen<?> screen;
        private final int dx, dy;

        /** cx, cy — середина кнопки на панелі. */
        Btn(AbstractContainerScreen<?> s, int cx, int cy) {
            super(s.getGuiLeft() + cx - 10, s.getGuiTop() + cy - 10, 21, 21, Rasy.t("screen.title"), b -> {
                EvoScreen.from(s);
                PacketDistributor.sendToServer(new RasyNet.Action(RasyNet.OPEN, 0));
            }, DEFAULT_NARRATION);
            screen = s; dx = cx - 10; dy = cy - 10;
            setTooltip(Tooltip.create(Rasy.t("screen.title")));
        }

        /** У креативі кнопка живе лише у вкладці інвентаря. */
        boolean shown() { return !(screen instanceof CreativeModeInventoryScreen c) || c.isInventoryOpen(); }

        @Override public boolean isMouseOver(double mx, double my) { return shown() && super.isMouseOver(mx, my); }
        @Override protected boolean clicked(double mx, double my) { return shown() && super.clicked(mx, my); }
        @Override public net.minecraft.client.gui.ComponentPath nextFocusPath(net.minecraft.client.gui.navigation.FocusNavigationEvent e) { return shown() ? super.nextFocusPath(e) : null; }

        boolean hot(double mx, double my) { return isFocused() || mx >= getX() && my >= getY() && mx < getX() + width && my < getY() + height; }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            setPosition(screen.getGuiLeft() + dx, screen.getGuiTop() + dy);   // книга рецептів зсуває вікно
            isHovered = shown() && mx >= getX() && my >= getY() && mx < getX() + width && my < getY() + height;
        }
    }

    private InventoryButton() {}
}
