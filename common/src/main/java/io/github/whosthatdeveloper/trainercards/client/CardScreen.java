package io.github.whosthatdeveloper.trainercards.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.whosthatdeveloper.trainercards.TrainerCards;
import io.github.whosthatdeveloper.trainercards.card.Layout;
import io.github.whosthatdeveloper.trainercards.card.Theme;
import io.github.whosthatdeveloper.trainercards.config.ClientConfig;
import io.github.whosthatdeveloper.trainercards.platform.CardInfo;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.stats.Stats;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Shows a card and lets the player change its theme, layout and stats before saving it. The models are drawn once,
 * on the render thread; changing a setting only repaints the card, in the background.
 */
public class CardScreen extends Screen {

    private static final ResourceLocation PREVIEW = TrainerCards.id("dynamic/card_preview");
    /** Wait this many ticks for the server's playtime before drawing without it. */
    private static final int STATS_WAIT = 30;

    private CardInfo info;
    private final boolean own;
    private final boolean autoSave;
    private final LinkedHashMap<String, Theme> themes;
    private final List<String> themeIds;
    private int themeIndex;
    private Layout layout;
    private boolean showStats;

    @Nullable
    private CardRenderer.Pictures pictures;
    private int frames;
    private int ticks;
    private boolean statsArrived;
    private boolean dirty = true;
    @Nullable
    private CompletableFuture<?> job;
    @Nullable
    private BufferedImage image;
    @Nullable
    private DynamicTexture texture;
    private int texW;
    private int texH;
    private boolean saved;

    private Button themeButton;
    private Button layoutButton;
    private Button statsButton;
    private Button saveButton;

