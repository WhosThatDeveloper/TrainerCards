package io.github.whosthatdeveloper.trainercards.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import io.github.whosthatdeveloper.trainercards.TrainerCards;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/**
 * Draws into an offscreen, transparent framebuffer and reads it back as a picture. This is how the card gets each
 * Pokémon's 3D model, drawn by that mod's own renderer, as well as the trainer's face and the ball icons.
 * Render thread only.
 */
public final class Offscreen {

    private Offscreen() {
    }

    /** Draws with {@code draw} into a {@code size}×{@code size} GUI-space canvas and returns the result. */
    public static BufferedImage capture(int size, Consumer<GuiGraphics> draw) {
        RenderSystem.assertOnRenderThread();
        Minecraft mc = Minecraft.getInstance();
        TextureTarget target = new TextureTarget(size, size, true, Minecraft.ON_OSX);
        Matrix4f oldProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting oldSorting = RenderSystem.getVertexSorting();
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        try {
            target.setClearColor(0, 0, 0, 0);
            target.clear(Minecraft.ON_OSX);
            target.bindWrite(true);
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0, size, size, 0, 1000, 21000), VertexSorting.ORTHOGRAPHIC_Z);
            modelView.pushMatrix();
            modelView.translation(0, 0, -11000);
            RenderSystem.applyModelViewMatrix();
            GuiGraphics graphics = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
            draw.accept(graphics);
            graphics.flush();
            return read(target);
        } finally {
            modelView.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(oldProjection, oldSorting);
            target.destroyBuffers();
            mc.getMainRenderTarget().bindWrite(true);
        }
    }

    private static BufferedImage read(RenderTarget target) {
        int w = target.width, h = target.height;
        try (NativeImage image = new NativeImage(w, h, false)) {
            RenderSystem.bindTexture(target.getColorTextureId());
            image.downloadTexture(0, false);
            image.flipY();
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    out.setRGB(x, y, abgrToArgb(image.getPixelRGBA(x, y)));
                }
            }
            return out;
        }
    }

    static int abgrToArgb(int abgr) {
        int a = abgr >>> 24, b = (abgr >> 16) & 255, g = (abgr >> 8) & 255, r = abgr & 255;
        if (a > 0 && a < 255) {
            // Translucent pixels come back premultiplied by the blend; undo it so edges don't go dark.
            r = Math.min(255, r * 255 / a);
            g = Math.min(255, g * 255 / a);
            b = Math.min(255, b * 255 / a);
        }
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /**
     * Captures a Pokémon's model, framed to fill most of the picture: draws it once small to find its outline, then
     * again scaled and moved so the outline fills the frame. Returns null if nothing was drawn.
     */
    @Nullable
    public static BufferedImage model(ClientPlatform.Model model, int size) {
        float guess = size * 0.3f;
        float ax = size / 2f, ay = size * 0.62f;
        int[] box = null;
        BufferedImage img = null;
        for (int attempt = 0; attempt < 3; attempt++) {
            float s = guess, x = ax, y = ay;
            img = capture(size, g -> model.draw(g, x, y, s));
            box = bounds(img);
            if (box == null) {
                // Nothing visible: maybe drawn off the canvas. Try the middle, smaller.
                guess *= 0.5f;
                ay = size / 2f;
                continue;
            }
            if (touchesEdge(box, size)) {
                guess *= 0.45f;
                continue;
            }
            break;
        }
        if (box == null) {
            return null;
        }
        // Second pass: scale so the larger side is 88% of the frame, centred.
        float bw = box[2] - box[0], bh = box[3] - box[1];
        float k = size * 0.88f / Math.max(bw, bh);
        float cx = (box[0] + box[2]) / 2f, cy = (box[1] + box[3]) / 2f;
        float nx = size / 2f - (cx - ax) * k, ny = size / 2f - (cy - ay) * k;
        float ns = guess * k;
        BufferedImage framed = capture(size, g -> model.draw(g, nx, ny, ns));
        int[] fbox = bounds(framed);
        if (fbox == null) {
            TrainerCards.LOGGER.debug("Second pass drew nothing; keeping the first");
            return half(crop(img, box));
        }
        return half(crop(framed, fbox));
    }

    /** The bounding box {minX, minY, maxX, maxY} (max exclusive) of non-transparent pixels, or null if none. */
    @Nullable
    static int[] bounds(BufferedImage img) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = -1, maxY = -1;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if ((img.getRGB(x, y) >>> 24) > 8) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        return maxX < 0 ? null : new int[]{minX, minY, maxX + 1, maxY + 1};
    }

    private static boolean touchesEdge(int[] box, int size) {
        return box[0] <= 1 || box[1] <= 1 || box[2] >= size - 1 || box[3] >= size - 1;
    }

    /** Halves a picture by averaging each 2×2 block: the models are drawn at twice the size for smooth edges. */
    static BufferedImage half(BufferedImage img) {
        int w = Math.max(1, img.getWidth() / 2), h = Math.max(1, img.getHeight() / 2);
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int a = 0, r = 0, g = 0, b = 0;
                for (int dy = 0; dy < 2; dy++) {
                    for (int dx = 0; dx < 2; dx++) {
                        int p = img.getRGB(Math.min(img.getWidth() - 1, x * 2 + dx), Math.min(img.getHeight() - 1, y * 2 + dy));
                        int pa = p >>> 24;
                        a += pa;
                        // Weight by alpha, so transparent pixels don't darken the edges.
                        r += ((p >> 16) & 255) * pa;
                        g += ((p >> 8) & 255) * pa;
                        b += (p & 255) * pa;
                    }
                }
                int oa = a / 4;
                int c = a == 0 ? 0 : (oa << 24) | ((r / a) << 16) | ((g / a) << 8) | (b / a);
                out.setRGB(x, y, c);
            }
        }
        return out;
    }

    static BufferedImage crop(BufferedImage img, int[] box) {
        return img.getSubimage(box[0], box[1], box[2] - box[0], box[3] - box[1]);
    }
}
