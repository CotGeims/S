package com.example.vpbkills;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Показывает уровень и счётчик убийств в подсказке оружия. */
public class VpbKillUpgradeClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ItemTooltipCallback.EVENT.register((stack, context, lines) -> {
            if (!KillUpgrades.isGun(stack)) return;

            KillUpgradeConfig cfg = KillUpgradeConfig.get();
            int kills = KillUpgrades.getKills(stack);
            int level = KillUpgrades.getLevel(kills);
            String id = Registries.ITEM.getId(stack.getItem()).toString();

            lines.add(Text.translatable("tooltip.vpbkills.level", level, cfg.maxLevel).formatted(Formatting.GOLD));
            lines.add(Text.translatable("tooltip.vpbkills.kills", kills).formatted(Formatting.GRAY));
            if (level > 1) {
                int percent = (int) Math.round((KillUpgrades.damageMultiplier(stack) - 1.0) * 100);
                lines.add(Text.translatable("tooltip.vpbkills.bonus", percent).formatted(Formatting.GREEN));
            }
            for (KillUpgradeConfig.Evolution evo : cfg.evolutions) {
                if (id.equals(evo.from)) {
                    lines.add(Text.translatable("tooltip.vpbkills.evolves", evo.kills, evo.to)
                            .formatted(Formatting.DARK_PURPLE));
                    break;
                }
            }
        });
    }
}