    public CardScreen(CardInfo info, boolean own, boolean autoSave) {
        super(Component.translatable("trainercards.screen.title", info.name()));
        this.info = info;
        this.own = own;
        this.autoSave = autoSave;
        this.themes = Themes.load();
        this.themeIds = new ArrayList<>(themes.keySet());
        this.themeIndex = Math.max(0, themeIds.indexOf(TrainerCardsClient.theme(themes)));
        this.layout = ClientConfig.LAYOUT.get();
        this.showStats = !own || ClientConfig.SHOW_STATS.get();
        this.statsArrived = !own;
        if (own && Minecraft.getInstance().getConnection() != null) {
            Minecraft.getInstance().getConnection().send(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.REQUEST_STATS));
        }
    }

    @Override
    protected void init() {
        int bw = 98, gap = 4, total = 22 + bw + 22 + bw + bw + bw + 70 + gap * 6;
        int x = (width - total) / 2, y = height - 28;
        boolean locked = TrainerCardsClient.themeLocked(themes);
        Button prev = addRenderableWidget(Button.builder(Component.literal("<"), b -> cycleTheme(-1)).bounds(x, y, 22, 20).build());
        x += 22 + gap;
        themeButton = addRenderableWidget(Button.builder(themeLabel(), b -> cycleTheme(1)).bounds(x, y, bw, 20).build());
        x += bw + gap;
        Button next = addRenderableWidget(Button.builder(Component.literal(">"), b -> cycleTheme(1)).bounds(x, y, 22, 20).build());
        x += 22 + gap;
        if (locked || themeIds.size() < 2) {
            prev.active = themeButton.active = next.active = false;
            if (locked) {
                themeButton.setTooltip(Tooltip.create(Component.translatable("trainercards.screen.theme_locked")));
            }
        }
        layoutButton = addRenderableWidget(Button.builder(layoutLabel(), b -> {
            layout = layout.next();
            ClientConfig.LAYOUT.set(layout);
            ClientConfig.SPEC.save();
            b.setMessage(layoutLabel());
            dirty = true;
        }).bounds(x, y, bw, 20).build());
        x += bw + gap;
        statsButton = addRenderableWidget(Button.builder(statsLabel(), b -> {
            showStats = !showStats;
            if (own) {
                ClientConfig.SHOW_STATS.set(showStats);
                ClientConfig.SPEC.save();
            }
            b.setMessage(statsLabel());
            dirty = true;
        }).bounds(x, y, bw, 20).build());
        statsButton.active = own || !info.statsHidden();
        x += bw + gap;
        saveButton = addRenderableWidget(Button.builder(Component.translatable("trainercards.screen.save"), b -> save())
                .bounds(x, y, bw, 20).tooltip(Tooltip.create(Component.translatable("trainercards.screen.save_hint"))).build());
        x += bw + gap;
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(x, y, 70, 20).build());
    }

    private Component themeLabel() {
        Theme t = themeIds.isEmpty() ? null : themes.get(themeIds.get(themeIndex));
        return Component.literal(t == null ? "-" : t.name);
    }

    private Component layoutLabel() {
        return Component.translatable("trainercards.screen.layout." + layout.id());
    }

    private Component statsLabel() {
        return Component.translatable(showStats ? "trainercards.screen.stats_on" : "trainercards.screen.stats_off");
    }

    private void cycleTheme(int dir) {
        if (themeIds.isEmpty()) {
            return;
        }
        themeIndex = Math.floorMod(themeIndex + dir, themeIds.size());
        ClientConfig.THEME.set(themeIds.get(themeIndex));
        ClientConfig.SPEC.save();
        themeButton.setMessage(themeLabel());
        dirty = true;
    }

    @Override
    public void tick() {
        ticks++;
        // Only the stats screen hears when the server's stats arrive, so watch the playtime change instead.
        if (statsArrived || Minecraft.getInstance().player == null) {
            return;
        }
        long play = Minecraft.getInstance().player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME));
        if (play <= 0 || play == info.playTicks()) {
            return;
        }
        info = new CardInfo(info.name(), info.uuid(), info.party(), info.caught(), info.seen(), play, info.statsHidden(), info.platform());
        statsArrived = true;
        dirty = true;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        frames++;
        // Draw the models on the third frame: by then the screen is up and the models' resources are bound.
        if (pictures == null && frames >= 3) {
            pictures = CardRenderer.capture(info);
        }
        if (pictures != null && dirty && job == null && (statsArrived || info.playTicks() > 0 || ticks >= STATS_WAIT)) {
            repaint();
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 8, 0xFFFFFF);

        int maxW = width - 40, maxH = height - 28 - 26;
        if (texture != null) {
            float s = Math.min(maxW / (float) texW, maxH / (float) texH);
            int w = Math.round(texW * s), h = Math.round(texH * s);
            int x = (width - w) / 2, y = 22 + (maxH - h) / 2;
            graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0x60FFFFFF);
            graphics.blit(PREVIEW, x, y, w, h, 0, 0, texW, texH, texW, texH);
        }
        if (texture == null || job != null) {
            Component msg = Component.translatable("trainercards.screen.drawing");
            graphics.drawCenteredString(font, msg, width / 2, height / 2, 0xC0C0C0);
        }
        saveButton.active = image != null && job == null && !dirty;
    }

    private void repaint() {
        dirty = false;
        String themeId = themeIds.isEmpty() ? Themes.DEFAULT : themeIds.get(themeIndex);
        Theme theme = themes.get(themeId);
        if (theme == null) {
            return;
        }
        CardInfo snapshot = info;
        CardRenderer.Pictures pics = pictures;
        Layout l = layout;
        boolean stats = showStats;
        String watermark = TrainerCardsClient.watermark();
        job = CompletableFuture.supplyAsync(() -> CardRenderer.paint(snapshot, pics, theme, l, stats, watermark), Util.backgroundExecutor())
                .whenComplete((img, err) -> Minecraft.getInstance().execute(() -> {
                    job = null;
                    if (err != null) {
                        TrainerCards.LOGGER.error("Could not draw the card", err);
                        return;
                    }
                    upload(img);
                    if (autoSave && !saved && !dirty) {
                        save();
                        onClose();
                    }
                }));
    }

    private void upload(BufferedImage img) {
        image = img;
        NativeImage ni = new NativeImage(NativeImage.Format.RGBA, img.getWidth(), img.getHeight(), false);
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int argb = img.getRGB(x, y);
                int abgr = (argb & 0xFF00FF00) | ((argb >> 16) & 0xFF) | ((argb & 0xFF) << 16);
                ni.setPixelRGBA(x, y, abgr);
            }
        }
        if (texture != null) {
            texture.close();
        }
        texture = new DynamicTexture(ni);
        texture.setFilter(true, false);
        Minecraft.getInstance().getTextureManager().register(PREVIEW, texture);
        texW = img.getWidth();
        texH = img.getHeight();
    }

    private void save() {
        if (image != null) {
            saved = true;
            CardExporter.save(image, info.name());
        }
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_LEFT) {
            cycleTheme(-1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_RIGHT) {
            cycleTheme(1);
            return true;
        }
        if ((key == GLFW.GLFW_KEY_S || key == GLFW.GLFW_KEY_ENTER) && saveButton.active) {
            save();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void removed() {
        if (texture != null) {
            Minecraft.getInstance().getTextureManager().release(PREVIEW);
            texture = null;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
