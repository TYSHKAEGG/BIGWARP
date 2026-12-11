package ru.bigwarp;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import java.util.Locale;

class WheelScreen extends Screen {
    private static final int SECTORS = 8, INNER = 38, OUTER = 108;
    private static int page = 0;
    private boolean editing;
    private int hover = -1, confirmDelete = -1;
    private final long opened = System.currentTimeMillis();

    WheelScreen(boolean editing) {
        super(Component.literal("BIG WARP"));
        this.editing = editing;
    }

    @Override
    protected void init() {
        BigWarp.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1f);
        BigWarp.sound(SoundEvents.BEACON_ACTIVATE, 1.8f, 0.5f);
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {}

    private int sectorAt(double mx, double my) {
        double dx = mx - width / 2.0, dy = my - height / 2.0;
        if (Math.hypot(dx, dy) < INNER) return -1;
        return angleSector(dx, dy);
    }

    private static int angleSector(double dx, double dy) {
        double a = Math.atan2(dy, dx) + Math.PI / 2 + Math.PI / SECTORS;
        a = (a + Math.PI * 2) % (Math.PI * 2);
        return (int) (a / (Math.PI * 2 / SECTORS)) % SECTORS;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int cx = width / 2, cy = height / 2;
        long t = System.currentTimeMillis();
        float grow = Math.min(1f, (t - opened) / 180f);
        int outer = (int) (INNER + (OUTER - INNER) * grow);

        int now = sectorAt(mx, my);
        if (now != hover) {
            hover = now;
            confirmDelete = -1;
            if (now >= 0) BigWarp.sound(SoundEvents.AMETHYST_BLOCK_HIT, 0.8f + now * 0.1f, 1f);
        }

        g.fillGradient(0, 0, width, height, 0x90100020, 0xB0300055);

        // кольцо рисуется горизонтальными полосками
        for (int y = -outer - 6; y <= outer + 6; y++) {
            int start = -outer - 6, last = color(start, y, outer, t);
            for (int x = start + 1; x <= outer + 7; x++) {
                int c = x > outer + 6 ? 0 : color(x, y, outer, t);
                if (c != last || x > outer + 6) {
                    if (last != 0) g.fill(cx + start, cy + y, cx + x, cy + y + 1, last);
                    start = x;
                    last = c;
                }
            }
        }

        // летающие искры
        for (int i = 0; i < 24; i++) {
            double a = t / 900.0 + i * Math.PI / 12;
            double r = outer + 14 + 7 * Math.sin(t / 300.0 + i);
            int x = cx + (int) (Math.cos(a) * r), y = cy + (int) (Math.sin(a) * r);
            g.fill(x, y, x + 2, y + 2, i % 2 == 0 ? 0xFFE0AAFF : 0xFF9D4EDD);
        }

        for (int i = 0; i < SECTORS; i++) {
            double a = -Math.PI / 2 + i * Math.PI * 2 / SECTORS;
            int x = cx + (int) (Math.cos(a) * 74), y = cy + (int) (Math.sin(a) * 74) - 4;
            Points.Point p = Points.slots.get(page * SECTORS + i);
            String label = p == null ? (editing ? "+" : "—") : font.plainSubstrByWidth(p.name(), 48);
            g.centeredText(font, label, x, y, i == hover ? 0xFFFFFFFF : 0xFFD9B8FF);
        }

        g.centeredText(font, "BIG WARP", cx, cy - 9, 0xFFE0AAFF);
        g.centeredText(font, "стр. " + (page + 1), cx, cy + 3, 0xFFB388EB);

        Points.Point p = hover < 0 ? null : Points.slots.get(page * SECTORS + hover);
        if (p != null) {
            String info = String.format(Locale.ROOT, "%s  [%.0f %.0f %.0f]  %s",
                    p.name(), p.x(), p.y(), p.z(), p.dim());
            boolean other = !p.dim().equals(minecraft.player.level().dimension().identifier().getPath());
            g.centeredText(font, info, cx, cy - OUTER - 36, other ? 0xFFFF7799 : 0xFFFFFFFF);
        }

        String help = confirmDelete >= 0 ? "ПКМ ещё раз — удалить"
                : editing ? "РЕДАКТОР: ЛКМ — создать/изменить, ПКМ — удалить, Esc — выход"
                : "Наведи и отпусти клавишу  •  колёсико — страницы";
        g.centeredText(font, help, cx, cy + OUTER + 26, editing ? 0xFFFF9CF5 : 0xFFC9A0FF);
    }

    private int color(int x, int y, int outer, long t) {
        double d = Math.hypot(x + 0.5, y + 0.5);
        if (d < INNER - 3) return 0xE0180030;
        if (d < INNER) return 0xFFC77DFF;
        if (d > outer + 4) return 0;
        if (d > outer) {
            int alpha = 150 + (int) (90 * Math.sin(t / 200.0));
            return (alpha << 24) | 0x9D4EDD;
        }
        int s = angleSector(x + 0.5, y + 0.5);
        // тёмные зазоры между секторами
        if (s != angleSector(x + 2.5, y + 0.5) || s != angleSector(x + 0.5, y + 2.5)) return 0xFF12001F;
        if (s == hover) return editing ? 0xF0D100A8 : 0xF07B2CBF;
        return s % 2 == 0 ? 0xD03C096C : 0xD0240046;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (BigWarp.editKey.matches(e)) {
            if (!editing) BigWarp.sound(SoundEvents.END_PORTAL_FRAME_FILL, 1.4f, 1f);
            editing = true;
            return true;
        }
        return super.keyPressed(e);
    }

    @Override
    public boolean keyReleased(KeyEvent e) {
        if (BigWarp.menuKey.matches(e) && !editing) {
            Points.Point p = hover < 0 ? null : Points.slots.get(page * SECTORS + hover);
            onClose();
            if (p != null) teleport(p);
            return true;
        }
        return super.keyReleased(e);
    }

    private void teleport(Points.Point p) {
        BigWarp.sound(SoundEvents.ENDERMAN_TELEPORT, 1f, 1f);
        BigWarp.sound(SoundEvents.PLAYER_LEVELUP, 1.6f, 0.7f);
        minecraft.player.connection.sendCommand(
                String.format(Locale.ROOT, "tppos %.2f %.2f %.2f", p.x(), p.y(), p.z()));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        int s = sectorAt(e.x(), e.y());
        if (s < 0 || !editing) return true;
        int slot = page * SECTORS + s;
        if (e.button() == 0) {
            minecraft.gui.setScreen(new EditPointScreen(slot));
        } else if (e.button() == 1 && Points.slots.containsKey(slot)) {
            if (confirmDelete == slot) {
                Points.slots.remove(slot);
                Points.save();
                confirmDelete = -1;
                BigWarp.sound(SoundEvents.BEACON_DEACTIVATE, 1.5f, 1f);
            } else {
                confirmDelete = slot;
                BigWarp.sound(SoundEvents.AMETHYST_BLOCK_HIT, 0.5f, 1f);
            }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        page = Math.floorMod(page - (int) Math.signum(sy), 5);
        confirmDelete = -1;
        BigWarp.sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f + page * 0.2f, 0.8f);
        return true;
    }
}
