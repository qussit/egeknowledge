package com.egeknowledge.screen;

import com.egeknowledge.networking.EgeNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The "Мой ЕГЭ" settings screen. Lets the player mark the task numbers they
 * have studied, pick a difficulty, a source filter, the number of attempts,
 * and toggles for random order / avoiding recent repeats.
 */
public final class TopicsScreen extends Screen {

    private static final String[] DIFF_KEYS = {"any", "easy", "medium", "hard"};
    private static final String[] DIFF_LABELS = {"Любая", "Лёгкая", "Средняя", "Сложная"};
    private static final int[] ATTEMPT_VALUES = {1, 2, 3, 5, -1};
    private static final String[] ATTEMPT_LABELS = {"1", "2", "3", "5", "Без ограничений"};

    private final EgeNetworking.TopicsDto dto;
    private final Set<Integer> enabled = new LinkedHashSet<>();
    private final List<String> sources = new ArrayList<>(); // first entry = "all"

    private int difficultyIndex = 0;
    private int attemptIndex = 2; // default 3
    private int sourceIndex = 0;
    private boolean randomOrder = true;
    private boolean avoidRecent = true;

    private int scroll = 0;
    private int maxScroll = 0;
    private int listLeft, listRight, listTop, listBottom;

    private Button difficultyButton;
    private Button attemptsButton;
    private Button sourceButton;
    private Button randomButton;
    private Button recentButton;

    public TopicsScreen(EgeNetworking.TopicsDto dto) {
        super(Component.literal("Мой ЕГЭ"));
        this.dto = dto;
        this.enabled.addAll(dto.settings.enabledTopics);
        this.sources.add("all");
        this.sources.addAll(dto.availableSources);
        for (int i = 0; i < DIFF_KEYS.length; i++) {
            if (DIFF_KEYS[i].equals(dto.settings.difficulty)) difficultyIndex = i;
        }
        for (int i = 0; i < ATTEMPT_VALUES.length; i++) {
            if (ATTEMPT_VALUES[i] == dto.settings.attempts) attemptIndex = i;
        }
        for (int i = 0; i < sources.size(); i++) {
            if (!sources.get(i).equals("all")
                    && dto.settings.sources != null && dto.settings.sources.contains(sources.get(i))) {
                sourceIndex = i;
            }
        }
        this.randomOrder = dto.settings.randomOrder;
        this.avoidRecent = dto.settings.avoidRecent;
    }

