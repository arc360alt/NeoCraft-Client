package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.ChoiceSetting;
import net.alan.gui.hud.setting.ColorSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

/**
 * Chat tweaks: timestamps, "x3" instead of repeated lines, keeping chat between worlds and servers,
 * and highlighting (with an optional ping) messages that mention your name.
 * The hooks live in ChatComponentMixin and HudMixin.
 */
public class ChatModule extends HudModule {
    private final BooleanSetting timestamps = add(new BooleanSetting("timestamps", "sirius_ui.setting.chat_timestamps", true));
    private final ChoiceSetting timeFormat = add(new ChoiceSetting("time_format", "sirius_ui.setting.chat_time_format", "24h", "24h", "24h_seconds", "12h"));
    private final ColorSetting timeColor = add(new ColorSetting("time_color", "sirius_ui.setting.chat_time_color", 0xFF8A93A3));
    public final BooleanSetting stack = add(new BooleanSetting("stack", "sirius_ui.setting.chat_stack", true));
    public final BooleanSetting keepHistory = add(new BooleanSetting("keep_history", "sirius_ui.setting.chat_keep_history", true));
    private final BooleanSetting highlight = add(new BooleanSetting("highlight", "sirius_ui.setting.chat_highlight", true));
    private final ColorSetting highlightColor = add(new ColorSetting("highlight_color", "sirius_ui.setting.chat_highlight_color", 0xFFFFD84C));
    private final BooleanSetting ping = add(new BooleanSetting("ping", "sirius_ui.setting.chat_ping", true));

    private static final DateTimeFormatter H24 = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT);
    private static final DateTimeFormatter H24S = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ROOT);
    private static final DateTimeFormatter H12 = DateTimeFormatter.ofPattern("h:mm a", Locale.ROOT);

    public ChatModule() {
        super("chat", Category.UTILITY, true);
    }

    @Override public boolean hasHud() { return false; }

    /** Adds the timestamp and name highlight to an incoming line. {@code repeat} > 1 appends " (xN)". */
    public Component decorate(Component message, int repeat) {
        Component body = highlight.get() ? highlightName(message) : message;
        MutableComponent out = Component.empty();
        if (timestamps.get()) {
            DateTimeFormatter f = timeFormat.is("12h") ? H12 : timeFormat.is("24h_seconds") ? H24S : H24;
            out.append(Component.literal("[" + LocalTime.now().format(f) + "] ").withStyle(s -> s.withColor(timeColor.get() & 0xFFFFFF)));
        }
        out.append(body);
        if (repeat > 1) {
            out.append(Component.literal(" (x" + repeat + ")").withStyle(s -> s.withColor(0x8A93A3)));
        }
        return out;
    }

    /** Re-colours every mention of the player's name; plays a ping when there is one. */
    private Component highlightName(Component message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return message;
        String name = mc.player.getGameProfile().name();
        if (name == null || name.isEmpty()) return message;
        String raw = message.getString();
        // Your own chat lines start with "<Name>": nothing to highlight there
        if (raw.startsWith("<" + name + ">")) return message;
        String lowerName = name.toLowerCase(Locale.ROOT);
        if (!raw.toLowerCase(Locale.ROOT).contains(lowerName)) return message;

        int color = highlightColor.get() & 0xFFFFFF;
        MutableComponent out = Component.empty();
        boolean[] found = {false};
        message./*? if >=26.4 {*//*visitUnbounded*//*?} else {*/visit/*?}*/((Style style, String text) -> {
            String lower = text.toLowerCase(Locale.ROOT);
            int from = 0;
            int at;
            while ((at = lower.indexOf(lowerName, from)) >= 0) {
                if (at > from) out.append(Component.literal(text.substring(from, at)).withStyle(style));
                out.append(Component.literal(text.substring(at, at + name.length())).withStyle(style.withColor(color).withBold(true)));
                from = at + name.length();
                found[0] = true;
            }
            if (from < text.length()) out.append(Component.literal(text.substring(from)).withStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        if (!found[0]) return message;
        if (ping.get()) {
            mc.getSoundManager().play(net.alan.gui.util.McCompat.uiSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.4F));
        }
        return out;
    }
}
