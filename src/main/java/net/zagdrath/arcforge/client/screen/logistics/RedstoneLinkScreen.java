/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.client.screen.logistics;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zagdrath.arcforge.Arcforge;
import net.zagdrath.arcforge.client.gui.ArcforgeGui;
import net.zagdrath.arcforge.menu.logistics.RedstoneLinkMenu;
import net.zagdrath.arcforge.network.QuantumFrequencyPayload;
import net.zagdrath.arcforge.network.QuantumStatePayload;
import net.zagdrath.arcforge.quantum.Frequency;

// A Redstone Link's screen (176x166, no inventory), the Quantum Tunnel's frequency list in miniature: the channel it's
// on; a name field with a public / private toggle and a Create button (puts the Link on that channel, making it if it's
// new); the channels the viewer may use (click one to switch, x to delete one you made; a padlock marks private ones,
// with their owner); a read-out of the channel's strength, this Link's own signal and how many senders and receivers are
// on it; and the Link's mode button and a Delete button for the channel it's on.
public class RedstoneLinkScreen extends AbstractContainerScreen<RedstoneLinkMenu> {
    private static final Identifier BACKGROUND = Identifier.fromNamespaceAndPath(Arcforge.MODID, "textures/gui/container/redstone_link.png");
    private static final Identifier BUTTON = ArcforgeGui.widget("button");
    private static final Identifier BUTTON_HOVER = ArcforgeGui.widget("button_hover");
    private static final Identifier BUTTON_DISABLED = ArcforgeGui.widget("button_disabled");
    private static final Identifier REMOVE = ArcforgeGui.widget("icon_remove");
    private static final int WIDTH = 176, HEIGHT = 166;
    private static final int ERROR_COLOR = 0xFFFF6A5A, SIGNAL_COLOR = 0xFFFF8577;
    private static final long ERROR_MILLIS = 3_000;
    private static final int CURRENT_Y = 18;
    private static final int FIELD_X = 10, FIELD_Y = 33, FIELD_W = 88;
    private static final int TOGGLE_X = 103, CREATE_X = 126, WIDE_W = 42, BUTTONS_Y = 27, BUTTON_SIZE = 20;
    private static final int LIST_X = 8, LIST_Y = 52, LIST_W = 161, ROW_H = 11, ROWS = 5, DELETE_SIZE = 9;
    private static final int READOUT_X = 11, READOUT_RIGHT = 165, LINE_1 = 116, LINE_2 = 127;
    private static final int MODE_X = 7, MODE_W = 90, DELETE_X = 126, BOTTOM_Y = 140;

    private @Nullable EditBox name;
    private boolean makePrivate;
    private int scroll;
    private String shownError = "";
    private long errorUntil;
    private @Nullable QuantumStatePayload seen;

    public RedstoneLinkScreen(RedstoneLinkMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
    }

    private QuantumStatePayload state() {
        QuantumStatePayload latest = QuantumStatePayload.latest;
        return latest.containerId() == menu.containerId ? latest : new QuantumStatePayload(menu.containerId, Optional.empty(), List.of(), "");
    }

    private void send(QuantumFrequencyPayload.Action action, String channel, Optional<java.util.UUID> owner) {
        ClientPacketDistributor.sendToServer(new QuantumFrequencyPayload(menu.containerId, action, channel, owner));
        ArcforgeGui.playClickSound();
    }

    @Override
    protected void init() {
        super.init();
        titleLabelX = (imageWidth - font.width(title)) / 2;
        titleLabelY = 6;
        name = new EditBox(font, leftPos + FIELD_X, topPos + FIELD_Y, FIELD_W, 10, Component.translatable("gui.arcforge.redstone_link.name_hint"));
        name.setBordered(false);
        name.setMaxLength(Frequency.MAX_NAME_LENGTH);
        name.setHint(Component.translatable("gui.arcforge.redstone_link.name_hint").withStyle(ChatFormatting.DARK_GRAY));
        addRenderableWidget(name);
    }

    // Puts the Link on the typed channel (made if it's new): private to the viewer when the toggle says so.
    private void create() {
        if (name != null && !name.getValue().isBlank()) {
            send(QuantumFrequencyPayload.Action.CREATE, name.getValue().trim(),
                    makePrivate && minecraft != null && minecraft.player != null ? Optional.of(minecraft.player.getUUID()) : Optional.empty());
            name.setValue("");
        }
    }

    // The channel it's on, if the viewer may delete it.
    private Optional<QuantumStatePayload.Entry> deletable() {
        return state().current().filter(QuantumStatePayload.Entry::deletable);
    }

    @Override
    public void containerTick() {
        super.containerTick();
        QuantumStatePayload state = state();
        if (state != seen) {
            seen = state;
            if (!state.error().isEmpty()) {
                shownError = state.error();
                errorUntil = Util.getMillis() + ERROR_MILLIS;
            }
        }
        scroll = Math.min(scroll, Math.max(0, state.frequencies().size() - ROWS));
    }

