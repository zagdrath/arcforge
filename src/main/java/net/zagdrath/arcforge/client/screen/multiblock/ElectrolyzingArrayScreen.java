/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.client.screen.multiblock;

import java.util.List;
import java.util.Locale;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.zagdrath.arcforge.blockentity.multiblock.ElectrolyzingArrayBlockEntity;
import net.zagdrath.arcforge.client.gui.ArcforgeGui;
import net.zagdrath.arcforge.client.gui.tab.EnergyTab;
import net.zagdrath.arcforge.client.screen.machine.MachineScreen;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.menu.multiblock.ElectrolyzingArrayMenu;

// The Electrolyzing Array's GUI, 220x176 (ElectrolyzingArrayMenu; tools/electrolyzing_array_gui_gen.py draws the
// background): the FE gauge and the input tank on the left; the screen (status, FE/t, each product's mB/t, the FE per mB
// of the primary gas and the three lanes' tracks); then the liquid by-product's tank and the primary and secondary gas
// tanks, a vent switch under each gas. It has no Sides tab (its ports are fitted bays; the Ports tab lists them). All
// positions are relative to leftPos/topPos.
public class ElectrolyzingArrayScreen extends MachineScreen<ElectrolyzingArrayMenu> {
    private static final int ENERGY_X = 9, ENERGY_Y = 19;
    private static final int INPUT_X = 25, LIQUID_X = 158, PRIMARY_X = 177, SECONDARY_X = 196;
    private static final int TANK_Y = 19, TANK_W = 12, TANK_H = 50;
    private static final int SCREEN_X = 45, SCREEN_RIGHT = 149;
    private static final int LED_X = 45, LED_Y = 21, STATUS_X = 53, STATUS_Y = 21;
    private static final int LINE_FE_Y = 31, LINE_PRIMARY_Y = 41, LINE_SECONDARY_Y = 51;
    private static final int TRACK_X = 45, TRACK_Y = 62, TRACK_W = 104, TRACK_H = 2, TRACK_PITCH = 4;
    private static final int VENT_Y = 71;
    private static final int TRACK_EMPTY = 0xFF1A1C1F, TRACK_DONE = ArcforgeGui.ACCENT;
    private static final int HOVER = 0x30FFFFFF;

    private final Identifier energyBar = sprite("energy_bar");
    private final Identifier tankGauge = sprite("tank_gauge");
    private final Identifier ventOn = sprite("vent_on");
    private final Identifier ventOff = sprite("vent_off");
    private int mouseX, mouseY;

