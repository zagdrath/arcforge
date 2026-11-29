/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.client.screen.multiblock;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.zagdrath.arcforge.blockentity.multiblock.ArcforgeFurnaceArrayBlockEntity;
import net.zagdrath.arcforge.client.gui.ArcforgeGui;
import net.zagdrath.arcforge.client.gui.tab.EnergyTab;
import net.zagdrath.arcforge.client.screen.machine.MachineScreen;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.menu.multiblock.ArcforgeFurnaceArrayMenu;
import net.zagdrath.arcforge.registry.ModFluids;

// 220x230 (ArcforgeFurnaceArrayMenu; tools/arcforge_furnace_array_gui_gen.py draws the background): the FE gauge and the
// oxygen tank on the left, a screen with the status, the temperature and FE use over the temperature track (from 20 °C to
// maxHeat, a tick at each lane's minimum: white when the bath is hot enough for it, red while it's short) in the middle,
// the experience tank on the right; under them one row per lane: metal, two additives, its progress, result and slag, a
// lamp (running, waiting on heat, idle) and its progress, "Recycling" or "Idle"; the shared coke slot to their left.
// Holding Shift over the track explains it.
public class ArcforgeFurnaceArrayScreen extends MachineScreen<ArcforgeFurnaceArrayMenu> {
    private static final int ENERGY_X = 9, ENERGY_Y = 19, OXYGEN_X = 25, XP_X = 199, TANK_Y = 19, TANK_W = 12, TANK_H = 50;
    private static final int LED_X = 45, STATUS_X = 53, STATUS_Y = 22, STATUS_W = 138;
    private static final int TEXT_X = 45, VALUE_RIGHT = 191, TEMP_Y = 34, USAGE_Y = 45;
    private static final int TRACK_X = 42, TRACK_Y = 61, TRACK_W = 152, TRACK_H = 4;
    private static final int PROGRESS_X = 88, PROGRESS_W = 21, PROGRESS_H = 15, LANE_LED_X = 156, LANE_TEXT_RIGHT = 212;

    private final Identifier energyBar = sprite("energy_bar");
    private final Identifier tankGauge = sprite("tank_gauge");
    private final Identifier progress = sprite("progress");
    private final Identifier heatBar = sprite("heat_bar");
    private final Identifier heatMarker = sprite("heat_marker");
    private final Identifier heatTick = sprite("heat_tick");
    private final Identifier ledRunning = sprite("led_running");
    private final Identifier ledIdle = sprite("led_idle");
    private final Identifier ledBlocked = sprite("led_blocked");
    private final Identifier ghostIron = sprite("ghost_iron");
    private final Identifier ghostAdditive = sprite("ghost_additive");
    private final Identifier ghostCoke = sprite("ghost_coke");

