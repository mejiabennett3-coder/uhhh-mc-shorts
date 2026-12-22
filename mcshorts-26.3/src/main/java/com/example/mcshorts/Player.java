package com.example.mcshorts;

import de.keksuccino.rinku.Rinku;
import de.keksuccino.rinku.RinkuBrowser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;

/** The one browser window: position, size, drawing and YouTube controls. */
public final class Player {
    static final String SHORTS = "https://www.youtube.com/shorts";
    static final int BAR = 44, R = 10, BG = 0xFF0F0F0F;

    static RinkuBrowser browser;
    static int x = 20, y = 20, w, h;
    static boolean wide = false, auto = false;
    private static int ticks;

    static boolean open() {
        if (browser != null) return true;
        Minecraft mc = Minecraft.getInstance();
        if (!Rinku.isInitialized()) return false;
        browser = Rinku.createBrowser(SHORTS, false);
        layout();
        return true;
    }

    static void close() {
        if (browser != null) browser.close();
        browser = null;
    }

    /** Medium sized: tall for Shorts, wide for search and long videos. */
    static void layout() {
        var win = Minecraft.getInstance().getWindow();
        int sw = win.getGuiScaledWidth(), sh = win.getGuiScaledHeight();
        w = Math.min(wide ? 380 : 210, sw - 8);
        h = Math.min(wide ? 230 : 330, sh - BAR - 8);
        clamp();
        if (browser != null) browser.resize((int) (w * win.getGuiScale()), (int) (h * win.getGuiScale()));
    }

    static void clamp() {
        var win = Minecraft.getInstance().getWindow();
        x = Math.max(0, Math.min(x, win.getGuiScaledWidth() - w));
        y = Math.max(0, Math.min(y, win.getGuiScaledHeight() - h - BAR));
    }

    static void load(String url, boolean wideLayout) {
        if (browser == null) return;
        wide = wideLayout;
        browser.loadURL(url);
        layout();
    }

    private static void js(String code) {
        if (browser != null) browser.executeJavaScript(code, browser.getURL(), 0);
    }

    static void scroll(boolean down) {
        js("document.querySelector('#navigation-button-" + (down ? "down" : "up") + " button')?.click()");
    }

    static void toggleAuto() {
        auto = !auto;
    }

    static void tick() {
        if (browser == null || ++ticks % 10 != 0) return;
        // Installs a listener once per page: when a Short is about to end, go to the next one
        js("window.__auto=" + auto + ";if(!window.__hooked){window.__hooked=true;"
                + "document.addEventListener('timeupdate',e=>{const v=e.target,p=location.pathname;"
                + "if(window.__auto&&p.startsWith('/shorts/')&&v.duration&&v.duration-v.currentTime<0.4&&window.__done!==p){"
                + "window.__done=p;document.querySelector('#navigation-button-down button')?.click();}},true);}");
    }

    /** Fills a rectangle with rounded top and/or bottom corners. */
    private static void rounded(GuiGraphicsExtractor g, int x0, int y0, int width, int height, int color) {
        for (int row = 0; row < height; row++) {
            int d = Math.min(row, height - 1 - row), inset = 0;
            if (d < R) inset = (int) Math.round(R - Math.sqrt(R * R - (R - d - 0.5) * (R - d - 0.5)));
            g.fill(x0 + inset, y0 + row, x0 + width - inset, y0 + row + 1, color);
        }
    }

    static void draw(GuiGraphicsExtractor g) {
        if (browser == null) return;
        rounded(g, x - 3, y - 3, w + 6, h + BAR + 6, BG);
        g.text(Minecraft.getInstance().font, auto ? "YouTube  [AUTO]" : "YouTube", x + 6, y + 6, 0xFFFFFFFF);

        if (!browser.isTextureReady() || browser.getTextureIdentifier() == null) return;
        // Draw the page, trimming the bottom rows to round the corners
        int top = y + BAR, square = h - R;
        strip(g, 0, 0, w, square, top);
        for (int row = square; row < h; row++) {
            double d = row - square + 0.5;
            int inset = (int) Math.round(R - Math.sqrt(R * R - d * d));
            strip(g, inset, row, w - inset * 2, 1, top);
        }
    }

    private static void strip(GuiGraphicsExtractor g, int left, int row, int width, int height, int top) {
        g.blit(RenderPipelines.GUI_TEXTURED, browser.getTextureIdentifier(),
                x + left, top + row, left, row, width, height, w, h);
    }
}
