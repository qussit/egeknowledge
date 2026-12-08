package com.egeknowledge.screen;

import com.egeknowledge.data.Question;
import com.egeknowledge.networking.ClientNetworking;
import com.egeknowledge.networking.EgeNetworking;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The main task screen, styled after Minecraft. Shows the full condition,
 * answer fields, a live timer, the remaining attempts, and a result overlay
 * with the reward.
 */
public final class QuestionScreen extends Screen {

    private final EgeNetworking.QuestionDto dto;
    private final Question question;
    private final List<EditBox> fields = new ArrayList<>();
    private final long startMs = System.currentTimeMillis();

    private int attemptsLeft;
    private boolean resolved = false;
    private boolean awaiting = false;
    private boolean skipSent = false;
    private EgeNetworking.ResultDto result;
    private String wrongNotice;
    private int scroll = 0;
    private int maxScroll = 0;

    private List<String> textLines = new ArrayList<>();
    private List<String> codeLines = new ArrayList<>();
    private List<String> fileLines = new ArrayList<>();

    private ResourceLocation imageTexture;
    private int imageWidth;
    private int imageHeight;
    private int texWidth;
    private int texHeight;

    private Button checkButton;
    private Button skipButton;
    private Button sourceButton;
    private Button fileButton;
    private Button doneButton;

    // layout
    private int bodyTop, bodyBottom, bodyLeft, bodyRight;

    public QuestionScreen(EgeNetworking.QuestionDto dto) {
        super(Component.literal("Задание ЕГЭ"));
        this.dto = dto;
        this.question = dto.question;
        this.attemptsLeft = dto.attempts;
    }

    public String getSessionId() {
        return question.getId();
    }

