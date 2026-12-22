package com.example.mcshorts;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Mouse-and-keyboard mode: drag the title bar, search, click inside the page. */
public class PlayerScreen extends Screen {
    private EditBox search;
    private boolean dragging;
    private double grabX, grabY;

    public PlayerScreen() {
        super(Component.literal("YouTube"));
    }

    @Override
    protected void init() {
        Player.layout();
        String old = search == null ? "" : search.getValue();
        search = new EditBox(font, 0, 0, Player.w - 8, 16, Component.literal("Search"));
        search.setHint(Component.literal("Search, then press Enter"));
        search.setMaxLength(200);
        search.setValue(old);
        addRenderableWidget(search);
        button("Shorts", 0, () -> Player.load(Player.SHORTS, false));
        button("Login", 1, () -> Player.load("https://accounts.google.com/ServiceLogin?service=youtube&continue=https://www.youtube.com/", true));
        button("Auto", 2, Player::toggleAuto);
        button("X", 3, () -> { Player.close(); onClose(); });
        place();
    }

    private void button(String label, int i, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> {
            action.run();
            if (Player.browser != null) rebuildWidgets();
        }).bounds(0, i, 34, 14).build());
    }

    /** Moves the widgets along with the window. */
    private void place() {
        int i = 0;
        for (var child : children()) {
            if (child instanceof Button b) {
                b.setPosition(Player.x + Player.w - (4 - i) * 36, Player.y + 3);
                i++;
            }
        }
        search.setPosition(Player.x + 4, Player.y + 23);
    }

    private boolean onPage(double mx, double my) {
        return mx >= Player.x && mx < Player.x + Player.w
                && my >= Player.y + Player.BAR && my < Player.y + Player.BAR + Player.h;
    }

    private int px(double mx) { return (int) ((mx - Player.x) * minecraft.getWindow().getGuiScale()); }
    private int py(double my) { return (int) ((my - Player.y - Player.BAR) * minecraft.getWindow().getGuiScale()); }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        // no blur or dimming
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        Player.draw(g);
        super.extractRenderState(g, mx, my, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        if (super.mouseClicked(e, doubled)) return true;
        if (Player.browser == null) return false;
        double mx = e.x(), my = e.y();
        if (onPage(mx, my)) {
            setFocused(null);
            Player.browser.setFocus(true);
            Player.browser.sendMousePress(px(mx), py(my), e.button());
        } else if (mx >= Player.x && mx < Player.x + Player.w && my >= Player.y && my < Player.y + Player.BAR) {
            dragging = true;
            grabX = mx - Player.x;
            grabY = my - Player.y;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragging) {
            Player.x = (int) (e.x() - grabX);
            Player.y = (int) (e.y() - grabY);
            Player.clamp();
            place();
            return true;
        }
        if (Player.browser != null) Player.browser.sendMouseMove(px(e.x()), py(e.y()));
        return super.mouseDragged(e, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        dragging = false;
        if (Player.browser != null) Player.browser.sendMouseRelease(px(e.x()), py(e.y()), e.button());
        return super.mouseReleased(e);
    }

    @Override
    public void mouseMoved(double mx, double my) {
        if (Player.browser != null && onPage(mx, my)) Player.browser.sendMouseMove(px(mx), py(my));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (Player.browser != null && onPage(mx, my)) Player.browser.sendMouseWheel(px(mx), py(my), sy, 0);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int key = e.key();
        if (key == InputConstants.KEY_ESCAPE) { onClose(); return true; }
        if (key == InputConstants.KEY_UP) { Player.scroll(false); return true; }
        if (key == InputConstants.KEY_DOWN) { Player.scroll(true); return true; }
        if (search.isFocused()) {
            if ((key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) && !search.getValue().isBlank()) {
                Player.load("https://www.youtube.com/results?search_query="
                        + URLEncoder.encode(search.getValue(), StandardCharsets.UTF_8), true);
                rebuildWidgets();
                setFocused(null);
                return true;
            }
            return super.keyPressed(e);
        }
        if (Player.browser != null) Player.browser.sendKeyPress(e);
        return true;
    }

    @Override
    public boolean keyReleased(KeyEvent e) {
        if (!search.isFocused() && Player.browser != null)
            Player.browser.sendKeyRelease(e);
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent e) {
        if (search.isFocused()) return super.charTyped(e);
        if (Player.browser != null) Player.browser.sendKeyTyped((char) e.codepoint(), 0);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
