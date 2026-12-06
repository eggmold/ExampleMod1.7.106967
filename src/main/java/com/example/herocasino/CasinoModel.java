package com.example.herocasino;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.AdvancedModelLoader;
import net.minecraftforge.client.model.IModelCustom;
import org.lwjgl.opengl.GL11;

/** Loads assets/herocasino/models/casino.obj (replaceable with a resource pack) and draws it. */
@SideOnly(Side.CLIENT)
public class CasinoModel implements IResourceManagerReloadListener {
    public static final ResourceLocation MODEL = new ResourceLocation(HeroCasino.MODID, "models/casino.obj");
    public static final ResourceLocation TEXTURE = new ResourceLocation(HeroCasino.MODID, "textures/casino_model.png");

    private static IModelCustom model;
    private static boolean failed;

    public static void init() {
        ((IReloadableResourceManager) Minecraft.getMinecraft().getResourceManager()).registerReloadListener(new CasinoModel());
    }

    @Override
    public void onResourceManagerReload(IResourceManager manager) {
        model = null;
        failed = false;
        CasinoConfig.loadModelSettings(); // F3+T also re-reads the model scale/offset settings
    }

    private static IModelCustom get() {
        if (model == null && !failed) {
            try {
                model = AdvancedModelLoader.loadModel(MODEL);
            } catch (Exception ex) {
                failed = true;
                System.out.println("[HeroCasino] Could not load " + MODEL + ": " + ex);
            }
        }
        return model;
    }

    /**
     * Draws the model with its origin at the middle of the block's floor (X/Z centered, Y from 0 up).
     * The caller has already positioned and rotated the matrix.
     */
    public static void draw() {
        GL11.glPushMatrix();
        GL11.glTranslated(CasinoConfig.modelOffsetX, CasinoConfig.modelOffsetY, CasinoConfig.modelOffsetZ);
        GL11.glRotatef((float) CasinoConfig.modelRotation, 0F, 1F, 0F);
        float s = (float) CasinoConfig.modelScale;
        GL11.glScalef(s, s, s);
        IModelCustom m = get();
        GL11.glDisable(GL11.GL_CULL_FACE);
        if (m != null) {
            Minecraft.getMinecraft().getTextureManager().bindTexture(TEXTURE);
            m.renderAll();
        } else {
            drawFallbackCube();
        }
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glPopMatrix();
    }

    /** Plain purple cube so the block is never invisible if the model file is broken. */
    private static void drawFallbackCube() {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorOpaque_I(0x8844AA);
        double a = -0.5, b = 0.5, y0 = 0, y1 = 1;
        t.addVertex(a, y0, b); t.addVertex(b, y0, b); t.addVertex(b, y1, b); t.addVertex(a, y1, b);
        t.addVertex(b, y0, a); t.addVertex(a, y0, a); t.addVertex(a, y1, a); t.addVertex(b, y1, a);
        t.addVertex(b, y0, b); t.addVertex(b, y0, a); t.addVertex(b, y1, a); t.addVertex(b, y1, b);
        t.addVertex(a, y0, a); t.addVertex(a, y0, b); t.addVertex(a, y1, b); t.addVertex(a, y1, a);
        t.addVertex(a, y1, b); t.addVertex(b, y1, b); t.addVertex(b, y1, a); t.addVertex(a, y1, a);
        t.draw();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }
}
