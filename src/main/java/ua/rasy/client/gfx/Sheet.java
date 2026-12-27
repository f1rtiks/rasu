package ua.rasy.client.gfx;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import ua.rasy.Rasy;

/** Полотно, яке щокадру стає текстурою. */
public final class Sheet implements AutoCloseable {
    private static int next;
    public final Px px;
    private final DynamicTexture tex;
    private final ResourceLocation id = Rasy.id("canvas_" + next++);

    public Sheet(int w, int h) {
        px = new Px(w, h);
        tex = new DynamicTexture(w, h, false);
        Minecraft.getInstance().getTextureManager().register(id, tex);
    }

    /** Переносить намальоване у відеопам'ять. */
    public void upload() {
        NativeImage img = tex.getPixels();
        if (img == null) return;
        for (int y = 0, i = 0; y < px.h; y++) for (int x = 0; x < px.w; x++, i++) {
            int c = px.a[i];
            img.setPixelRGBA(x, y, c & 0xFF00FF00 | (c & 255) << 16 | c >> 16 & 255);
        }
        tex.upload();
    }

    public void draw(GuiGraphics g, int x, int y, int w, int h) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(id, x, y, w, h, 0, 0, px.w, px.h, px.w, px.h);
    }

    @Override public void close() { Minecraft.getInstance().getTextureManager().release(id); }
}