    public ArcforgeFurnaceArrayScreen(ArcforgeFurnaceArrayMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "arcforge_furnace_array", List.of(EnergyTab.usage(menu::getEnergy, menu::getUsage)), true,
                ArcforgeFurnaceArrayMenu.WIDTH, ArcforgeFurnaceArrayMenu.HEIGHT, true);
        enableAutoEject();
    }

    @Override
    protected Component sideModeName(SideMode mode) {
        return mode == SideMode.ENERGY ? sideModeName("energy_input") : super.sideModeName(mode);
    }

    private int trackX(int celsius) {
        int max = Math.max(ArcforgeFurnaceArrayBlockEntity.AMBIENT_HEAT + 1, menu.getMaxHeat());
        float t = Mth.clamp((celsius - ArcforgeFurnaceArrayBlockEntity.AMBIENT_HEAT) / (float) (max - ArcforgeFurnaceArrayBlockEntity.AMBIENT_HEAT), 0.0F, 1.0F);
        return Math.round(t * TRACK_W);
    }

    private Fluid oxygenFluid() {
        return switch (menu.getOxygenKind()) {
            case 2 -> ModFluids.OXY_ACETYLENE.get();
            case 1 -> ModFluids.OXYGEN.get();
            default -> Fluids.EMPTY;
        };
    }

    @Override
    protected void drawContents(GuiGraphicsExtractor graphics, int x, int y) {
        drawGauge(graphics, energyBar, x, y, ENERGY_X, ENERGY_Y, menu.getEnergy(), menu.getCapacity());
        drawFluidTank(graphics, oxygenFluid(), menu.getOxygen(), menu.getOxygenCapacity(), tankGauge, tankGauge, x, y, OXYGEN_X, TANK_Y, TANK_W, TANK_H);
        drawFluidTank(graphics, ModFluids.LIQUID_EXPERIENCE.get(), menu.getXp(), menu.getXpCapacity(), tankGauge, tankGauge, x, y, XP_X, TANK_Y, TANK_W,
                TANK_H);
        drawLed(graphics, x, y, LED_X, STATUS_Y);
        // The temperature track, and a tick at each lane's minimum.
        int heat = trackX(menu.getHeat());
        if (heat > 0) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, heatBar, TRACK_W, TRACK_H, 0, 0, x + TRACK_X, y + TRACK_Y, heat, TRACK_H);
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, heatMarker, x + TRACK_X + heat - 1, y + TRACK_Y - 1, 2, 6);
        }
        for (int lane = 0; lane < ArcforgeFurnaceArrayBlockEntity.LANES; lane++) {
            int min = menu.getMinHeat(lane);
            if (min > 0) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, heatTick, x + TRACK_X + Math.min(TRACK_W - 1, trackX(min)), y + TRACK_Y - 1, 1, 6);
            }
        }
        for (int lane = 0; lane < ArcforgeFurnaceArrayBlockEntity.LANES; lane++) {
            int rowY = ArcforgeFurnaceArrayMenu.laneY(lane);
            int total = menu.getTotal(lane), done = menu.getProgress(lane);
            if (total > 0 && done > 0) {
                int width = Math.min(PROGRESS_W, Mth.ceil(PROGRESS_W * (float) done / total));
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, progress, PROGRESS_W, PROGRESS_H, 0, 0, x + PROGRESS_X, y + rowY + 1, width, PROGRESS_H);
            }
            Identifier led = done > 0 ? ledRunning : total > 0 ? ledBlocked : ledIdle;
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, led, x + LANE_LED_X, y + rowY + 5, LED_SIZE, LED_SIZE);
            ghost(graphics, ghostIron, !menu.getSlotFor(ArcforgeFurnaceArrayBlockEntity.slot(lane, ArcforgeFurnaceArrayBlockEntity.METAL)).hasItem(),
                    ArcforgeFurnaceArrayMenu.METAL_X, rowY);
            ghost(graphics, ghostAdditive, !menu.getSlotFor(ArcforgeFurnaceArrayBlockEntity.slot(lane, ArcforgeFurnaceArrayBlockEntity.ADDITIVE)).hasItem(),
                    ArcforgeFurnaceArrayMenu.ADDITIVE_X, rowY);
            ghost(graphics, ghostAdditive, !menu.getSlotFor(ArcforgeFurnaceArrayBlockEntity.slot(lane, ArcforgeFurnaceArrayBlockEntity.ADDITIVE_2)).hasItem(),
                    ArcforgeFurnaceArrayMenu.ADDITIVE_2_X, rowY);
        }
        ghost(graphics, ghostCoke, !menu.getSlotFor(ArcforgeFurnaceArrayBlockEntity.COKE_SLOT).hasItem(), ArcforgeFurnaceArrayMenu.COKE_X,
                ArcforgeFurnaceArrayMenu.COKE_Y);
    }

    @Override
    protected void drawText(GuiGraphicsExtractor graphics) {
        graphics.text(font, clipped(menu.getStatus().getDescription(), STATUS_W), STATUS_X, STATUS_Y, ArcforgeGui.TEXT, false);
        graphics.text(font, Component.translatable("gui.arcforge.temp"), TEXT_X, TEMP_Y, ArcforgeGui.LABEL, false);
        textRight(graphics, Component.translatable("gui.arcforge.celsius", ArcforgeGui.grouped(menu.getHeat())), VALUE_RIGHT, TEMP_Y, ArcforgeGui.HEAT);
        graphics.text(font, Component.translatable("gui.arcforge.usage"), TEXT_X, USAGE_Y, ArcforgeGui.LABEL, false);
        textRight(graphics, Component.translatable("gui.arcforge.fe_per_tick", ArcforgeGui.grouped(menu.getUsage())), VALUE_RIGHT, USAGE_Y, ArcforgeGui.TEXT);
        for (int lane = 0; lane < ArcforgeFurnaceArrayBlockEntity.LANES; lane++) {
            int total = menu.getTotal(lane);
            Component text = total == 0 ? Component.translatable("gui.arcforge.arcforge_furnace_array.idle")
                    : menu.getProgress(lane) > 0 ? Component.literal(100 * menu.getProgress(lane) / total + "%")
                    : Component.translatable("gui.arcforge.arcforge_furnace_array.heating");
            textRight(graphics, text, LANE_TEXT_RIGHT, ArcforgeFurnaceArrayMenu.laneY(lane) + 4, total > 0 ? ArcforgeGui.TEXT : ArcforgeGui.LABEL);
        }
    }

    @Override
    protected void addTooltip(List<Component> lines, int mouseX, int mouseY) {
        if (isHovering(ENERGY_X - 1, ENERGY_Y - 1, GAUGE_W + 2, GAUGE_H + 2, mouseX, mouseY)) {
            lines.add(Component.translatable("gui.arcforge.fe_stored", ArcforgeGui.grouped(menu.getEnergy()), ArcforgeGui.grouped(menu.getCapacity()))
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("gui.arcforge.fe_per_tick_loss", menu.getUsage()).withStyle(ChatFormatting.RED));
            return;
        }
        if (isHovering(OXYGEN_X - 1, TANK_Y - 1, TANK_W + 2, TANK_H + 2, mouseX, mouseY)) {
            addFluidTooltip(lines, oxygenFluid(), Component.translatable("gui.arcforge.arcforge_furnace_array.oxygen_tank"), menu.getOxygen(),
                    menu.getOxygenCapacity());
            lines.add(Component.translatable("gui.arcforge.arcforge_furnace_array.oxygen_hint").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (isHovering(XP_X - 1, TANK_Y - 1, TANK_W + 2, TANK_H + 2, mouseX, mouseY)) {
            addFluidTooltip(lines, ModFluids.LIQUID_EXPERIENCE.get(), Component.translatable("gui.arcforge.empty"), menu.getXp(), menu.getXpCapacity());
            return;
        }
        if (isHovering(TRACK_X - 2, TRACK_Y - 3, TRACK_W + 4, TRACK_H + 6, mouseX, mouseY) || isHovering(TEXT_X, TEMP_Y - 1, VALUE_RIGHT - TEXT_X, 10, mouseX, mouseY)) {
            lines.add(Component.translatable("gui.arcforge.arcforge_furnace.heat", ArcforgeGui.grouped(menu.getHeat()), ArcforgeGui.grouped(menu.getMaxHeat())));
            for (int lane = 0; lane < ArcforgeFurnaceArrayBlockEntity.LANES; lane++) {
                int min = menu.getMinHeat(lane);
                if (min > 0) {
                    lines.add(Component.translatable("gui.arcforge.arcforge_furnace_array.lane_min", lane + 1, ArcforgeGui.grouped(min))
                            .withStyle(menu.getHeat() >= min ? ChatFormatting.GRAY : ChatFormatting.RED));
                }
            }
            if (net.minecraft.client.Minecraft.getInstance().hasShiftDown()) {
                lines.add(Component.translatable("gui.arcforge.arcforge_furnace_array.heat_hint").withStyle(ChatFormatting.DARK_GRAY));
            } else {
                lines.add(Component.translatable("gui.arcforge.arcforge_furnace_array.shift_hint").withStyle(ChatFormatting.DARK_GRAY));
            }
            return;
        }
        if (isHovering(ArcforgeFurnaceArrayMenu.COKE_X - 1, ArcforgeFurnaceArrayMenu.COKE_Y - 1, 18, 18, mouseX, mouseY)
                && !menu.getSlotFor(ArcforgeFurnaceArrayBlockEntity.COKE_SLOT).hasItem()) {
            lines.add(Component.translatable("gui.arcforge.arcforge_furnace_array.coke"));
            lines.add(Component.translatable("gui.arcforge.arcforge_furnace_array.coke_hint").withStyle(ChatFormatting.GRAY));
            return;
        }
        for (int lane = 0; lane < ArcforgeFurnaceArrayBlockEntity.LANES; lane++) {
            int rowY = ArcforgeFurnaceArrayMenu.laneY(lane);
            if (isHovering(PROGRESS_X, rowY + 1, PROGRESS_W, PROGRESS_H, mouseX, mouseY)
                    || isHovering(LANE_LED_X - 3, rowY + 1, LANE_TEXT_RIGHT - LANE_LED_X + 5, 14, mouseX, mouseY)) {
                lines.add(Component.translatable("gui.arcforge.arcforge_furnace_array.lane", lane + 1));
                if (menu.isRecycling(lane)) {
                    lines.add(Component.translatable("gui.arcforge.arcforge_furnace_array.recycling").withStyle(ChatFormatting.GOLD));
                }
                if (menu.getTotal(lane) > 0) {
                    lines.add(Component.translatable("gui.arcforge.progress_ticks", menu.getProgress(lane), menu.getTotal(lane)).withStyle(ChatFormatting.GRAY));
                    lines.add(Component.translatable("gui.arcforge.arcforge_furnace_array.lane_min", lane + 1, ArcforgeGui.grouped(menu.getMinHeat(lane)))
                            .withStyle(ChatFormatting.GRAY));
                }
                if (menu.isBoosted(lane)) {
                    lines.add(Component.translatable("gui.arcforge.arcforge_furnace_array.boosted").withStyle(ChatFormatting.AQUA));
                }
                return;
            }
        }
        if (isHovering(LED_X, STATUS_Y - 1, STATUS_W + 8, 10, mouseX, mouseY)) {
            lines.add(menu.getStatus().getDescription());
        }
    }
}
