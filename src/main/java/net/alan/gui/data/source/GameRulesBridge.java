package net.alan.gui.data.source;

import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;

public class GameRulesBridge {
    private static GameRules currentRules = createDefault();
    // Rules chosen in the create-world UI, applied once the integrated server has started
    private static GameRules pendingRules;

    private static GameRules createDefault() {
        return new GameRules(FeatureFlags.DEFAULT_FLAGS);
    }

    public static GameRules getCurrentRules() {
        return currentRules;
    }

    public static void setCurrentRules(GameRules rules) {
        currentRules = rules.copy(FeatureFlags.DEFAULT_FLAGS);
    }

    public static void reset() {
        currentRules = createDefault();
    }

    public static GameRule<?> getRule(String ruleId) {
        return currentRules.availableRules()
                .filter(rule -> rule.id().equals(ruleId))
                .findFirst()
                .orElse(null);
    }

    public static void setPendingRules(GameRules rules) {
        pendingRules = rules != null ? rules.copy(FeatureFlags.DEFAULT_FLAGS) : null;
    }

    public static GameRules takePendingRules() {
        GameRules rules = pendingRules;
        pendingRules = null;
        return rules;
    }
}
