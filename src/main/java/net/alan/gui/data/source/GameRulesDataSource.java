package net.alan.gui.data.source;

import net.alan.gui.data.DynamicListData;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.*;

public class GameRulesDataSource {
    public static List<DynamicListData> load() {
        GameRules rules = GameRulesBridge.getCurrentRules();
        List<DynamicListData> list = new ArrayList<>();

        rules.visitGameRuleTypes(new GameRuleTypeVisitor() {
            @Override
            public void visitBoolean(GameRule<Boolean> rule) {
                String ruleId = rule.id();
                String displayName = I18n.get(rule.getDescriptionId());
                boolean currentValue = rules.get(rule);
                String valueDisplay = currentValue ? I18n.get("options.on") : I18n.get("options.off");

                DynamicListData data = new DynamicListData.Builder(ruleId, displayName)
                        .description(valueDisplay)
                        .actionType("cycle_rule_value")
                        .joinable(true)
                        .build();
                list.add(data);
            }

            @Override
            public void visitInteger(GameRule<Integer> rule) {
                String ruleId = rule.id();
                String displayName = I18n.get(rule.getDescriptionId());
                int currentValue = rules.get(rule);

                DynamicListData data = new DynamicListData.Builder(ruleId, displayName)
                        .description(String.valueOf(currentValue))
                        .actionType("cycle_rule_value")
                        .joinable(true)
                        .build();
                list.add(data);
            }
        });

        return list;
    }
}
