package net.alan.gui.screenshot;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Puts a PNG on the system clipboard. Minecraft's clipboard only handles text, so this uses the
 * platform's own tools: wl-copy or xclip on Linux, PowerShell on Windows, osascript on macOS.
 */
public final class ImageClipboard {
    private static final Logger LOGGER = LoggerFactory.getLogger(ImageClipboard.class);

    private ImageClipboard() {}

    /** Copies the image in the background; completes with true on success. */
    public static CompletableFuture<Boolean> copy(Path png) {
        return CompletableFuture.supplyAsync(() -> {
            String path = png.toAbsolutePath().toString();
            String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            try {
                if (os.contains("win")) {
                    String ps = "Add-Type -AssemblyName System.Windows.Forms; Add-Type -AssemblyName System.Drawing; "
                            + "[System.Windows.Forms.Clipboard]::SetImage([System.Drawing.Image]::FromFile('" + path.replace("'", "''") + "'))";
                    return run(List.of("powershell", "-NoProfile", "-STA", "-Command", ps), null);
                }
                if (os.contains("mac")) {
                    String script = "set the clipboard to (read (POSIX file \"" + path.replace("\"", "\\\"") + "\") as «class PNGf»)";
                    return run(List.of("osascript", "-e", script), null);
                }
                // Linux / BSD: Wayland first, then X11
                if (System.getenv("WAYLAND_DISPLAY") != null && run(List.of("wl-copy", "--type", "image/png"), png.toFile())) return true;
                return run(List.of("xclip", "-selection", "clipboard", "-t", "image/png", "-i", path), null);
            } catch (Exception e) {
                LOGGER.warn("Copying {} to the clipboard failed", png, e);
                return false;
            }
        });
    }

    private static boolean run(List<String> command, File stdin) {
        try {
            ProcessBuilder pb = new ProcessBuilder(command).redirectErrorStream(true);
            if (stdin != null) pb.redirectInput(stdin);
            pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
            Process p = pb.start();
            // wl-copy and xclip keep running to serve the clipboard; a running process means success
            if (!p.waitFor(3, TimeUnit.SECONDS)) return true;
            return p.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }
}
