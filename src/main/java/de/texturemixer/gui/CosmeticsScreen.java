package de.texturemixer.gui;

import de.texturemixer.MixerConfig;
import de.texturemixer.cosmetic.PikachuCosmetic;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Reiter "Cosmetics": Pikachu auf der Schulter (an/aus, Schulter, Position, Größe). Sichtbar in der Außenansicht (F5). */
public class CosmeticsScreen extends Screen {
    private static final int ROW = 27;
    /** {Name, min, max}. */
    private static final Object[][] SLIDERS = {
            {"Height", -2.0, 6.0}, {"Forward", -4.0, 8.0}, {"Side distance", 4.0, 10.0}, {"Size", 0.2, 0.75}};

    private final Screen parent;
    private int pxL, pxR, pyT, pyB, rx, rw, ctlX, ctlW;
    private boolean wasLeft, mouseInit;
    private int drag = -1;

    public CosmeticsScreen(Screen parent) {
        super(Component.literal("Cosmetics"));
        this.parent = parent;
    }

    private PikachuCosmetic.Settings s() {
        return PikachuCosmetic.cfg();
    }

    @Override
    protected void init() {
        int w = Math.min(this.width - 16, 380);
        int h = Math.min(this.height - 16, 300);
        pxL = (this.width - w) / 2;
        pxR = pxL + w;
        pyT = (this.height - h) / 2;
        pyB = pyT + h;
        rx = pxL + 14;
        rw = w - 28;
        ctlX = rx + 110;
        ctlW = pxR - 14 - ctlX;
    }

    private int rowY(int i) {
        return pyT + 40 + i * ROW;
    }

    private int tw(String s) {
        return this.font.width(MonoFont.text(s));
    }

