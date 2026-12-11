package ru.bigwarp;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import java.util.Locale;

class EditPointScreen extends Screen {
    private final int slot;
    private final EditBox[] boxes = new EditBox[4];
    private String error = "";

    EditPointScreen(int slot) {
        super(Component.literal("Точка телепортации"));
        this.slot = slot;
    }

    @Override
    protected void init() {
        Points.Point p = Points.slots.get(slot);
        String[] values = p != null
                ? new String[]{p.name(), num(p.x()), num(p.y()), num(p.z())}
                : new String[]{"Точка " + (slot + 1), num(minecraft.player.getX()),
                        num(minecraft.player.getY()), num(minecraft.player.getZ())};
        int x = width / 2 - 100, y = height / 2 - 70;
        for (int i = 0; i < 4; i++) {
            // при изменении размера окна не теряем набранный текст
            String v = boxes[i] != null ? boxes[i].getValue() : values[i];
            boxes[i] = new EditBox(font, x + 20, y + i * 26, 180, 20, Component.literal("поле"));
            boxes[i].setMaxLength(40);
            boxes[i].setValue(v);
            addRenderableWidget(boxes[i]);
        }
        addRenderableWidget(Button.builder(Component.literal("§d✔ Сохранить"), b -> save())
                .bounds(x, y + 112, 98, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Отмена"), b -> back())
                .bounds(x + 102, y + 112, 98, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Взять мои координаты"), b -> {
            boxes[1].setValue(num(minecraft.player.getX()));
            boxes[2].setValue(num(minecraft.player.getY()));
            boxes[3].setValue(num(minecraft.player.getZ()));
            BigWarp.sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.5f, 1f);
        }).bounds(x, y + 136, 200, 20).build());
    }

    private static String num(double d) { return String.format(Locale.ROOT, "%.2f", d); }

    private static double parse(EditBox b) {
        double d = Double.parseDouble(b.getValue().trim().replace(',', '.'));
        if (!Double.isFinite(d)) throw new NumberFormatException();
        return d;
    }

    private void save() {
        try {
            Points.Point old = Points.slots.get(slot);
            double x = parse(boxes[1]), y = parse(boxes[2]), z = parse(boxes[3]);
            boolean sameSpot = old != null && num(old.x()).equals(num(x)) && num(old.z()).equals(num(z));
            String dim = sameSpot ? old.dim() : minecraft.player.level().dimension().identifier().getPath();
            String name = boxes[0].getValue().isBlank() ? "Точка " + (slot + 1) : boxes[0].getValue().trim();
            Points.slots.put(slot, new Points.Point(name, x, y, z, dim));
            Points.save();
            BigWarp.sound(SoundEvents.PLAYER_LEVELUP, 1.3f, 1f);
            back();
        } catch (NumberFormatException e) {
            error = "Координаты должны быть числами!";
            BigWarp.sound(SoundEvents.BEACON_DEACTIVATE, 0.7f, 1f);
        }
    }

    private void back() { minecraft.gui.setScreen(new WheelScreen(true)); }

    @Override public void onClose() { back(); }
    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int cx = width / 2, y = height / 2 - 70;
        g.fill(cx - 112, y - 28, cx + 112, y + 180, 0xFF9D4EDD);
        g.fillGradient(cx - 110, y - 26, cx + 110, y + 178, 0xF03C096C, 0xF0120022);
        super.extractRenderState(g, mx, my, delta);
        g.centeredText(font, "✦ ТОЧКА ТЕЛЕПОРТАЦИИ ✦", cx, y - 17, 0xFFE0AAFF);
        String[] labels = {"✎", "X", "Y", "Z"};
        for (int i = 0; i < 4; i++) g.text(font, labels[i], cx - 98, y + 6 + i * 26, 0xFFC77DFF);
        g.centeredText(font, error, cx, y + 165, 0xFFFF6688);
    }
}
