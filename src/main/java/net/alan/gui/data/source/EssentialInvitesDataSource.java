package net.alan.gui.data.source;

import net.alan.gui.compat.EssentialCompat;
import net.alan.gui.data.DynamicListData;
import net.alan.gui.screen.JsonScreen;
import net.alan.gui.util.McCompat;
import net.minecraft.client.resources.language.I18n;

import java.util.ArrayList;
import java.util.List;

/** Rows for the multiplayer screen's Friends tab: worlds and servers friends invited the player to through Essential. */
public class EssentialInvitesDataSource {
    private static final int POLL_INTERVAL_TICKS = 20;

    private static Runnable changeListener;
    private static int lastHash;
    private static int lastCount;
    private static int ticks;

    public static List<DynamicListData> load() {
        List<DynamicListData> list = new ArrayList<>();
        List<EssentialCompat.Invite> invites = EssentialCompat.invites();
        lastHash = invites.hashCode();
        lastCount = invites.size();
        for (EssentialCompat.Invite invite : invites) {
            String host = invite.hostName() != null ? invite.hostName() : I18n.get("sirius_ui.essential.loading_name");
            String name = invite.worldName() != null && !invite.worldName().isBlank()
                    ? invite.worldName() : I18n.get("sirius_ui.essential.world_of", host);
            String description = invite.essentialWorld()
                    ? I18n.get("sirius_ui.essential.world_invite", host)
                    : I18n.get("sirius_ui.essential.server_invite", host, invite.address());
            list.add(new DynamicListData.Builder(invite.address(), name)
                    .description(description)
                    .actionType("join_essential_world")
                    .joinable(true)
                    .canEdit(false)
                    .canDelete(false)
                    .canRecreate(false)
                    .build());
        }
        return list;
    }

    /** Rows in the last load, for layouts' empty-state text ({@code essential.invite_count}). */
    public static int count() {
        return lastCount;
    }

    /** The open Friends list registers here so it refreshes when an invite arrives, expires or a name resolves. */
    public static void setChangeListener(Runnable listener) {
        changeListener = listener;
        ticks = 0;
    }

    /** Called every client tick. */
    public static void tick() {
        if (changeListener == null || !EssentialCompat.isLoaded() || ++ticks < POLL_INTERVAL_TICKS) return;
        ticks = 0;
        // Drop the listener once its screen is gone so nothing polls Essential in-game
        if (!(McCompat.getScreen() instanceof JsonScreen)) {
            changeListener = null;
            return;
        }
        if (EssentialCompat.invitesHash() != lastHash) {
            changeListener.run();
        }
    }
}
