/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.client.screen.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.zagdrath.arcforge.Arcforge;
import net.zagdrath.arcforge.client.gui.ArcforgeGui;
import net.zagdrath.arcforge.client.gui.HeatScale;
import net.zagdrath.arcforge.client.gui.tab.PortsTab;
import net.zagdrath.arcforge.client.gui.tab.RedstoneTab;
import net.zagdrath.arcforge.client.gui.tab.SecurityTab;
import net.zagdrath.arcforge.client.gui.tab.SideConfigTab;
import net.zagdrath.arcforge.client.gui.tab.SideTab;
import net.zagdrath.arcforge.client.gui.tab.SideTabPanel;
import net.zagdrath.arcforge.client.gui.tab.UpgradesTab;
import net.zagdrath.arcforge.config.ArcforgeConfig;
import net.zagdrath.arcforge.machine.config.RedstoneMode;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.menu.common.MachineMenuButtons;
import net.zagdrath.arcforge.machine.output.OutputLimit;
import net.zagdrath.arcforge.menu.machine.MachineMenu;
import net.zagdrath.arcforge.registry.ModFluids;

import org.jspecify.annotations.Nullable;

// Shared frame of the machine GUIs: background, the machine's own tabs followed by Redstone, Sides (Ports
// on a multiblock, see PortsTab) and Upgrades, and helpers for the common gauges. Positions are relative to
// leftPos/topPos.
public abstract class MachineScreen<M extends MachineMenu> extends AbstractContainerScreen<M> {
    // The status line: LED then text.
    protected static final int LED_SIZE = 6;
    // Vertical gauges (FE and heat buffers) are 10x50 inside a 12x52 frame.
    protected static final int GAUGE_W = 10, GAUGE_H = 50;
    protected static final int FLAME_SIZE = 14;

    private final Identifier background;
    private final String machine;
    protected final SideTabPanel tabs = new SideTabPanel();
    private boolean securityTabAdded;
    private final @Nullable SideConfigTab sides;
    private final @Nullable PortsTab ports;

    protected MachineScreen(M menu, Inventory inventory, Component title, String machine, List<SideTab> machineTabs) {
        this(menu, inventory, title, machine, machineTabs, true);
    }

    // upgrades: false for machines without an Upgrades tab; their upgrade slots stay hidden.
    protected MachineScreen(M menu, Inventory inventory, Component title, String machine, List<SideTab> machineTabs, boolean upgrades) {
        this(menu, inventory, title, machine, machineTabs, upgrades, 166);
    }

    // height: of the background (206 for the GUIs with an 18-slot buffer; their inventory label sits 11 above it).
    protected MachineScreen(M menu, Inventory inventory, Component title, String machine, List<SideTab> machineTabs, boolean upgrades,
            int height) {
        this(menu, inventory, title, machine, machineTabs, upgrades, height, true);
    }

    // sideTab: false for machines whose faces are fixed (the Glass Cloche); they get no Sides tab.
    protected MachineScreen(M menu, Inventory inventory, Component title, String machine, List<SideTab> machineTabs, boolean upgrades,
            int height, boolean sideTab) {
        this(menu, inventory, title, machine, machineTabs, upgrades, 176, height, sideTab);
    }

    // width: of the background, for GUIs wider than 176 (the player inventory centred in it, see MachineMenu.finish).
    protected MachineScreen(M menu, Inventory inventory, Component title, String machine, List<SideTab> machineTabs, boolean upgrades,
            int width, int height, boolean sideTab) {
        super(menu, inventory, title, width, height);
        if (height != 166) {
            this.inventoryLabelY = height - 93;
        }
        this.inventoryLabelX += (width - 176) / 2;
        tabs.width(width);
        this.machine = machine;
        this.background = Identifier.fromNamespaceAndPath(Arcforge.MODID, "textures/gui/container/" + machine + ".png");
        machineTabs.forEach(tabs::add);
        tabs.add(new RedstoneTab(menu::getRedstoneMode, mode -> sendButton(MachineMenu.redstoneButtonId(mode)), redstoneModes()));
        if (menu.isMultiblock()) {
            this.sides = null;
            this.ports = new PortsTab(menu::getPorts, this::sideModeName);
            tabs.add(ports);
        } else if (!sideTab) {
            this.sides = null;
            this.ports = null;
        } else {
            this.ports = null;
            this.sides = new SideConfigTab(menu::getSideMode,
                    (side, action) -> sendButton(MachineMenu.sideButtonId(side, action)),
                    () -> sendButton(MachineMenu.BUTTON_CLEAR_SIDES),
                    this::sideModeName);
            tabs.add(sides);
        }
        if (upgrades) {
            UpgradesTab tab = new UpgradesTab(menu.getUpgradeSlots());
            java.util.function.Supplier<Component> info = upgradesInfo();
            tabs.add(info != null ? tab.withInfo(info) : tab);
        } else {
            menu.getUpgradeSlots().forEach(slot -> slot.setActive(false));
        }
    }

