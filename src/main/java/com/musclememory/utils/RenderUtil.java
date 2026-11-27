package com.musclememory.utils;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import org.lwjgl.opengl.GL11;

/** Desenho 3D simples (esferas e caixas) em coordenadas relativas à câmera. */
public final class RenderUtil {
    private static final int SL = 12, ST = 8;
    private static final double[] COS_T = new double[SL + 1], SIN_T = new double[SL + 1];
    private static final double[] COS_P = new double[ST + 1], SIN_P = new double[ST + 1];

    static {
        for (int j = 0; j <= SL; j++) {
            double th = 2 * Math.PI * j / SL;
            COS_T[j] = Math.cos(th);
            SIN_T[j] = Math.sin(th);
        }
        for (int i = 0; i <= ST; i++) {
            double ph = Math.PI * i / ST - Math.PI / 2;
            COS_P[i] = Math.cos(ph);
            SIN_P[i] = Math.sin(ph);
        }
    }

    private RenderUtil() {}

    private static Entity view() {
        Minecraft mc = Minecraft.getMinecraft();
        Entity e = mc.getRenderViewEntity();
        return e != null ? e : mc.thePlayer;
    }

    public static double camX(float pt) {
        Entity e = view();
        return e.lastTickPosX + (e.posX - e.lastTickPosX) * pt;
    }

    public static double camY(float pt) {
        Entity e = view();
        return e.lastTickPosY + (e.posY - e.lastTickPosY) * pt + e.getEyeHeight();
    }

    public static double camZ(float pt) {
        Entity e = view();
        return e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * pt;
    }

    public static void begin3D() {
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
    }

    public static void end3D() {
        GlStateManager.enableDepth();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    /** Esfera com sombreamento simples por faixa de latitude. x,y,z relativos à câmera. */
    public static void sphere(double x, double y, double z, double r, int rgb, int alpha) {
        int cr = (rgb >> 16) & 255, cg = (rgb >> 8) & 255, cb = rgb & 255;
        Tessellator tess = Tessellator.getInstance();
        WorldRenderer wr = tess.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < ST; i++) {
            double shade = 0.55 + 0.45 * (SIN_P[i] + SIN_P[i + 1] + 2) / 4.0;
            int sr = (int) (cr * shade), sg = (int) (cg * shade), sb = (int) (cb * shade);
            for (int j = 0; j < SL; j++) {
                v(wr, x, y, z, r, i, j, sr, sg, sb, alpha);
                v(wr, x, y, z, r, i, j + 1, sr, sg, sb, alpha);
                v(wr, x, y, z, r, i + 1, j + 1, sr, sg, sb, alpha);
                v(wr, x, y, z, r, i + 1, j, sr, sg, sb, alpha);
            }
        }
        tess.draw();
    }

    private static void v(WorldRenderer wr, double x, double y, double z, double r, int i, int j,
                          int cr, int cg, int cb, int a) {
        wr.pos(x + r * COS_P[i] * COS_T[j], y + r * SIN_P[i], z + r * COS_P[i] * SIN_T[j])
                .color(cr, cg, cb, a).endVertex();
    }

    /** Caixa vertical (largura w nos eixos x/z, altura h) com base em (x,y,z). */
    public static void box(double x, double y, double z, double w, double h, int rgb, int alpha) {
        int cr = (rgb >> 16) & 255, cg = (rgb >> 8) & 255, cb = rgb & 255;
        double x0 = x - w / 2, x1 = x + w / 2, z0 = z - w / 2, z1 = z + w / 2, y0 = y, y1 = y + h;
        Tessellator tess = Tessellator.getInstance();
        WorldRenderer wr = tess.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        face(wr, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, cr, cg, cb, alpha, 0.80);
        face(wr, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, cr, cg, cb, alpha, 0.80);
        face(wr, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, cr, cg, cb, alpha, 0.65);
        face(wr, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, cr, cg, cb, alpha, 0.65);
        face(wr, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, cr, cg, cb, alpha, 1.0);
        face(wr, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, cr, cg, cb, alpha, 0.5);
        tess.draw();
    }

    private static void face(WorldRenderer wr, double ax, double ay, double az, double bx, double by, double bz,
                             double cx, double cy, double cz, double dx, double dy, double dz,
                             int r, int g, int b, int a, double shade) {
        int sr = (int) (r * shade), sg = (int) (g * shade), sb = (int) (b * shade);
        wr.pos(ax, ay, az).color(sr, sg, sb, a).endVertex();
        wr.pos(bx, by, bz).color(sr, sg, sb, a).endVertex();
        wr.pos(cx, cy, cz).color(sr, sg, sb, a).endVertex();
        wr.pos(dx, dy, dz).color(sr, sg, sb, a).endVertex();
    }
}