    @Override
    protected void init() {
        bodyLeft = 26;
        bodyRight = width - 26;
        bodyTop = 46;
        bodyBottom = height - 92;

        int textWidth = bodyRight - bodyLeft - 16;
        textLines = wrap(question.getText(), textWidth);
        codeLines = question.hasCode() ? wrap(question.getCode(), textWidth - 8) : new ArrayList<>();
        fileLines = question.hasFile() ? wrap("Файл: " + question.getFile()
                + (question.getFileDescription().isEmpty() ? "" : " — " + question.getFileDescription()), textWidth)
                : new ArrayList<>();

        loadImage(textWidth);

        // total scrollable content height
        int contentH = textLines.size() * 12;
        if (imageHeight > 0) contentH += imageHeight + 8;
        if (!codeLines.isEmpty()) contentH += 8 + codeLines.size() * 12;
        if (!fileLines.isEmpty()) contentH += 8 + fileLines.size() * 12;
        maxScroll = Math.max(0, contentH - (bodyBottom - bodyTop));

        // answer fields
        fields.clear();
        int count = question.getAnswerType() == com.egeknowledge.data.AnswerType.FIELDS ? question.getAnswerCount() : 1;
        int fieldW = Math.min(160, (bodyRight - bodyLeft - (count - 1) * 8) / count);
        int totalW = fieldW * count + 8 * (count - 1);
        int startX = (width - totalW) / 2;
        int fieldY = height - 76;
        for (int i = 0; i < count; i++) {
            EditBox box = new EditBox(font, startX + i * (fieldW + 8), fieldY, fieldW, 20,
                    Component.literal("Ответ " + (count > 1 ? (i + 1) : "")));
            box.setMaxLength(256);
            addRenderableWidget(box);
            fields.add(box);
        }
        if (!fields.isEmpty()) setFocused(fields.get(0));

        int bw = 90;
        int gap = 6;
        int totalBtn = bw * 4 + gap * 3;
        int bx = (width - totalBtn) / 2;
        int by = height - 44;
        checkButton = addRenderableWidget(Button.builder(Component.literal("Проверить"), b -> sendAnswer())
                .bounds(bx, by, bw, 20).build());
        skipButton = addRenderableWidget(Button.builder(Component.literal("Пропустить"), b -> sendSkip())
                .bounds(bx + bw + gap, by, bw, 20).build());
        sourceButton = addRenderableWidget(Button.builder(Component.literal("Источник"), b -> openSource())
                .bounds(bx + 2 * (bw + gap), by, bw, 20).build());
        if (question.getSourceUrl().isEmpty()) sourceButton.active = false;
        fileButton = addRenderableWidget(Button.builder(Component.literal("Файл"), b -> openFile())
                .bounds(bx + 3 * (bw + gap), by, bw, 20).build());
        fileButton.visible = question.hasFile() && question.hasFileUrl();

        doneButton = addRenderableWidget(Button.builder(Component.literal("Продолжить"), b -> onClose())
                .bounds((width - 150) / 2, height / 2 + 40, 150, 20).build());
        doneButton.visible = false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        renderBackground(g);

        // title & header
        g.drawCenteredString(font, "Задание ЕГЭ", width / 2, 12, 0xFFFFFF);
        String header = "№" + question.getNumber() + " · " + question.getTopic();
        g.drawCenteredString(font, header, width / 2, 26, 0xAAAAAA);
        g.drawCenteredString(font, "Источник: " + (question.getSource().isEmpty() ? "—" : question.getSource()),
                width / 2, 36, 0x888888);

        // timer (top-right)
        long elapsed = System.currentTimeMillis() - startMs;
        g.drawString(font, "⏱ " + formatTime(elapsed), width - 80, 12, 0xFFE066);
        String attempts = attemptsLeft < 0 ? "∞" : String.valueOf(attemptsLeft);
        g.drawString(font, "Попытки: " + attempts, width - 80, 24, 0xFFFFFF);

        // body (scrollable)
        g.enableScissor(bodyLeft, bodyTop, bodyRight, bodyBottom);
        int y = bodyTop - scroll;
        int color = 0xE0E0E0;
        for (String line : textLines) {
            g.drawString(font, line, bodyLeft + 4, y, color);
            y += 12;
        }
        if (imageTexture != null && imageWidth > 0 && imageHeight > 0) {
            g.blit(imageTexture, bodyLeft + 4, y, imageWidth, imageHeight,
                    0.0f, 0.0f, texWidth, texHeight, texWidth, texHeight);
            y += imageHeight + 8;
        }
        if (!codeLines.isEmpty()) {
            y += 4;
            for (String line : codeLines) {
                g.drawString(font, line, bodyLeft + 12, y, 0x7FDB7F);
                y += 12;
            }
            y += 4;
        }
        if (!fileLines.isEmpty()) {
            y += 4;
            for (String line : fileLines) {
                g.drawString(font, line, bodyLeft + 4, y, 0xFFD36E);
                y += 12;
            }
        }
        g.disableScissor();

        // scrollbar hint
        if (maxScroll > 0) {
            int trackH = bodyBottom - bodyTop;
            int thumbH = Math.max(20, (int) (trackH * (trackH / (float) (trackH + maxScroll))));
            int thumbY = bodyTop + (int) ((trackH - thumbH) * (scroll / (float) maxScroll));
            g.fill(bodyRight - 4, bodyTop, bodyRight - 2, bodyBottom, 0x22FFFFFF);
            g.fill(bodyRight - 4, thumbY, bodyRight - 2, thumbY + thumbH, 0x88FFFFFF);
        }

        // wrong notice (transient)
        if (wrongNotice != null) {
            g.drawCenteredString(font, wrongNotice, width / 2, bodyBottom + 8, 0xFF5555);
        }

        // result overlay (fill + text, drawn before widgets so the button stays on top)
        if (resolved && result != null) {
            renderResultOverlay(g);
        }

        super.render(g, mouseX, mouseY, delta);
    }

    private void renderResultOverlay(GuiGraphics g) {
        int w = Math.min(width - 40, 320);
        int h = 150;
        int x = (width - w) / 2;
        int y = (height - h) / 2 - 20;
        g.fill(x, y, x + w, y + h, 0xE0000000);
        g.fill(x, y, x + w, y + 1, 0xFFFFFFFF);
        g.fill(x, y + h - 1, x + w, y + h, 0xFFFFFFFF);

        int ty = y + 12;
        if (result.correct) {
            g.drawCenteredString(font, "§aПравильно!", width / 2, ty, 0xFFFFFF);
            ty += 16;
            if (result.rewardLines != null && !result.rewardLines.isEmpty()) {
                for (String line : result.rewardLines) {
                    g.drawCenteredString(font, "+ " + line, width / 2, ty, 0xFFE066);
                    ty += 12;
                }
            }
        } else if (result.skipped) {
            g.drawCenteredString(font, "§7Задание пропущено", width / 2, ty, 0xFFFFFF);
            ty += 16;
        } else {
            g.drawCenteredString(font, "§cНеправильно", width / 2, ty, 0xFFFFFF);
            ty += 16;
            if (result.correctAnswer != null) {
                List<String> lines = wrap("Правильный ответ: " + result.correctAnswer, w - 16);
                for (String line : lines) {
                    g.drawCenteredString(font, line, width / 2, ty, 0x7FDB7F);
                    ty += 12;
                }
            }
        }
        String time = "Время: " + formatTime(elapsedMs());
        g.drawCenteredString(font, time, width / 2, y + h - 40, 0xAAAAAA);

        doneButton.visible = true;
        doneButton.active = true;
        checkButton.visible = false;
        skipButton.visible = false;
        sourceButton.visible = false;
        fileButton.visible = false;
        for (EditBox f : fields) f.visible = false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (mouseX >= bodyLeft && mouseX <= bodyRight && mouseY >= bodyTop && mouseY <= bodyBottom) {
            scroll = clamp(scroll - (int) (amount * 18));
        }
        return super.mouseScrolled(mouseX, mouseY, amount);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        super.onClose();
        if (!resolved) sendSkip();
        ClientNetworking.releaseQuestionScreen(this);
    }