    private void txt(GuiGraphicsExtractor ctx, String t, int x, int y, int color) {
        ctx.text(this.font, MonoFont.text(t), x, y, color, false);
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private double get(int i) {
        PikachuCosmetic.Settings s = s();
        return switch (i) {
            case 0 -> s.height;
            case 1 -> s.forward;
            case 2 -> s.side;
            default -> s.size;
        };
    }

    private void set(int i, double v) {
        PikachuCosmetic.Settings s = s();
        switch (i) {
            case 0 -> s.height = v;
            case 1 -> s.forward = v;
            case 2 -> s.side = v;
            default -> s.size = v;
        }
    }

    private void click(int mx, int my) {
        PikachuCosmetic.Settings s = s();
        int hw = (rw - 6) / 2;
        if (in(mx, my, rx, rowY(0), rw, 20)) {
            s.enabled = !s.enabled;
            MixerConfig.get().save();
        }
        if (in(mx, my, rx, rowY(1), hw, 20)) {
            s.left = true;
            MixerConfig.get().save();
        }
        if (in(mx, my, rx + hw + 6, rowY(1), hw, 20)) {
            s.left = false;
            MixerConfig.get().save();
        }
        for (int i = 0; i < SLIDERS.length; i++) {
            if (in(mx, my, ctlX, rowY(2 + i), ctlW - 50, 20)) drag = i;
        }
        if (in(mx, my, rx, rowY(6), hw, 20)) {
            s.animations = !s.animations;
            MixerConfig.get().save();
        }
        if (in(mx, my, rx + hw + 6, rowY(6), hw, 20)) {
            s.reset();
            MixerConfig.get().save();
        }
        if (in(mx, my, rx, pyB - 30, rw, 22)) onClose();
    }

    private void handleMouse(int mx, int my) {
        if (this.minecraft == null) return;
        long h = this.minecraft.getWindow().handle();
        boolean left = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (!mouseInit) {
            mouseInit = true;
            wasLeft = left;
            return;
        }
        boolean press = left && !wasLeft;
        wasLeft = left;
        if (press) click(mx, my);
        if (!left) {
            if (drag >= 0) MixerConfig.get().save();
            drag = -1;
        }
        if (left && drag >= 0) {
            double min = (Double) SLIDERS[drag][1], max = (Double) SLIDERS[drag][2];
            double v = Math.max(0.0, Math.min(1.0, (mx - ctlX) / (double) (ctlW - 50)));
            set(drag, Math.round((min + v * (max - min)) * 100.0) / 100.0);
        }
    }

    @Override
    public void onClose() {
        MixerConfig.get().save();
        this.minecraft.gui.setScreen(parent);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
    }

    private void button(GuiGraphicsExtractor ctx, int x, int y, int w, String label, boolean on, boolean hov) {
        Fx.panel(ctx, x, y, w, 20, on ? Theme.accentFill() : (hov ? Theme.field() : Theme.button()),
                on ? Theme.accent() : (hov ? Theme.hoverBorder() : Theme.border()), 4);
        txt(ctx, label, x + (w - tw(label)) / 2, y + 6, on ? Theme.accentText() : Theme.text());
    }

    private void slider(GuiGraphicsExtractor ctx, int x, int y, int w, float v, String label, boolean hov) {
        Fx.roundRect(ctx, x, y + 8, w, 4, 2, Theme.border());
        int fillW = Math.round(w * v);
        Fx.roundRect(ctx, x, y + 8, Math.max(4, fillW), 4, 2, Theme.accent());
        int kx = x + fillW;
        if (hov) Fx.glow(ctx, kx - 5, y + 5, 10, 10, 5, Theme.accent(), 0.6f);
        Fx.roundRect(ctx, kx - 5, y + 5, 10, 10, 5, Theme.accent());
        txt(ctx, label, x + w + 8, y + 6, Theme.text());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx, int mx, int my, float delta) {
        handleMouse(mx, my);
        Theme.update();
        PikachuCosmetic.Settings s = s();
        ctx.fill(0, 0, this.width, this.height, Theme.scrim());
        Fx.window(ctx, pxL, pyT, pxR - pxL, pyB - pyT, 10, 1f);
        Fx.roundRect(ctx, pxL + 1, pyT + 1, pxR - pxL - 2, 27, 9, Theme.header(), true, false);
        Fx.rectF(ctx, pxL + 8, pyT + 28f, pxR - pxL - 16, 0.6f, Theme.border());
        Fx.rectF(ctx, pxL + 8, pyT + 27.7f, 60, 1f, Theme.accent());
        txt(ctx, "COSMETICS", pxL + 14, pyT + 10, Theme.text());

        int hw = (rw - 6) / 2;
        button(ctx, rx, rowY(0), rw, "Pikachu on shoulder: " + (s.enabled ? "ON" : "OFF"), s.enabled, in(mx, my, rx, rowY(0), rw, 20));
        button(ctx, rx, rowY(1), hw, "Left shoulder", s.left, in(mx, my, rx, rowY(1), hw, 20));
        button(ctx, rx + hw + 6, rowY(1), hw, "Right shoulder", !s.left, in(mx, my, rx + hw + 6, rowY(1), hw, 20));
        for (int i = 0; i < SLIDERS.length; i++) {
            double min = (Double) SLIDERS[i][1], max = (Double) SLIDERS[i][2];
            txt(ctx, (String) SLIDERS[i][0], rx, rowY(2 + i) + 6, Theme.text());
            slider(ctx, ctlX, rowY(2 + i), ctlW - 50, (float) ((get(i) - min) / (max - min)),
                    String.format(java.util.Locale.ROOT, "%.2f", get(i)),
                    drag == i || in(mx, my, ctlX, rowY(2 + i), ctlW - 50, 20));
        }
        button(ctx, rx, rowY(6), hw, "Idle motion: " + (s.animations ? "ON" : "OFF"), s.animations, in(mx, my, rx, rowY(6), hw, 20));
        button(ctx, rx + hw + 6, rowY(6), hw, "Reset", false, in(mx, my, rx + hw + 6, rowY(6), hw, 20));
        txt(ctx, "Only you can see Pikachu, in third person (F5).", rx, rowY(7) + 4, Theme.faint());

        button(ctx, rx, pyB - 30, rw, "Back", false, in(mx, my, rx, pyB - 30, rw, 22));
    }
}
