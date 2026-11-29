/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.client.screen.multiblock;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.zagdrath.arcforge.client.gui.ArcforgeGui;
import net.zagdrath.arcforge.client.screen.machine.MachineScreen;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.menu.multiblock.HrsgMenu;
import net.zagdrath.arcforge.registry.ModFluids;

// The Heat Recovery Steam Generator (176×166), on the Steam Generator's background and sprites: the Hot Exhaust Gas and
// feedwater tanks on the left, the house screen in the middle (its tube banks, the gas it cools and at what temperature,
// the steam it makes at each pressure, the duct firing, the status), the high- and low-pressure steam on the right.
public class HrsgScreen extends MachineScreen<HrsgMenu> {
    private static final int TANK_Y = 17, TANK_W = 12, TANK_H = 52;
    private static final int[] TANK_X = { 9, 25, 139, 155 };
    private static final int LEFT = 42, RIGHT = 133, LED_X = 42, ROW = 10;

    private final Identifier gauge = sprite("tank_gauge");
    private final Identifier liquidFill = sprite("liquid_fill");
    private final Identifier gasFill = sprite("gas_fill");

    public HrsgScreen(HrsgMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "steam_generator", List.of(), true);
    }

    // "1.5", "2", "1.125": a multiplier to three places, without trailing zeros.
    private static String times(double value) {
        return String.format(java.util.Locale.ROOT, "%.3f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    // The duct burners' heat a mB of fuel with its Heat upgrades ("Fuel heat x1.5").
    @Override
    protected java.util.function.Supplier<Component> upgradesInfo() {
        return () -> Component.translatable("gui.arcforge.hrsg.upgrades_info",
                times(menu.get(HrsgMenu.DATA_FIRING_MULTIPLIER) / 1_000.0));
    }

    @Override
    protected Component sideModeName(SideMode mode) {
        return switch (mode) {
            case EXHAUST -> sideModeName("exhaust_input");
            case INPUT -> sideModeName("feedwater_and_fuel_input");
            case STEAM -> sideModeName("high_pressure_steam_output");
            case OUTPUT -> sideModeName("low_pressure_steam_output");
            case GAS_OUTPUT -> sideModeName("flue_gas");
            default -> super.sideModeName(mode);
        };
    }

    private Fluid highFluid() {
        int id = menu.get(HrsgMenu.DATA_HIGH_FLUID);
        return id >= 0 ? BuiltInRegistries.FLUID.byId(id) : ModFluids.HIGH_PRESSURE_STEAM.get();
    }

    @Override
    protected void drawContents(GuiGraphicsExtractor graphics, int x, int y) {
        int capacity = menu.get(HrsgMenu.DATA_CAPACITY);
        drawFluidTank(graphics, ModFluids.HOT_EXHAUST_GAS.get(), menu.get(HrsgMenu.DATA_EXHAUST), capacity, gasFill, gauge, x, y, TANK_X[0], TANK_Y, TANK_W, TANK_H);
        drawFluidTank(graphics, Fluids.WATER, menu.get(HrsgMenu.DATA_FEED), capacity, liquidFill, gauge, x, y, TANK_X[1], TANK_Y, TANK_W, TANK_H);
        drawFluidTank(graphics, highFluid(), menu.get(HrsgMenu.DATA_HIGH), capacity, gasFill, gauge, x, y, TANK_X[2], TANK_Y, TANK_W, TANK_H);
        drawFluidTank(graphics, ModFluids.STEAM.get(), menu.get(HrsgMenu.DATA_LOW), capacity, gasFill, gauge, x, y, TANK_X[3], TANK_Y, TANK_W, TANK_H);
        drawLed(graphics, x, y, LED_X, TANK_Y + 4 * ROW);
    }

    private void row(GuiGraphicsExtractor graphics, int line, String key, Component value) {
        int y = TANK_Y + 2 + line * ROW;
        graphics.text(font, Component.translatable("gui.arcforge.hrsg." + key), LEFT, y, ArcforgeGui.LABEL, false);
        textRight(graphics, value, RIGHT, y, ArcforgeGui.TEXT);
    }

    @Override
    protected void drawText(GuiGraphicsExtractor graphics) {
        // One value a row, so each fits beside its label: the gas taken, each drum's steam, the duct firing. The gas's
        // temperature and the tube banks are in the Gas row's tooltip.
        row(graphics, 0, "gas", Component.translatable("gui.arcforge.mb_per_tick", ArcforgeGui.compact(menu.get(HrsgMenu.DATA_GAS_IN))));
        row(graphics, 1, "high", Component.translatable("gui.arcforge.mb_per_tick", ArcforgeGui.compact(menu.get(HrsgMenu.DATA_HIGH_MADE))));
        row(graphics, 2, "low", Component.translatable("gui.arcforge.mb_per_tick", ArcforgeGui.compact(menu.get(HrsgMenu.DATA_LOW_MADE))));
        row(graphics, 3, "firing", Component.translatable("gui.arcforge.hu_per_tick", ArcforgeGui.compact(menu.get(HrsgMenu.DATA_FIRING))));
        graphics.text(font, clipped(menu.getStatus().getDescription(), RIGHT - LED_X - 8), LED_X + 8, TANK_Y + 4 * ROW, ArcforgeGui.TEXT, false);
    }

    @Override
    protected void addTooltip(List<Component> lines, int mouseX, int mouseY) {
        int capacity = menu.get(HrsgMenu.DATA_CAPACITY);
        if (isHovering(TANK_X[0] - 1, TANK_Y - 1, TANK_W + 2, TANK_H + 2, mouseX, mouseY)) {
            addFluidTooltip(lines, menu.get(HrsgMenu.DATA_EXHAUST) > 0 ? ModFluids.HOT_EXHAUST_GAS.get() : Fluids.EMPTY,
                    Component.translatable("gui.arcforge.hrsg.exhaust_tank"), menu.get(HrsgMenu.DATA_EXHAUST), capacity);
            if (menu.get(HrsgMenu.DATA_EXHAUST) > 0) {
                lines.add(Component.translatable("gui.arcforge.hrsg.gas_temperature", menu.get(HrsgMenu.DATA_GAS_CELSIUS)).withStyle(ChatFormatting.GRAY));
            }
        } else if (isHovering(TANK_X[1] - 1, TANK_Y - 1, TANK_W + 2, TANK_H + 2, mouseX, mouseY)) {
            addFluidTooltip(lines, menu.get(HrsgMenu.DATA_FEED) > 0 ? Fluids.WATER : Fluids.EMPTY, Component.translatable("gui.arcforge.hrsg.feed_tank"),
                    menu.get(HrsgMenu.DATA_FEED), capacity);
        } else if (isHovering(TANK_X[2] - 1, TANK_Y - 1, TANK_W + 2, TANK_H + 2, mouseX, mouseY)) {
            addFluidTooltip(lines, menu.get(HrsgMenu.DATA_HIGH) > 0 ? highFluid() : Fluids.EMPTY, Component.translatable("gui.arcforge.hrsg.high_tank"),
                    menu.get(HrsgMenu.DATA_HIGH), capacity);
        } else if (isHovering(TANK_X[3] - 1, TANK_Y - 1, TANK_W + 2, TANK_H + 2, mouseX, mouseY)) {
            addFluidTooltip(lines, menu.get(HrsgMenu.DATA_LOW) > 0 ? ModFluids.STEAM.get() : Fluids.EMPTY, Component.translatable("gui.arcforge.hrsg.low_tank"),
                    menu.get(HrsgMenu.DATA_LOW), capacity);
            lines.add(Component.translatable("gui.arcforge.hrsg.low_hint").withStyle(ChatFormatting.GRAY));
        } else if (isHovering(LEFT, TANK_Y + 1, RIGHT - LEFT, ROW, mouseX, mouseY)) {
            lines.add(Component.translatable("gui.arcforge.hrsg.tubes_count", ArcforgeGui.grouped(menu.get(HrsgMenu.DATA_TUBES))));
            if (menu.get(HrsgMenu.DATA_EXHAUST) > 0) {
                lines.add(Component.translatable("gui.arcforge.hrsg.gas_temperature", menu.get(HrsgMenu.DATA_GAS_CELSIUS)).withStyle(ChatFormatting.GRAY));
            }
            lines.add(Component.translatable("gui.arcforge.hrsg.tubes_hint", ArcforgeGui.grouped(menu.get(HrsgMenu.DATA_MAX_HEAT)),
                    ArcforgeGui.grouped(menu.get(HrsgMenu.DATA_RECOVERED))).withStyle(ChatFormatting.GRAY));
        } else if (isHovering(LEFT, TANK_Y + 1 + 3 * ROW, RIGHT - LEFT, ROW, mouseX, mouseY)) {
            int fuel = menu.get(HrsgMenu.DATA_FUEL_FLUID);
            Fluid fluid = fuel >= 0 ? BuiltInRegistries.FLUID.byId(fuel) : Fluids.EMPTY;
            addFluidTooltip(lines, menu.get(HrsgMenu.DATA_FUEL) > 0 ? fluid : Fluids.EMPTY, Component.translatable("gui.arcforge.hrsg.fuel_tank"),
                    menu.get(HrsgMenu.DATA_FUEL), capacity);
            lines.add(Component.translatable("gui.arcforge.hrsg.firing_hint", menu.get(HrsgMenu.DATA_BURNERS), menu.get(HrsgMenu.DATA_FIRED_CELSIUS))
                    .withStyle(ChatFormatting.GRAY));
            int multiplier = menu.get(HrsgMenu.DATA_FIRING_MULTIPLIER);
            if (multiplier > 1_000) {
                lines.add(Component.translatable("gui.arcforge.hrsg.firing_upgrades", times(multiplier / 1_000.0))
                        .withStyle(ChatFormatting.GOLD));
            }
        }
    }
}