    public ElectrolyzingArrayScreen(ElectrolyzingArrayMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "electrolyzing_array", List.of(EnergyTab.usage(menu::getEnergy, menu::getUsage)), true,
                ElectrolyzingArrayMenu.WIDTH, ElectrolyzingArrayMenu.HEIGHT, false);
    }

    @Override
    protected Component sideModeName(SideMode mode) {
        return switch (mode) {
            case OXYGEN -> sideModeName("oxygen_chlorine");
            case ENERGY -> sideModeName("energy_input");
            default -> super.sideModeName(mode);
        };
    }

    @Override
    protected void drawContents(GuiGraphicsExtractor graphics, int x, int y) {
        drawGauge(graphics, energyBar, x, y, ENERGY_X, ENERGY_Y, menu.getEnergy(), menu.getCapacity());
        drawFluidTank(graphics, menu.getInputFluid(), menu.getInput(), menu.getInputCapacity(), tankGauge, tankGauge, x, y, INPUT_X, TANK_Y, TANK_W, TANK_H);
        drawFluidTank(graphics, menu.getLiquidFluid(), menu.getLiquid(), menu.getLiquidCapacity(), tankGauge, tankGauge, x, y, LIQUID_X, TANK_Y, TANK_W,
                TANK_H);
        drawFluidTank(graphics, menu.getPrimaryFluid(), menu.getPrimary(), menu.getGasCapacity(), tankGauge, tankGauge, x, y, PRIMARY_X, TANK_Y, TANK_W,
                TANK_H);
        drawFluidTank(graphics, menu.getSecondaryFluid(), menu.getSecondary(), menu.getGasCapacity(), tankGauge, tankGauge, x, y, SECONDARY_X, TANK_Y,
                TANK_W, TANK_H);
        // The lanes' tracks: each fills across as its batch is paid for.
        for (int lane = 0; lane < ElectrolyzingArrayBlockEntity.LANES; lane++) {
            int ty = y + TRACK_Y + lane * TRACK_PITCH;
            graphics.fill(x + TRACK_X, ty, x + TRACK_X + TRACK_W, ty + TRACK_H, TRACK_EMPTY);
            float progress = menu.getLaneProgress(lane);
            if (progress > 0.0F) {
                graphics.fill(x + TRACK_X, ty, x + TRACK_X + Math.max(1, Math.round(TRACK_W * progress)), ty + TRACK_H, TRACK_DONE);
            }
        }
        vent(graphics, x, y, PRIMARY_X, menu.isVentingPrimary());
        vent(graphics, x, y, SECONDARY_X, menu.isVentingSecondary());
        drawLed(graphics, x, y, LED_X, LED_Y);
    }

    private void vent(GuiGraphicsExtractor graphics, int x, int y, int ventX, boolean on) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, on ? ventOn : ventOff, x + ventX, y + VENT_Y, VENT_SIZE, VENT_SIZE);
        if (isHovering(ventX, VENT_Y, VENT_SIZE, VENT_SIZE, mouseX, mouseY)) {
            graphics.fill(x + ventX, y + VENT_Y, x + ventX + VENT_SIZE, y + VENT_Y + VENT_SIZE, HOVER);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        if (ArcforgeGui.isPress(event) && minecraft.gameMode != null) {
            int button = isHovering(PRIMARY_X, VENT_Y, VENT_SIZE, VENT_SIZE, event.x(), event.y()) ? ElectrolyzingArrayMenu.BUTTON_VENT_PRIMARY
                    : isHovering(SECONDARY_X, VENT_Y, VENT_SIZE, VENT_SIZE, event.x(), event.y()) ? ElectrolyzingArrayMenu.BUTTON_VENT_SECONDARY : -1;
            if (button >= 0) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
                ArcforgeGui.playClickSound();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    protected void drawText(GuiGraphicsExtractor graphics) {
        graphics.text(font, clipped(menu.getStatus().getDescription(), SCREEN_RIGHT - STATUS_X), STATUS_X, STATUS_Y, ArcforgeGui.TEXT, false);
        graphics.text(font, Component.translatable("gui.arcforge.electrolyzing_array.power"), SCREEN_X, LINE_FE_Y, ArcforgeGui.LABEL, false);
        textRight(graphics, Component.translatable("gui.arcforge.fe_per_tick_loss", ArcforgeGui.grouped(menu.getUsage())), SCREEN_RIGHT, LINE_FE_Y,
                ArcforgeGui.TEXT);
        product(graphics, menu.getPrimaryFluid(), Component.translatable("fluid_type.arcforge.hydrogen"), 0, LINE_PRIMARY_Y);
        product(graphics, menu.getSecondaryFluid(), Component.translatable("fluid_type.arcforge.oxygen"), 1, LINE_SECONDARY_Y);
    }

    // A product's line: its name (the gas in its tank, else what water gives) and its mB/t over the last second.
    private void product(GuiGraphicsExtractor graphics, Fluid fluid, Component fallback, int product, int lineY) {
        Component name = fluid != Fluids.EMPTY ? fluid.getFluidType().getDescription() : fallback;
        graphics.text(font, clipped(name, 56), SCREEN_X, lineY, ArcforgeGui.LABEL, false);
        textRight(graphics, Component.translatable("gui.arcforge.electrolyzing_array.rate", perTick(menu.getMadePerSecond(product))), SCREEN_RIGHT, lineY,
                ArcforgeGui.ACCENT);
    }

    // mB a second as mB/t, to a tenth.
    private static String perTick(int perSecond) {
        return String.format(Locale.ROOT, "%.1f", perSecond / 20.0);
    }

    // FE per mB of the primary gas, rounded up.
    private long perPrimary(int fe) {
        int primary = menu.getRecipePrimary();
        return primary > 0 ? (long) Math.ceil((double) fe / primary) : 0;
    }

    @Override
    protected void addTooltip(List<Component> lines, int mouseX, int mouseY) {
        for (boolean primary : new boolean[] { true, false }) {
            if (isHovering(primary ? PRIMARY_X : SECONDARY_X, VENT_Y, VENT_SIZE, VENT_SIZE, mouseX, mouseY)) {
                boolean on = primary ? menu.isVentingPrimary() : menu.isVentingSecondary();
                lines.add(Component.translatable(primary ? "gui.arcforge.electrolyzer.vent_hydrogen" : "gui.arcforge.electrolyzer.vent_oxygen"));
                lines.add(Component.translatable(on ? "gui.arcforge.electrolyzer.vent_on" : "gui.arcforge.electrolyzer.vent_off").withStyle(ChatFormatting.GRAY));
                return;
            }
        }
        if (isHovering(ENERGY_X - 1, ENERGY_Y - 1, GAUGE_W + 2, GAUGE_H + 2, mouseX, mouseY)) {
            lines.add(Component.translatable("gui.arcforge.fe_stored", ArcforgeGui.grouped(menu.getEnergy()), ArcforgeGui.grouped(menu.getCapacity()))
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("gui.arcforge.fe_per_tick_loss", menu.getUsage()).withStyle(ChatFormatting.RED));
        } else if (isHovering(INPUT_X - 1, TANK_Y - 1, TANK_W + 2, TANK_H + 2, mouseX, mouseY)) {
            addFluidTooltip(lines, menu.getInputFluid(), Component.translatable("gui.arcforge.empty"), menu.getInput(), menu.getInputCapacity());
            lines.add(Component.translatable("gui.arcforge.electrolyzing_array.input_hint").withStyle(ChatFormatting.GRAY));
        } else if (isHovering(LIQUID_X - 1, TANK_Y - 1, TANK_W + 2, TANK_H + 2, mouseX, mouseY)) {
            addFluidTooltip(lines, menu.getLiquidFluid(), Component.translatable("gui.arcforge.electrolyzer.liquid"), menu.getLiquid(),
                    menu.getLiquidCapacity());
        } else if (isHovering(PRIMARY_X - 1, TANK_Y - 1, TANK_W + 2, TANK_H + 2, mouseX, mouseY)) {
            addFluidTooltip(lines, menu.getPrimaryFluid(), Component.translatable("fluid_type.arcforge.hydrogen"), menu.getPrimary(), menu.getGasCapacity());
        } else if (isHovering(SECONDARY_X - 1, TANK_Y - 1, TANK_W + 2, TANK_H + 2, mouseX, mouseY)) {
            addFluidTooltip(lines, menu.getSecondaryFluid(), Component.translatable("fluid_type.arcforge.oxygen"), menu.getSecondary(),
                    menu.getGasCapacity());
        } else if (isHovering(SCREEN_X, LINE_FE_Y - 1, SCREEN_RIGHT - SCREEN_X, 2 * 10 + 10, mouseX, mouseY) && menu.getRecipePrimary() > 0) {
            lines.add(Component.translatable("gui.arcforge.electrolyzer.cost", ArcforgeGui.grouped(perPrimary(menu.getCost()))));
            lines.add(Component.translatable("gui.arcforge.electrolyzer.cost.hint", ArcforgeGui.grouped(perPrimary(menu.getFloor())))
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("gui.arcforge.electrolyzing_array.liquid_rate", perTick(menu.getMadePerSecond(2)))
                    .withStyle(ChatFormatting.DARK_GRAY));
        } else if (isHovering(TRACK_X, TRACK_Y - 1, TRACK_W, ElectrolyzingArrayBlockEntity.LANES * TRACK_PITCH + 1, mouseX, mouseY)) {
            for (int lane = 0; lane < ElectrolyzingArrayBlockEntity.LANES; lane++) {
                float progress = menu.getLaneProgress(lane);
                lines.add(progress > 0.0F ? Component.translatable("gui.arcforge.electrolyzing_array.lane", lane + 1, Math.round(progress * 100))
                        : Component.translatable("gui.arcforge.electrolyzing_array.lane_idle", lane + 1).withStyle(ChatFormatting.DARK_GRAY));
            }
        } else if (isHovering(LED_X, LED_Y - 1, SCREEN_RIGHT - LED_X, 10, mouseX, mouseY)) {
            lines.add(menu.getStatus().getDescription());
        }
    }
}