    @Override
    protected void init() {
        listLeft = 20;
        listRight = width - 20;
        listTop = 58;
        listBottom = height - 96;

        int rows = 27;
        maxScroll = Math.max(0, rows * 22 - (listBottom - listTop));

        int half = (width - 16) / 2;
        addRenderableWidget(Button.builder(Component.literal("Все номера"), b -> setAll(true))
                .bounds(width / 2 - half - 4, listTop - 26, half, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Снять все"), b -> setAll(false))
                .bounds(width / 2 + 4, listTop - 26, half, 18).build());

        int row1 = height - 84;
        int row2 = height - 60;
        difficultyButton = addRenderableWidget(Button.builder(Component.literal(""), b -> cycleDifficulty())
                .bounds(20, row1, 150, 20).build());
        attemptsButton = addRenderableWidget(Button.builder(Component.literal(""), b -> cycleAttempts())
                .bounds(180, row1, 150, 20).build());
        sourceButton = addRenderableWidget(Button.builder(Component.literal(""), b -> cycleSource())
                .bounds(20, row2, 150, 20).build());
        randomButton = addRenderableWidget(Button.builder(Component.literal(""), b -> { randomOrder = !randomOrder; })
                .bounds(180, row2, 150, 20).build());
        recentButton = addRenderableWidget(Button.builder(Component.literal(""), b -> { avoidRecent = !avoidRecent; })
                .bounds(340, row2, 150, 20).build());
        refreshLabels();

        addRenderableWidget(Button.builder(Component.literal("Готово"), b -> { save(); onClose(); })
                .bounds(width - 220, height - 30, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Сброс статистики"), b -> resetStats())
                .bounds(width - 112, height - 30, 100, 20).build());
    }

    private void setAll(boolean on) {
        enabled.clear();
        if (on) for (int i = 1; i <= 27; i++) enabled.add(i);
    }

    private void cycleDifficulty() {
        difficultyIndex = (difficultyIndex + 1) % DIFF_KEYS.length;
        refreshLabels();
    }

    private void cycleAttempts() {
        attemptIndex = (attemptIndex + 1) % ATTEMPT_VALUES.length;
        refreshLabels();
    }

    private void cycleSource() {
        sourceIndex = (sourceIndex + 1) % sources.size();
        refreshLabels();
    }

    private void refreshLabels() {
        difficultyButton.setMessage(Component.literal("Сложность: " + DIFF_LABELS[difficultyIndex]));
        attemptsButton.setMessage(Component.literal("Попытки: " + ATTEMPT_LABELS[attemptIndex]));
        sourceButton.setMessage(Component.literal("Источник: " + (sourceIndex == 0 ? "Все" : sources.get(sourceIndex))));
        randomButton.setMessage(Component.literal("Случайный порядок: " + (randomOrder ? "Вкл" : "Выкл")));
        recentButton.setMessage(Component.literal("Без повторов: " + (avoidRecent ? "Вкл" : "Выкл")));
    }

    private void save() {
        EgeNetworking.SettingsDto s = new EgeNetworking.SettingsDto();
        s.enabledTopics = new ArrayList<>(enabled);
        s.difficulty = DIFF_KEYS[difficultyIndex];
        s.attempts = ATTEMPT_VALUES[attemptIndex];
        s.randomOrder = randomOrder;
        s.avoidRecent = avoidRecent;
        if (sourceIndex > 0) s.sources.add(sources.get(sourceIndex));
        ClientPlayNetworking.send(EgeNetworking.SAVE_SETTINGS,
                PacketByteBufs.create().writeUtf(EgeNetworking.GSON.toJson(s)));
    }

    private void resetStats() {
        ClientPlayNetworking.send(EgeNetworking.RESET_STATS, PacketByteBufs.create());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        renderBackground(g);
        g.drawCenteredString(font, "Мой ЕГЭ", width / 2, 12, 0xFFFFFF);
        g.drawCenteredString(font, "Отметьте номера, которые вы уже изучили", width / 2, 28, 0xAAAAAA);

        g.enableScissor(listLeft, listTop, listRight, listBottom);
        for (int i = 0; i < 27; i++) {
            int rowY = listTop - scroll + i * 22;
            if (rowY + 20 < listTop || rowY > listBottom) continue;
            int number = i + 1;
            boolean checked = enabled.contains(number);

            int boxX = listLeft + 8;
            int boxY = rowY + 4;
            g.fill(boxX, boxY, boxX + 12, boxY + 12, checked ? 0xFF3A9D3A : 0xFF1F1F1F);
            g.fill(boxX, boxY, boxX + 12, boxY + 1, 0xFFAAAAAA);
            g.fill(boxX, boxY, boxX + 1, boxY + 12, 0xFFAAAAAA);
            g.fill(boxX + 11, boxY, boxX + 12, boxY + 12, 0xFF555555);
            g.fill(boxX, boxY + 11, boxX + 12, boxY + 12, 0xFF555555);
            if (checked) g.fill(boxX + 3, boxY + 3, boxX + 9, boxY + 9, 0xFFFFFFFF);

            g.drawString(font, "№ " + number, boxX + 20, rowY + 6, checked ? 0xFFFFFF : 0x808080);
        }
        g.disableScissor();

        if (maxScroll > 0) {
            int trackH = listBottom - listTop;
            int thumbH = Math.max(20, (int) (trackH * (trackH / (float) (trackH + maxScroll))));
            int thumbY = listTop + (int) ((trackH - thumbH) * (scroll / (float) maxScroll));
            g.fill(listRight - 4, listTop, listRight - 2, listBottom, 0x22FFFFFF);
            g.fill(listRight - 4, thumbY, listRight - 2, thumbY + thumbH, 0x88FFFFFF);
        }

        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= listLeft && mouseX <= listRight && mouseY >= listTop && mouseY <= listBottom) {
            int index = (int) ((mouseY - listTop + scroll) / 22);
            if (index >= 0 && index < 27) {
                int number = index + 1;
                if (enabled.contains(number)) enabled.remove(number);
                else enabled.add(number);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) (amount * 18)));
        return super.mouseScrolled(mouseX, mouseY, amount);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