    // A line in the Upgrades tab saying what the upgrades do, or null for none. Called from the constructor: it may only
    // capture the menu.
    protected java.util.function.@Nullable Supplier<Component> upgradesInfo() {
        return null;
    }

    // For machines with item outputs: shows the auto-eject button on the Sides (or Ports) tab.
    protected void enableAutoEject() {
        if (sides != null) {
            sides.withAutoEject(menu::isAutoEject, () -> sendButton(MachineMenuButtons.TOGGLE_AUTO_EJECT));
        }
        if (ports != null) {
            ports.withAutoEject(menu::isAutoEject, () -> sendButton(MachineMenuButtons.TOGGLE_AUTO_EJECT));
        }
    }

    // The redstone modes its Redstone tab offers (the Block Breaker and Placer add Pulse). Called from the
    // constructor, so return a constant.
    protected List<RedstoneMode> redstoneModes() {
        return RedstoneMode.STANDARD;
    }

    // What a side mode is called on this machine (shown in the Sides tab). Machines that take energy
    // or heat in, or give heat out, say so.
    protected Component sideModeName(SideMode mode) {
        return mode.getDescription();
    }

    protected static Component sideModeName(String name) {
        return Component.translatable("gui.arcforge.side_mode." + name);
    }

    protected Identifier sprite(String name) {
        return ArcforgeGui.sprite("container/" + machine + "/" + name);
    }

