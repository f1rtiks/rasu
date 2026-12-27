package ua.rasy.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import ua.rasy.Rasy;

/** Клієнтська частина: налаштування оверлея та кнопка «Налаштувати» у списку модів. */
@Mod(value = Rasy.ID, dist = Dist.CLIENT)
public final class RasyClient {
    public RasyClient(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, OverlayConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new OverlayScreen(parent));
    }
}