    // --- Drawing ---

    private void button(GuiGraphicsExtractor graphics, int bx, int by, int w, boolean enabled, int mouseX, int mouseY) {
        boolean hovered = ArcforgeGui.isInside(mouseX, mouseY, leftPos + bx, topPos + by, w, BUTTON_SIZE);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, !enabled ? BUTTON_DISABLED : hovered ? BUTTON_HOVER : BUTTON, leftPos + bx, topPos + by, w,
                BUTTON_SIZE);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, x, y, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        button(graphics, TOGGLE_X, BUTTONS_Y, BUTTON_SIZE, true, mouseX, mouseY);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ArcforgeGui.widget(makePrivate ? "security_private" : "security_public"),
                x + TOGGLE_X + 2, y + BUTTONS_Y + 2, 16, 16);
        button(graphics, CREATE_X, BUTTONS_Y, WIDE_W, name != null && !name.getValue().isBlank(), mouseX, mouseY);
        button(graphics, MODE_X, BOTTOM_Y, MODE_W, true, mouseX, mouseY);
        button(graphics, DELETE_X, BOTTOM_Y, WIDE_W, deletable().isPresent(), mouseX, mouseY);
        // The list: the current channel outlined, a padlock on private ones, x on those the viewer may delete.
        QuantumStatePayload state = state();
        List<QuantumStatePayload.Entry> list = state.frequencies();
        for (int row = 0; row < ROWS && scroll + row < list.size(); row++) {
            QuantumStatePayload.Entry entry = list.get(scroll + row);
            int rowY = y + LIST_Y + row * ROW_H;
            boolean current = state.current().map(entry::is).orElse(false);
            if (current) {
                graphics.outline(x + LIST_X, rowY, LIST_W - 1, ROW_H, ArcforgeGui.ACCENT);
            } else if (ArcforgeGui.isInside(mouseX, mouseY, x + LIST_X, rowY, LIST_W - DELETE_SIZE - 4, ROW_H)) {
                graphics.fill(x + LIST_X, rowY, x + LIST_X + LIST_W - 1, rowY + ROW_H, 0x18FFFFFF);
            }
            if (entry.isPrivate()) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ArcforgeGui.widget("security_private"), x + LIST_X + 2, rowY + 1, 9, 9);
            }
            if (entry.deletable()) {
                int deleteX = x + LIST_X + LIST_W - DELETE_SIZE - 3;
                boolean hovered = ArcforgeGui.isInside(mouseX, mouseY, deleteX, rowY + 1, DELETE_SIZE, DELETE_SIZE);
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, hovered ? BUTTON_HOVER : BUTTON, deleteX, rowY + 1, DELETE_SIZE, DELETE_SIZE);
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, REMOVE, deleteX + 1, rowY + 2, 7, 7);
            }
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, title, titleLabelX, titleLabelY, ArcforgeGui.TEXT, false);
        QuantumStatePayload state = state();
        // The channel it's on, or an error for a few seconds after a refused request.
        Component current;
        int color;
        if (!shownError.isEmpty() && Util.getMillis() < errorUntil) {
            current = Component.translatable(shownError);
            color = ERROR_COLOR;
        } else if (state.current().isPresent()) {
            current = Component.literal(state.current().get().name());
            color = menu.isLinked() ? ArcforgeGui.ACCENT : ERROR_COLOR;
        } else {
            current = Component.translatable("gui.arcforge.redstone_link.none");
            color = ArcforgeGui.LABEL;
        }
        Component label = Component.translatable("gui.arcforge.redstone_link.channel");
        graphics.text(font, label, 8, CURRENT_Y, ArcforgeGui.LABEL, false);
        Component shown = clipped(current, 160 - font.width(label) - 4);
        graphics.text(font, shown, 168 - font.width(shown), CURRENT_Y, color, false);
        centred(graphics, Component.translatable("gui.arcforge.redstone_link.create"), CREATE_X, WIDE_W, BUTTONS_Y + 6, ArcforgeGui.TEXT);
        // List rows: name, then the owner of a private one.
        List<QuantumStatePayload.Entry> list = state.frequencies();
        if (list.isEmpty()) {
            graphics.text(font, Component.translatable("gui.arcforge.redstone_link.empty_list"), LIST_X + 4, LIST_Y + 2, ArcforgeGui.LABEL, false);
        }
        for (int row = 0; row < ROWS && scroll + row < list.size(); row++) {
            QuantumStatePayload.Entry entry = list.get(scroll + row);
            int rowY = LIST_Y + row * ROW_H + 2;
            int nameX = LIST_X + 13;
            int right = LIST_X + LIST_W - DELETE_SIZE - 6;
            Component owner = entry.isPrivate() ? Component.literal(entry.creatorName()) : Component.empty();
            int ownerWidth = entry.isPrivate() ? Math.min(50, font.width(owner)) : 0;
            graphics.text(font, clipped(Component.literal(entry.name()), right - nameX - ownerWidth - 4), nameX, rowY, ArcforgeGui.TEXT, false);
            if (entry.isPrivate()) {
                Component clippedOwner = clipped(owner, 50);
                graphics.text(font, clippedOwner, right - font.width(clippedOwner), rowY, ArcforgeGui.LABEL, false);
            }
        }
        // The read-out: the channel's strength and its senders, this Link's own signal and the receivers.
        int strength = menu.value(RedstoneLinkMenu.DATA_STRENGTH), power = menu.value(RedstoneLinkMenu.DATA_POWER);
        readout(graphics, LINE_1, Component.translatable("gui.arcforge.redstone_link.strength"), strength,
                Component.translatable("gui.arcforge.redstone_link.senders", menu.value(RedstoneLinkMenu.DATA_SENDERS)));
        readout(graphics, LINE_2, Component.translatable(menu.isSender() ? "gui.arcforge.redstone_link.sending" : "gui.arcforge.redstone_link.output"),
                power, Component.translatable("gui.arcforge.redstone_link.receivers", menu.value(RedstoneLinkMenu.DATA_RECEIVERS)));
        // The mode button: its arrow and name; the Delete button.
        Component mode = Component.translatable(menu.isSender() ? "gui.arcforge.redstone_link.mode_sender" : "gui.arcforge.redstone_link.mode_receiver");
        centred(graphics, mode, MODE_X, MODE_W, BOTTOM_Y + 6, ArcforgeGui.TEXT);
        centred(graphics, Component.translatable("gui.arcforge.redstone_link.delete"), DELETE_X, WIDE_W, BOTTOM_Y + 6,
                deletable().isPresent() ? ArcforgeGui.TEXT : ArcforgeGui.LABEL);
    }

    // label: value (signal red above 0) on the left, other on the right.
    private void readout(GuiGraphicsExtractor graphics, int lineY, Component label, int value, Component other) {
        graphics.text(font, label, READOUT_X, lineY, ArcforgeGui.LABEL, false);
        graphics.text(font, Component.literal(Integer.toString(value)), READOUT_X + font.width(label) + 4, lineY,
                value > 0 ? SIGNAL_COLOR : ArcforgeGui.TEXT, false);
        graphics.text(font, other, READOUT_RIGHT - font.width(other), lineY, ArcforgeGui.TEXT, false);
    }

    private void centred(GuiGraphicsExtractor graphics, Component text, int x, int w, int textY, int color) {
        Component shown = clipped(text, w - 4);
        graphics.text(font, shown, x + (w - font.width(shown)) / 2, textY, color, false);
    }

    private Component clipped(Component text, int width) {
        String full = text.getString();
        if (font.width(full) <= width) {
            return text;
        }
        return Component.literal(font.plainSubstrByWidth(full, Math.max(0, width - font.width("…"))) + "…");
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractTooltip(graphics, mouseX, mouseY);
        List<Component> lines = new ArrayList<>();
        int x = leftPos, y = topPos;
        if (ArcforgeGui.isInside(mouseX, mouseY, x + TOGGLE_X, y + BUTTONS_Y, BUTTON_SIZE, BUTTON_SIZE)) {
            lines.add(Component.translatable(makePrivate ? "gui.arcforge.redstone_link.private" : "gui.arcforge.redstone_link.public"));
            lines.add(Component.translatable(makePrivate ? "gui.arcforge.redstone_link.private.tooltip" : "gui.arcforge.redstone_link.public.tooltip")
                    .withStyle(ChatFormatting.GRAY));
        } else if (ArcforgeGui.isInside(mouseX, mouseY, x + CREATE_X, y + BUTTONS_Y, WIDE_W, BUTTON_SIZE)) {
            lines.add(Component.translatable("gui.arcforge.redstone_link.create.tooltip"));
        } else if (ArcforgeGui.isInside(mouseX, mouseY, x + MODE_X, y + BOTTOM_Y, MODE_W, BUTTON_SIZE)) {
            lines.add(Component.translatable(menu.isSender() ? "gui.arcforge.redstone_link.sender" : "gui.arcforge.redstone_link.receiver"));
            lines.add(Component.translatable(menu.isSender() ? "gui.arcforge.redstone_link.sender.tooltip" : "gui.arcforge.redstone_link.receiver.tooltip")
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("gui.arcforge.redstone_link.mode.tooltip").withStyle(ChatFormatting.DARK_GRAY));
        } else if (ArcforgeGui.isInside(mouseX, mouseY, x + DELETE_X, y + BOTTOM_Y, WIDE_W, BUTTON_SIZE)) {
            deletable().ifPresentOrElse(entry -> {
                lines.add(Component.translatable("gui.arcforge.redstone_link.delete.named", entry.name()));
                lines.add(Component.translatable("gui.arcforge.redstone_link.delete.tooltip").withStyle(ChatFormatting.RED));
            }, () -> lines.add(Component.translatable("gui.arcforge.redstone_link.delete.none").withStyle(ChatFormatting.GRAY)));
        }
        List<QuantumStatePayload.Entry> list = state().frequencies();
        for (int row = 0; row < ROWS && scroll + row < list.size(); row++) {
            QuantumStatePayload.Entry entry = list.get(scroll + row);
            int rowY = y + LIST_Y + row * ROW_H;
            if (entry.deletable() && ArcforgeGui.isInside(mouseX, mouseY, x + LIST_X + LIST_W - DELETE_SIZE - 3, rowY + 1, DELETE_SIZE, DELETE_SIZE)) {
                lines.add(Component.translatable("gui.arcforge.redstone_link.delete.named", entry.name()));
                lines.add(Component.translatable("gui.arcforge.redstone_link.delete.tooltip").withStyle(ChatFormatting.RED));
            } else if (ArcforgeGui.isInside(mouseX, mouseY, x + LIST_X, rowY, LIST_W, ROW_H)) {
                lines.add(Component.literal(entry.name()));
                lines.add(Component.translatable(entry.isPrivate() ? "gui.arcforge.redstone_link.private_of" : "gui.arcforge.redstone_link.public_by",
                        entry.creatorName()).withStyle(ChatFormatting.GRAY));
            }
        }
        if (!lines.isEmpty()) {
            graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
        }
    }

    // --- Input ---

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (ArcforgeGui.isPress(event)) {
            int x = leftPos, y = topPos;
            if (ArcforgeGui.isInside(event.x(), event.y(), x + TOGGLE_X, y + BUTTONS_Y, BUTTON_SIZE, BUTTON_SIZE)) {
                makePrivate = !makePrivate;
                ArcforgeGui.playClickSound();
                return true;
            }
            if (ArcforgeGui.isInside(event.x(), event.y(), x + CREATE_X, y + BUTTONS_Y, WIDE_W, BUTTON_SIZE)) {
                create();
                return true;
            }
            if (ArcforgeGui.isInside(event.x(), event.y(), x + MODE_X, y + BOTTOM_Y, MODE_W, BUTTON_SIZE)) {
                if (minecraft != null && minecraft.gameMode != null) {
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, RedstoneLinkMenu.BUTTON_MODE);
                }
                ArcforgeGui.playClickSound();
                return true;
            }
            if (ArcforgeGui.isInside(event.x(), event.y(), x + DELETE_X, y + BOTTOM_Y, WIDE_W, BUTTON_SIZE)) {
                deletable().ifPresent(entry -> send(QuantumFrequencyPayload.Action.DELETE, entry.name(), entry.owner()));
                return true;
            }
            QuantumStatePayload state = state();
            List<QuantumStatePayload.Entry> list = state.frequencies();
            for (int row = 0; row < ROWS && scroll + row < list.size(); row++) {
                QuantumStatePayload.Entry entry = list.get(scroll + row);
                int rowY = y + LIST_Y + row * ROW_H;
                if (entry.deletable() && ArcforgeGui.isInside(event.x(), event.y(), x + LIST_X + LIST_W - DELETE_SIZE - 3, rowY + 1, DELETE_SIZE, DELETE_SIZE)) {
                    send(QuantumFrequencyPayload.Action.DELETE, entry.name(), entry.owner());
                    return true;
                }
                if (ArcforgeGui.isInside(event.x(), event.y(), x + LIST_X, rowY, LIST_W, ROW_H)) {
                    boolean current = state.current().map(entry::is).orElse(false);
                    send(current ? QuantumFrequencyPayload.Action.CLEAR : QuantumFrequencyPayload.Action.SELECT, entry.name(), entry.owner());
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (ArcforgeGui.isInside(mouseX, mouseY, leftPos + LIST_X, topPos + LIST_Y, LIST_W, ROWS * ROW_H)) {
            scroll = Math.clamp(scroll - (int) Math.signum(scrollY), 0, Math.max(0, state().frequencies().size() - ROWS));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    // Enter creates; while typing, the inventory key types instead of closing the screen.
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (name != null && name.isFocused()) {
            if (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER) {
                create();
                return true;
            }
            if (event.key() != InputConstants.KEY_ESCAPE) {
                return name.keyPressed(event) || name.canConsumeInput() || super.keyPressed(event);
            }
        }
        return super.keyPressed(event);
    }
}
