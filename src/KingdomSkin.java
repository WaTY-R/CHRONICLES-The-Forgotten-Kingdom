package chronicles.kingdom;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public final class KingdomSkin {
    private static final ResourceLocation PANORAMA = texture("panorama");
    private static final ResourceLocation LOGO = texture("logo");
    public static final ResourceLocation[] BUTTON = {
        texture("button_disabled"), texture("button_normal"), texture("button_hover"),
        texture("button_pressed"), texture("button_focus"), texture("button_selected")
    };
    public static final ResourceLocation FIELD = texture("field");
    public static final ResourceLocation FIELD_FOCUS = texture("field_focus");
    private static final ResourceLocation ATLAS = texture("frame_hd");

    // Preserve the two tips and one central ornament. Only the stone spans scale.
    public static void frame(GuiGraphics g, int x, int y, int w, int h, int state) {
        if (w <= 0 || h <= 0) return;
        boolean hd = state > 0 && state != 4;
        int v = state == 2 || state == 5 ? 315 : state == 3 ? 610 : 25;
        int edge = Math.min(w / 4, Math.max(3, h * 4 / 5));
        int mid = Math.min(w / 6, Math.max(1, h * 2 / 5));
        int[] dx = {0, edge, w/2-mid, w/2+mid, w-edge, w};
        int[] uv = hd ? new int[]{52, 251, 787, 987, 1523, 1723} : new int[]{0,23,88,112,177,200};
        for (int i = 0; i < 5; i++) {
            if (dx[i+1] <= dx[i]) continue;
            g.m_280411_(hd ? ATLAS : BUTTON[state], x+dx[i], y, dx[i+1]-dx[i], h,
                uv[i], hd ? v : 0, uv[i+1]-uv[i], hd ? 249 : 20, hd ? 1774 : 256, hd ? 887 : 256);
        }
    }

    static ResourceLocation texture(String name) {
        return new ResourceLocation("chronicles_ui", "textures/gui/" + name + ".png");
    }

    public static void background(GuiGraphics graphics, int darkness) {
        int w = graphics.m_280182_(), h = graphics.m_280206_();
        int iw = 1672, ih = 941;
        if (w <= 0 || h <= 0) return;
        double scale = Math.max((double)w / iw, (double)h / ih);
        int drawW = (int)Math.ceil(iw * scale), drawH = (int)Math.ceil(ih * scale);
        graphics.m_280411_(PANORAMA, (w - drawW) / 2, (h - drawH) / 2,
            drawW, drawH, 0, 0, iw, ih, iw, ih);
        if (darkness != 0) graphics.m_280509_(0, 0, w, h, darkness);
    }

    public static void title(GuiGraphics graphics, int width, float alpha) {
        int w = Math.min(340, width - 12);
        if (w <= 0) return;
        int h = Math.max(1, w * 116 / 768);
        graphics.m_280246_(1, 1, 1, alpha);
        graphics.m_280411_(LOGO, (width - w) / 2, 18, w, h, 0, 0, 768, 116, 768, 116);
        graphics.m_280246_(1, 1, 1, 1);
    }
}

