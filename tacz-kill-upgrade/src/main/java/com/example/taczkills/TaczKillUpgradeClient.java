package com.example.taczkills;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Полоса уровня на экране и строки в подсказке оружия. */
public class TaczKillUpgradeClient implements ClientModInitializer {
    private static final int BAR_WIDTH = 100;
    private static final int BAR_HEIGHT = 6;

    @Override
    public void onInitializeClient() {
        HudRenderCallback.EVENT.register(TaczKillUpgradeClient::renderHud);

        ItemTooltipCallback.EVENT.register((stack, context, lines) -> {
            if (!KillUpgrades.isGun(stack)) return;
            KillUpgrades.Progress p = KillUpgrades.Progress.client(stack);

            lines.add(Text.translatable("tooltip.taczkills.level", p.level(), p.maxLevel()).formatted(Formatting.GOLD));
            lines.add(Text.translatable("tooltip.taczkills.kills", p.kills()).formatted(Formatting.GRAY));
            if (p.level() > 1) {
                double bonus = KillUpgradeConfig.get().damageBonusPerLevel * (p.level() - 1);
                lines.add(Text.translatable("tooltip.taczkills.bonus", Math.round(bonus * 100))
                        .formatted(Formatting.GREEN));
            }
            if (p.evolveRemaining() >= 0) {
                lines.add(Text.translatable("tooltip.taczkills.evolves", p.toEvolve(), p.evolveTo())
                        .formatted(Formatting.DARK_PURPLE));
            }
        });
    }

    private static void renderHud(DrawContext ctx, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        KillUpgradeConfig cfg = KillUpgradeConfig.get();
        if (!cfg.showHud || mc.player == null || mc.options.hudHidden) return;

        ItemStack stack = mc.player.getMainHandStack();
        if (!KillUpgrades.isGun(stack)) return;

        KillUpgrades.Progress p = KillUpgrades.Progress.client(stack);
        TextRenderer tr = mc.textRenderer;
        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();

        Text line = p.isMax()
                ? Text.translatable("hud.taczkills.level_max", p.level(), p.maxLevel())
                : Text.translatable("hud.taczkills.level_next", p.level(), p.maxLevel(), p.remaining());
        Text evolveLine = p.evolveRemaining() >= 0
                ? Text.translatable("hud.taczkills.evolve", p.evolveRemaining())
                : null;

        int blockW = Math.max(BAR_WIDTH, tr.getWidth(line));
        if (evolveLine != null) blockW = Math.max(blockW, tr.getWidth(evolveLine));

        int x;
        switch (cfg.hudAnchor) {
            case "BOTTOM_LEFT" -> x = 6;
            case "BOTTOM_RIGHT" -> x = w - blockW - 6;
            case "BOTTOM_CENTER" -> x = (w - blockW) / 2;
            default -> x = w / 2 + 120; // справа от хотбара
        }
        x = Math.max(2, Math.min(x, w - blockW - 4)) + cfg.hudOffsetX;
        int y = h - 12 + cfg.hudOffsetY;

        // Рамка и фон полосы, затем заполнение прогрессом внутри текущего уровня
        ctx.fill(x - 1, y - 1, x + BAR_WIDTH + 1, y + BAR_HEIGHT + 1, 0xFF000000);
        ctx.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, 0xFF3A3A3A);
        int filled = Math.round(BAR_WIDTH * p.fraction());
        ctx.fill(x, y, x + filled, y + BAR_HEIGHT, p.isMax() ? 0xFF55FF55 : 0xFFFFAA00);

        int textY = y - 11;
        ctx.drawTextWithShadow(tr, line, x, textY, 0xFFFFFF);
        if (evolveLine != null) {
            ctx.drawTextWithShadow(tr, evolveLine, x, textY - 10, 0xFFAA00FF);
        }
    }
}
