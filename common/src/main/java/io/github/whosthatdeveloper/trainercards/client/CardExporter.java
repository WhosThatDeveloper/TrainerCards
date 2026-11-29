package io.github.whosthatdeveloper.trainercards.client;

import io.github.whosthatdeveloper.trainercards.TrainerCards;
import io.github.whosthatdeveloper.trainercards.config.ClientConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Saves a card to {@code screenshots/trainer-cards/}, posts a clickable link in chat like a vanilla screenshot, and
 * copies the picture to the clipboard using the system's own tool (PowerShell, osascript, wl-copy or xclip).
 */
public final class CardExporter {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH.mm.ss");

    private CardExporter() {
    }

    public static File folder() {
        return new File(new File(Minecraft.getInstance().gameDirectory, "screenshots"), "trainer-cards");
    }

    /** Writes the card in the background, then reports in chat. */
    public static void save(BufferedImage card, String trainer) {
        String safeName = trainer.replaceAll("[^A-Za-z0-9_.-]", "_");
        Util.ioPool().execute(() -> {
            File dir = folder();
            File file = new File(dir, safeName + "_" + LocalDateTime.now().format(STAMP) + ".png");
            try {
                dir.mkdirs();
                for (int i = 1; file.exists(); i++) {
                    file = new File(dir, safeName + "_" + LocalDateTime.now().format(STAMP) + "_" + i + ".png");
                }
                ImageIO.write(card, "png", file);
            } catch (IOException e) {
                TrainerCards.LOGGER.error("Could not save a trainer card", e);
                chat(Component.translatable("trainercards.save.failed", e.getMessage()).withStyle(ChatFormatting.RED));
                return;
            }
            boolean copied = ClientConfig.COPY_TO_CLIPBOARD.get() && copy(file);
            File saved = file;
            MutableComponent link = Component.literal(saved.getName()).withStyle(ChatFormatting.UNDERLINE)
                    .withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, saved.getAbsolutePath()))
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("trainercards.save.open"))));
            MutableComponent folder = Component.translatable("trainercards.save.folder").withStyle(ChatFormatting.UNDERLINE)
                    .withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, saved.getParentFile().getAbsolutePath())));
            MutableComponent msg = Component.translatable("trainercards.save.done", link, folder);
            if (copied) {
                msg.append(" ").append(Component.translatable("trainercards.save.copied").withStyle(ChatFormatting.GREEN));
            }
            chat(msg);
        });
    }

    private static void chat(Component message) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> mc.gui.getChat().addMessage(message));
    }

    /** Copies a PNG to the clipboard with the system's own tool. Returns false if there is none or it failed. */
    static boolean copy(File png) {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String path = png.getAbsolutePath();
        ProcessBuilder pb;
        if (os.contains("win")) {
            String p = path.replace("'", "''");
            pb = new ProcessBuilder("powershell", "-NoProfile", "-NonInteractive", "-STA", "-Command",
                    "Add-Type -AssemblyName System.Windows.Forms; Add-Type -AssemblyName System.Drawing; "
                            + "$i = [System.Drawing.Image]::FromFile('" + p + "'); [System.Windows.Forms.Clipboard]::SetImage($i); $i.Dispose()");
        } else if (os.contains("mac")) {
            String p = path.replace("\\", "\\\\").replace("\"", "\\\"");
            pb = new ProcessBuilder("osascript", "-e", "set the clipboard to (read (POSIX file \"" + p + "\") as «class PNGf»)");
        } else if (System.getenv("WAYLAND_DISPLAY") != null) {
            pb = new ProcessBuilder("wl-copy", "--type", "image/png");
            pb.redirectInput(png);
        } else {
            pb = new ProcessBuilder(List.of("xclip", "-selection", "clipboard", "-t", "image/png", "-i", path));
        }
        try {
            pb.redirectErrorStream(true);
            pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
            Process process = pb.start();
            if (!process.waitFor(10, TimeUnit.SECONDS)) {
                // xclip and wl-copy can stay running to serve the clipboard; that's fine.
                return !os.contains("win") && !os.contains("mac");
            }
            return process.exitValue() == 0;
        } catch (IOException e) {
            TrainerCards.LOGGER.info("No clipboard tool for images on this system: {}", e.getMessage());
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