    protected void sendButton(int buttonId) {
        if (minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, buttonId);
        }
    }

    @Override
    protected void extractSlot(GuiGraphicsExtractor graphics, net.minecraft.world.inventory.Slot slot, int mouseX, int mouseY) {
        if (!isQuickCrafting && slot instanceof net.zagdrath.arcforge.menu.slot.ToggleableSlot typed
                && typed.upgradeType() != null && slot.isActive() && !slot.hasItem()) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, slot.getNoItemIcon(), slot.x, slot.y, 16, 16, 0.35F);
            return;
        }
        super.extractSlot(graphics, slot, mouseX, mouseY);
    }

    @Override
    public void init() {
        super.init();
        if (!securityTabAdded) {
            securityTabAdded = true;
            tabs.add(new SecurityTab(() -> menu.containerId, this::sendButton));
        }
        // A GUI taller than the window keeps its top (the title and the machine's controls) on screen.
        topPos = Math.max(0, topPos);
        titleLabelX = (imageWidth - font.width(title)) / 2;
        tabs.layout(leftPos, topPos);
    }

    // The background texture's width: 256, or 512 for a GUI wider than 256 (the panel in its top-left corner).
    protected int textureWidth() {
        return 256;
    }

    // Its height: 256, or 512 for a GUI taller than 256.
    protected int textureHeight() {
        return 256;
    }

    protected abstract void drawContents(GuiGraphicsExtractor graphics, int x, int y);

    // Screen text, relative to the GUI's corner.
    protected abstract void drawText(GuiGraphicsExtractor graphics);

    protected abstract void addTooltip(List<Component> lines, int mouseX, int mouseY);

    // Insert plain panel rows when controls need extra room, keeping existing background art at native pixel size.
    protected int panelGapY() { return -1; }
    protected int panelGapHeight() { return 0; }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int gapY = panelGapY(), gap = panelGapHeight();
        if (gapY < 0 || gap <= 0) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, background, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, textureWidth(), textureHeight());
        } else {
            graphics.blit(RenderPipelines.GUI_TEXTURED, background, leftPos, topPos, 0.0F, 0.0F, imageWidth, gapY, textureWidth(), textureHeight());
            for (int row = 0; row < gap; row++) {
                graphics.blit(RenderPipelines.GUI_TEXTURED, background, leftPos, topPos + gapY + row, 0.0F, gapY, imageWidth, 1, textureWidth(), textureHeight());
            }
            graphics.blit(RenderPipelines.GUI_TEXTURED, background, leftPos, topPos + gapY + gap, 0.0F, gapY,
                    imageWidth, imageHeight - gapY - gap, textureWidth(), textureHeight());
        }
        tankAreas.clear();
        drawContents(graphics, leftPos, topPos);
        // The Pipette on the cursor lights the tank it would empty.
        TankArea pipetted = pipetteTankAt(mouseX, mouseY);
        if (pipetted != null) {
            graphics.fill(pipetted.x(), pipetted.y(), pipetted.x() + pipetted.w(), pipetted.y() + pipetted.h(), 0x40FFFFFF);
        }
        for (GasVent vent : gasVents()) {
            if (!showVent(vent)) continue;
            int vx = vent.x() + VENT_INSET;
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ArcforgeGui.sprite("container/electrolyzer/vent_" + (menu.ventEnabled(vent.output()) ? "on" : "off")),
                    leftPos + vx, topPos + vent.y(), VENT_SIZE, VENT_SIZE);
            if (isHovering(vx, vent.y(), VENT_SIZE, VENT_SIZE, mouseX, mouseY)) {
                graphics.fill(leftPos + vx, topPos + vent.y(), leftPos + vx + VENT_SIZE, topPos + vent.y() + VENT_SIZE, 0x30FFFFFF);
            }
        }
        // Tabs overlap the panel edge, so they are drawn after the background.
        tabs.render(graphics, font, leftPos, topPos, mouseX, mouseY);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, title, titleLabelX, titleLabelY, ArcforgeGui.TEXT, false);
        OutputLimit.Shown limit = menu.getOutputLimit();
        if (limit != null) {
            drawOutputLimit(graphics, limit);
        } else if (showInventoryLabel()) {
            graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, ArcforgeGui.LABEL, false);
        }
        drawText(graphics);
    }

    protected boolean showInventoryLabel() { return true; }

    // x, y: the corner of a 14-wide space under the gas gauge; the square button is drawn centred in it (VENT_INSET).
    protected record GasVent(int output, int x, int y) {
        public GasVent {}
    }

    // The vent button: square, VENT_SIZE across, inset from its slot to line up under a 12-wide gauge.
    protected static final int VENT_SIZE = 12, VENT_INSET = 1;

    // Each screen places these directly below its gas gauges, using the Electrolyzer's controls.
    protected List<GasVent> gasVents() { return List.of(); }

    private boolean showVent(GasVent vent) {
        if (vent.output() >= menu.ventCount()) return false;
        Fluid fluid = menu.ventFluid(vent.output());
        return fluid == null || fluid == Fluids.EMPTY || net.zagdrath.arcforge.steam.Gases.isGas(fluid);
    }

    // The "Limited by connections" line, in warning yellow where the inventory label sits. A line too wide for the panel
    // is scaled down to fit, down to 2/3; past that the short form ("Limited: ...") is used, scaled if it must be. The
    // tooltip has the whole line.
    private void drawOutputLimit(GuiGraphicsExtractor graphics, OutputLimit.Shown limit) {
        int room = imageWidth - 2 * inventoryLabelX;
        Component line = font.width(limit.line()) * 2 <= room * 3 ? limit.line() : limit.shortLine();
        int width = font.width(line);
        if (width <= room) {
            graphics.text(font, line, inventoryLabelX, inventoryLabelY, ArcforgeGui.WARNING, false);
            return;
        }
        float scale = room / (float) width;
        graphics.pose().pushMatrix();
        graphics.pose().translate(inventoryLabelX, inventoryLabelY + (1.0F - scale) * font.lineHeight / 2.0F);
        graphics.pose().scale(scale, scale);
        graphics.text(font, line, 0, 0, ArcforgeGui.WARNING, false);
        graphics.pose().popMatrix();
    }

    private boolean isOverOutputLimit(int mouseX, int mouseY) {
        return menu.getOutputLimit() != null && ArcforgeGui.isInside(mouseX, mouseY, leftPos + inventoryLabelX, topPos + inventoryLabelY,
                imageWidth - 2 * inventoryLabelX, font.lineHeight);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractTooltip(graphics, mouseX, mouseY);
        List<Component> lines = new ArrayList<>();
        for (GasVent vent : gasVents()) {
            if (showVent(vent) && isHovering(vent.x() + VENT_INSET, vent.y(), VENT_SIZE, VENT_SIZE, mouseX, mouseY)) {
                Fluid fluid = menu.ventFluid(vent.output());
                Component name = fluid == null || fluid == Fluids.EMPTY ? Component.translatable("gui.arcforge.vent.output", vent.output() + 1)
                        : fluid.getFluidType().getDescription();
                lines.add(Component.translatable("gui.arcforge.vent.title", name));
                lines.add(Component.translatable(menu.ventEnabled(vent.output()) ? "gui.arcforge.vent.on" : "gui.arcforge.vent.off").withStyle(ChatFormatting.GRAY));
                break;
            }
        }
        if (lines.isEmpty()) addTooltip(lines, mouseX, mouseY);
        if (!lines.isEmpty() && pipetteTankAt(mouseX, mouseY) != null) {
            lines.add(Component.translatable("gui.arcforge.pipette.empty").withStyle(ChatFormatting.RED));
        }
        if (lines.isEmpty()) {
            tabs.addTooltip(lines, mouseX, mouseY);
        }
        if (lines.isEmpty() && isOverOutputLimit(mouseX, mouseY)) {
            OutputLimit.Shown limit = menu.getOutputLimit();
            if (limit != null) {
                lines.add(limit.line().copy().withColor(ArcforgeGui.WARNING));
            }
            lines.add(Component.translatable("gui.arcforge.output_limited.tooltip").withStyle(ChatFormatting.GRAY));
        }
        if (!lines.isEmpty()) {
            graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
        }
    }

    // --- Drawing helpers (x, y are the GUI's corner) ---

    // A bottom-to-top gauge cropped from the bottom so its pixel pattern stays put.
    protected void drawGauge(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, int gaugeX, int gaugeY, int value, int max) {
        drawGauge(graphics, sprite, x, y, gaugeX, gaugeY, GAUGE_H, value, max);
    }

    // The same, gaugeH tall (at most GAUGE_H), for screens with less room.
    protected void drawGauge(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, int gaugeX, int gaugeY, int gaugeH, int value, int max) {
        int height = scaled(value, max, gaugeH);
        if (height > 0) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, GAUGE_W, GAUGE_H, 0, GAUGE_H - height,
                    x + gaugeX, y + gaugeY + gaugeH - height, GAUGE_W, height);
        }
    }

    // A left-to-right bar filled to width, with the marker at its end.
    protected void drawBar(GuiGraphicsExtractor graphics, Identifier bar, Identifier marker, int x, int y, int barX, int barY, int barW, int barH, int width) {
        if (width > 0) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, bar, barW, barH, 0, 0, x + barX, y + barY, width, barH);
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, marker, x + barX + width - 1, y + barY - 1, 2, barH + 2);
        }
    }

    // The heat bar on the shared heat scale.
    protected void drawHeatBar(GuiGraphicsExtractor graphics, int x, int y, int barX, int barY, int barW, int celsius) {
        drawBar(graphics, sprite("heat_bar"), sprite("heat_marker"), x, y, barX, barY, barW, 4, HeatScale.fillWidth(barW, celsius));
    }

    // The flame: off, then lit from the bottom up to how much is left burning.
    protected void drawFlame(GuiGraphicsExtractor graphics, int x, int y, int flameX, int flameY, int left, int total) {
        drawFlame(graphics, x, y, flameX, flameY, left, total, false);
    }

    // The same, with the oxy-fuel flame (flame_oxy) when oxy is set.
    protected void drawFlame(GuiGraphicsExtractor graphics, int x, int y, int flameX, int flameY, int left, int total, boolean oxy) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("flame_off"), x + flameX, y + flameY, FLAME_SIZE, FLAME_SIZE);
        if (total > 0 && left > 0) {
            int height = Mth.ceil(FLAME_SIZE * (float) Math.min(left, total) / total);
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(oxy ? "flame_oxy" : "flame_on"), FLAME_SIZE, FLAME_SIZE, 0, FLAME_SIZE - height,
                    x + flameX, y + flameY + FLAME_SIZE - height, FLAME_SIZE, height);
        }
    }

    // A burner's flame and status tooltip on oxy-fuel: its values (with this burner's oxygen per tick), and the oxygen held.
    protected static void addOxyFuelTooltip(List<Component> lines, int oxygen, int capacity, double oxygenPerTick) {
        lines.add(Component.translatable("gui.arcforge.oxy_fuel.tooltip", ArcforgeConfig.OXY_FUEL_TEMPERATURE_BONUS.getAsInt(),
                ArcforgeGui.grouped(ArcforgeConfig.OXY_FUEL_MAX_TEMPERATURE.getAsInt()), trimmed(ArcforgeConfig.OXY_FUEL_HEAT_MULTIPLIER.getAsDouble()),
                trimmed(oxygenPerTick)).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("gui.arcforge.oxy_acetylene.tooltip", ArcforgeConfig.OXY_ACETYLENE_TEMPERATURE_BONUS.getAsInt(),
                ArcforgeGui.grouped(ArcforgeConfig.OXY_ACETYLENE_MAX_TEMPERATURE.getAsInt()),
                trimmed(ArcforgeConfig.OXY_ACETYLENE_HEAT_MULTIPLIER.getAsDouble())).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("gui.arcforge.oxygen_tank", ArcforgeGui.grouped(oxygen), ArcforgeGui.grouped(capacity)).withStyle(ChatFormatting.AQUA));
    }

    // "1.25", "0.25", "2" (up to three decimals, no trailing zeros).
    private static String trimmed(double value) {
        return String.format(java.util.Locale.ROOT, "%.3f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    // A tank: the fluid's still texture, tinted and tiled in 16px steps, clipped to the fill (the fallback
    // sprite if the fluid has no model), then the gauge marks over it.
    protected void drawFluidTank(GuiGraphicsExtractor graphics, Fluid fluid, int amount, int capacity, Identifier fallback, Identifier gauge,
            int x, int y, int tankX, int tankY, int tankW, int tankH) {
        int fill = scaled(amount, capacity, tankH);
        int left = x + tankX;
        int bottom = y + tankY + tankH;
        ArcforgeGui.drawFluid(graphics, fluid, fill, fallback, left, bottom, tankW, tankH);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, gauge, left, y + tankY, tankW, tankH);
        if (amount > 0 && fluid != Fluids.EMPTY) {
            tankAreas.add(new TankArea(left, y + tankY, tankW, tankH, fluid, amount));
        }
    }

    // --- The Pipette: carried on the cursor, a click on a tank gauge empties that tank (PipettePayload) ---

    // A tank gauge drawn this frame, in screen coordinates, with what it showed.
    private record TankArea(int x, int y, int w, int h, Fluid fluid, int amount) {}

    private final List<TankArea> tankAreas = new ArrayList<>();

    // The tank under the mouse when the Pipette is on the cursor, else null.
    private @org.jspecify.annotations.Nullable TankArea pipetteTankAt(double mouseX, double mouseY) {
        if (!menu.getCarried().is(net.zagdrath.arcforge.registry.ModItems.PIPETTE.get())) {
            return null;
        }
        for (TankArea tank : tankAreas) {
            if (mouseX >= tank.x() && mouseX < tank.x() + tank.w() && mouseY >= tank.y() && mouseY < tank.y() + tank.h()) {
                return tank;
            }
        }
        return null;
    }

    // A tank's tooltip: the fluid (or what it's for when empty) and how much there is.
    protected static void addFluidTooltip(List<Component> lines, Fluid fluid, Component emptyName, int amount, int capacity) {
        lines.add(fluid != Fluids.EMPTY ? fluid.getFluidType().getDescription() : emptyName);
        lines.add(Component.translatable("gui.arcforge.mb_stored", ArcforgeGui.grouped(amount), ArcforgeGui.grouped(capacity)).withStyle(ChatFormatting.GRAY));
    }

    // The thin Heavy Oil gauge of the steam turbines.
    protected static final int LUBE_X = 25, LUBE_Y = 19, LUBE_W = 6, LUBE_H = 50;

    // fluid: the lubricant in the tank (Heavy Oil, Seed Oil or any #arcforge:lubricants), or empty.
    protected void drawLubricant(GuiGraphicsExtractor graphics, int x, int y, Fluid fluid, int amount, int capacity) {
        drawFluidTank(graphics, fluid == Fluids.EMPTY ? ModFluids.HEAVY_OIL.get() : fluid, amount, capacity, sprite("lube_fill"), sprite("lube_gauge"),
                x, y, LUBE_X, LUBE_Y, LUBE_W, LUBE_H);
    }

    // spinUp: the spin-up multiplier, or 0 for a turbine without a rotor to spin up.
    protected static void addLubricantTooltip(List<Component> lines, Fluid fluid, int amount, int capacity, double spinUp) {
        lines.add(fluid != Fluids.EMPTY ? Component.translatable("gui.arcforge.lubricant_of", fluid.getFluidType().getDescription())
                : Component.translatable("gui.arcforge.lubricant"));
        lines.add(Component.translatable("gui.arcforge.mb_stored", ArcforgeGui.grouped(amount), ArcforgeGui.grouped(capacity)).withStyle(ChatFormatting.GRAY));
        double share = fluid == ModFluids.LUBRICANT.get() ? ArcforgeConfig.LUBRICANT_PREMIUM_BONUS.getAsDouble()
                : ArcforgeConfig.LUBRICANT_OUTPUT_BONUS.getAsDouble();
        int bonus = (int) Math.round(share * 100);
        String spin = String.format(Locale.ROOT, "%.1f", spinUp).replaceAll("\\.0$", "");
        lines.add((spinUp > 0 ? Component.translatable("gui.arcforge.lubricant.effect_spin_up", bonus, spin)
                : Component.translatable("gui.arcforge.lubricant.effect", bonus)).withStyle(amount > 0 ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY));
    }

    protected void drawLed(GuiGraphicsExtractor graphics, int x, int y, int ledX, int ledY) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, menu.getStatus().getLedSprite(machine), x + ledX, y + ledY, LED_SIZE, LED_SIZE);
    }

    // Draws a sprite over an empty slot to hint at what goes there.
    protected void ghost(GuiGraphicsExtractor graphics, Identifier sprite, boolean slotEmpty, int x, int y) {
        if (slotEmpty) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, leftPos + x, topPos + y, 16, 16);
        }
    }

    protected void textRight(GuiGraphicsExtractor graphics, Component text, int right, int y, int color) {
        graphics.text(font, text, right - font.width(text), y, color, false);
    }

    // Text cut to fit a width, ending in "…" when it doesn't.
    protected Component clipped(Component text, int width) {
        String full = text.getString();
        if (font.width(full) <= width) {
            return text;
        }
        return Component.literal(font.plainSubstrByWidth(full, width - font.width("…")) + "…");
    }

    protected static int scaled(int value, int max, int size) {
        return max <= 0 ? 0 : (int) Math.min(size, Math.round((double) value * size / max));
    }

    // --- Input ---

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        TankArea pipetted = ArcforgeGui.isPress(event) ? pipetteTankAt(event.x(), event.y()) : null;
        if (pipetted != null) {
            net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new net.zagdrath.arcforge.network.PipettePayload(menu.containerId,
                    net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(pipetted.fluid()), pipetted.amount()));
            return true;
        }
        if (ArcforgeGui.isPress(event) && menu.getCarried().isEmpty()) {
            for (GasVent vent : gasVents()) {
                if (showVent(vent) && isHovering(vent.x() + VENT_INSET, vent.y(), VENT_SIZE, VENT_SIZE, event.x(), event.y())) {
                    sendButton(net.zagdrath.arcforge.machine.GasVents.BUTTON_FIRST + vent.output());
                    ArcforgeGui.playClickSound();
                    return true;
                }
            }
        }
        if (menu.getCarried().isEmpty() && tabs.mouseClicked(event)) {
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    // Clicks on the side tabs are not "outside" the GUI, so carried items are not thrown.
    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop) {
        return super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop) && !tabs.isInside(mouseX, mouseY);
    }

    // Areas covered by side tabs, for recipe-viewer integrations (JEI/EMI) to avoid.
    public List<Rect2i> getExtraAreas() {
        return tabs.getAreas();
    }
}
