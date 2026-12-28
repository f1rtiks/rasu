package ua.rasy.client.scene;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import ua.rasy.client.scene.Props.Prop;

/** Сцени однієї раси: що показати на місці, на істоті, на тілі гравця і яку позу він має. Нова раса — клас і рядок у {@link #ALL}. */
abstract class Act {
    static final List<Act> ALL = List.of(new Guise(), new Skills(), new Ends(), new Vault(), new Vovkulaka(), new Chuhaister(), new Moroznyk(), new Chort(), new Rails(), new Avtomat(), new Hremlin(), new Domovyk(), new Koval(), new Parovyk(), new Korsar(), new Hryfon(), new Hromovyk(), new Levitan(), new Cosmos(), new Zorianyn(), new Selenit(), new Porozhniak(), new Magmar());

    /** Разова подія щойно почалася. */
    void cue(Prop p) {}
    /** Скільки тактів триває разова подія; 0 — не наша. */
    int lasts(int kind) { return 0; }
    void tick(Prop p) {}
    /** Малює в пікселях від місця речі: x управо, y вгору, z на південь. */
    void draw(Prop p, Pix x, float pt) {}
    /** Чи малюємо істоту самі замість гри. */
    boolean replaces(Prop p) { return false; }
    void entity(Prop p, LivingEntity m, Pix x, float pt) {}
    /** Те, що видно на тілі гравця. */
    void worn(Prop p, Body b, float pt) {}
    void pose(Prop p, PlayerModel<?> m, float pt) {}

    /** Частини тіла гравця, до яких можна щось причепити: y вгору, z уперед, нуль — внизу тулуба, біля шиї чи плеча. */
    static final class Body {
        final PlayerModel<?> model;
        final AbstractClientPlayer who;
        final Pix x;
        final float swing, amount;
        private Body(PlayerModel<?> model, AbstractClientPlayer who, Pix x, float swing, float amount) { this.model = model; this.who = who; this.x = x; this.swing = swing; this.amount = amount; }

        Pix torso() { return part(model.body, 12); }
        Pix head() { return part(model.head, 0); }
        Pix arm(boolean right) { return part(right ? model.rightArm : model.leftArm, 0); }
        private Pix part(ModelPart m, double y) {
            x.ps.pushPose();
            m.translateAndRotate(x.ps);
            x.ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
            x.ps.translate(0, y, 0);
            x.ps.mulPose(Axis.XP.rotationDegrees(180));
            return x;
        }
    }

    static final class Gear extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        Gear(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> r) { super(r); }

        @Override
        public void render(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer p, float swing, float amount, float pt, float age, float yaw, float pitch) {
            if (p.isInvisible() || Props.ALL.isEmpty() && Props.CUES.isEmpty()) return;
            Body b = new Body(getParentModel(), p, new Pix(ps, buf, light, Props.time(pt)), swing, amount);
            for (Prop o : Props.ALL.values()) if (o.now.entity() == p.getId()) for (Act a : ALL) a.worn(o, b, pt);
            for (Prop o : Props.CUES) if (o.now.entity() == p.getId()) for (Act a : ALL) a.worn(o, b, pt);
        }
    }
}