    private long elapsedMs() {
        return System.currentTimeMillis() - startMs;
    }

    private void sendAnswer() {
        if (awaiting || resolved) return;
        awaiting = true;
        EgeNetworking.AnswerDto a = new EgeNetworking.AnswerDto();
        a.sessionId = question.getId();
        for (EditBox f : fields) a.answers.add(f.getValue());
        ClientPlayNetworking.send(EgeNetworking.ANSWER, PacketByteBufs.create().writeUtf(EgeNetworking.GSON.toJson(a)));
    }

    private void sendSkip() {
        if (resolved || skipSent) return;
        skipSent = true;
        EgeNetworking.SkipDto s = new EgeNetworking.SkipDto();
        s.sessionId = question.getId();
        ClientPlayNetworking.send(EgeNetworking.SKIP, PacketByteBufs.create().writeUtf(EgeNetworking.GSON.toJson(s)));
    }

    private void openSource() {
        if (question.getSourceUrl().isEmpty()) return;
        try {
            Util.getPlatform().openUri(question.getSourceUrl());
        } catch (Exception ignored) {
        }
    }

    private void openFile() {
        if (!question.hasFileUrl()) return;
        try {
            Util.getPlatform().openUri(question.getFileUrl());
        } catch (Exception ignored) {
        }
    }

    /** Called by the networking layer when the server replies. */
    public void onResult(EgeNetworking.ResultDto r) {
        this.result = r;
        if (r.resolved) {
            resolved = true;
            awaiting = false;
        } else {
            awaiting = false;
            attemptsLeft = r.attemptsLeft;
            wrongNotice = "Неправильно. Осталось попыток: " + (r.attemptsLeft < 0 ? "∞" : r.attemptsLeft);
            for (EditBox f : fields) f.setValue("");
        }
    }

    private int clamp(int v) {
        if (v < 0) return 0;
        if (v > maxScroll) return maxScroll;
        return v;
    }

    /** Loads the question's attached image (if any) and registers it for rendering. */
    private void loadImage(int maxWidth) {
        imageTexture = null;
        imageWidth = 0;
        imageHeight = 0;
        if (!question.hasImage()) return;
        ResourceLocation loc = new ResourceLocation("egeknowledge",
                "textures/gui/questions/" + question.getImage() + ".png");
        try {
            Optional<Resource> res = minecraft.getResourceManager().getResource(loc);
            if (res.isEmpty()) return;
            NativeImage img = NativeImage.read(res.get().open());
            int texW = img.getWidth();
            int texH = img.getHeight();
            texWidth = texW;
            texHeight = texH;
            imageWidth = Math.max(1, Math.min(maxWidth, texW));
            imageHeight = Math.max(1, (int) ((double) imageWidth * texH / texW));
            ResourceLocation texLoc = new ResourceLocation("egeknowledge", "question/" + question.getId());
            minecraft.getTextureManager().register(texLoc, new DynamicTexture(img));
            imageTexture = texLoc;
        } catch (Exception ignored) {
            imageTexture = null;
        }
    }

    private String formatTime(long ms) {
        long total = Math.max(0, ms) / 1000;
        long m = total / 60;
        long s = total % 60;
        return String.format("%02d:%02d", m, s);
    }

    private List<String> wrap(String text, int maxWidth) {
        List<String> out = new ArrayList<>();
        if (text == null) return out;
        for (String raw : text.split("\n", -1)) {
            String current = "";
            for (String word : raw.split(" ")) {
                // hard-break words longer than the line
                while (font.width(word) > maxWidth) {
                    int cut = 1;
                    while (cut < word.length() && font.width(word.substring(0, cut + 1)) <= maxWidth) cut++;
                    String piece = word.substring(0, cut);
                    if (!current.isEmpty()) {
                        out.add(current);
                        current = "";
                    }
                    out.add(piece);
                    word = word.substring(cut);
                }
                String test = current.isEmpty() ? word : current + " " + word;
                if (font.width(test) > maxWidth) {
                    out.add(current);
                    current = word;
                } else {
                    current = test;
                }
            }
            out.add(current);
        }
        return out;
    }
}
