package com.egeknowledge.screen;

import com.egeknowledge.networking.EgeNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * The statistics screen: totals, accuracy, average time, best streak,
 * per-task-number progress and the recent-task history. Scrolls with the
 * mouse wheel when the content does not fit.
 */
public final class StatisticsScreen extends Screen {

    private final EgeNetworking.StatsDto stats;
    private int scroll = 0;
    private int maxScroll = 0;
    private int listTop, listBottom;

    private static final class Line {
        final String text;
        final int color;
        final int x;
        final boolean bold;

        Line(String text, int color, int x, boolean bold) {
            this.text = text;
            this.color = color;
            this.x = x;
            this.bold = bold;
        }
    }

    private final List<Line> lines = new ArrayList<>();

    public StatisticsScreen(EgeNetworking.StatsDto stats) {
        super(Component.literal("Статистика"));
        this.stats = stats;
    }

    @Override
    protected void init() {
        listTop = 40;
        listBottom = height - 40;
        lines.clear();

        addLine("Статистика", 0xFFFFFF, width / 2, true);
        addLine("", 0, 0, false);

        addLine("Всего заданий: " + stats.solved, 0xE0E0E0, 20, false);
        addLine("Правильных ответов: " + stats.correct, 0x55FF55, 20, false);
        addLine("Неправильных ответов: " + stats.wrong, 0xFF5555, 20, false);
        addLine("Пропущенных: " + stats.skipped, 0xAAAAAA, 20, false);
        addLine("Точность: " + stats.accuracy + "%", 0xE0E0E0, 20, false);
        addLine("Среднее время: " + formatTime(stats.avgTimeMs), 0xE0E0E0, 20, false);
        addLine("Лучшая серия: " + stats.bestStreak, 0xFFE066, 20, false);
        addLine("Текущая серия: " + stats.currentStreak, 0xFFE066, 20, false);

        if (!stats.topics.isEmpty()) {
            addLine("", 0, 0, false);
            addLine("Прогресс по номерам", 0xFFFFFF, width / 2, true);
            for (EgeNetworking.TopicRowDto t : stats.topics) {
                int total = t.correct + t.wrong + t.skipped;
                String pct = total > 0 ? (t.correct * 100 / total) + "%" : "—";
                addLine(String.format("№%02d  ✓ %d  ✗ %d  ⏭ %d  (%s)", t.number, t.correct, t.wrong, t.skipped, pct),
                        0xC0C0C0, 28, false);
            }
        }

        if (!stats.history.isEmpty()) {
            addLine("", 0, 0, false);
            addLine("Последние задания", 0xFFFFFF, width / 2, true);
            for (EgeNetworking.HistoryDto h : stats.history) {
                String outcome = switch (h.outcome) {
                    case "correct" -> "✓";
                    case "wrong" -> "✗";
                    default -> "⏭";
                };
                int color = h.outcome.equals("correct") ? 0x55FF55 : h.outcome.equals("wrong") ? 0xFF5555 : 0xAAAAAA;
                addLine(String.format("%s №%d · %s · %s", outcome, h.number, h.source.isEmpty() ? "—" : h.source, formatTime(h.ms)),
                        color, 28, false);
            }
        }

        addLine("", 0, 0, false);
        maxScroll = Math.max(0, lines.size() * 13 - (listBottom - listTop));

        addRenderableWidget(Button.builder(Component.literal("Готово"), b -> onClose())
                .bounds((width - 120) / 2, height - 30, 120, 20).build());
    }

    private void addLine(String text, int color, int x, boolean bold) {
        if (bold) {
            lines.add(new Line(text, color, x, true));
        } else if (text.isEmpty()) {
            lines.add(new Line("", 0, 0, false));
        } else {
            lines.add(new Line(text, color, x, false));
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        renderBackground(g);
        g.enableScissor(0, listTop, width, listBottom);
        int y = listTop - scroll;
        for (Line line : lines) {
            if (line.bold) {
                g.drawCenteredString(font, line.text, width / 2, y, line.color);
            } else if (!line.text.isEmpty()) {
                g.drawString(font, line.text, line.x, y, line.color);
            }
            y += 13;
        }
        g.disableScissor();

        if (maxScroll > 0) {
            int trackH = listBottom - listTop;
            int thumbH = Math.max(20, (int) (trackH * (trackH / (float) (trackH + maxScroll))));
            int thumbY = listTop + (int) ((trackH - thumbH) * (scroll / (float) maxScroll));
            g.fill(width - 4, listTop, width - 2, listBottom, 0x22FFFFFF);
            g.fill(width - 4, thumbY, width - 2, thumbY + thumbH, 0x88FFFFFF);
        }

        super.render(g, mouseX, mouseY, delta);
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

    private String formatTime(long ms) {
        if (ms < 0) return "—";
        long total = ms / 1000;
        return String.format("%dм %02dс", total / 60, total % 60);
    }
}
