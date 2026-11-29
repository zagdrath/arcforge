/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.compat.jade;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.zagdrath.arcforge.Arcforge;
import net.zagdrath.arcforge.block.conduit.ConduitBlock;
import net.zagdrath.arcforge.blockentity.conduit.ConduitBlockEntity;
import net.zagdrath.arcforge.conduit.ConduitType;
import net.zagdrath.arcforge.conduit.filter.FilterSettings;
import net.zagdrath.arcforge.conduit.item.ItemPacket;
import net.zagdrath.arcforge.conduit.network.ActiveConduitNetwork;
import net.zagdrath.arcforge.conduit.network.ConduitNetwork;
import net.zagdrath.arcforge.conduit.network.ConduitNetworkManager;
import net.zagdrath.arcforge.conduit.network.FluidConduitNetwork;
import snownee.jade.api.Accessor;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.fluid.JadeFluidObject;
import snownee.jade.api.view.ClientViewGroup;
import snownee.jade.api.view.EnergyView;
import snownee.jade.api.view.FluidView;
import snownee.jade.api.view.IClientExtensionProvider;
import snownee.jade.api.view.IServerExtensionProvider;
import snownee.jade.api.view.ItemView;
import snownee.jade.api.view.ViewGroup;

// What's in a conduit, through Jade's own energy, fluid and item displays: an energy conduit shows the FE
// its whole network holds, fluid and pressurized conduits the fluid or gas in theirs, and an item
// conduit the items travelling through it or waiting in it. (Thermodynamic conduits are in HeatProvider.)
public final class ConduitProviders {
    private ConduitProviders() {}

    private static @Nullable ConduitNetwork<?> network(Accessor<?> accessor) {
        return accessor instanceof BlockAccessor block && block.getLevel() instanceof ServerLevel level
                ? ConduitNetworkManager.get(level).getNetwork(block.getPosition())
                : null;
    }

    private static @Nullable ConduitBlockEntity conduit(Accessor<?> accessor) {
        return accessor instanceof BlockAccessor block && block.getBlockEntity() instanceof ConduitBlockEntity conduit ? conduit : null;
    }

    public enum Energy implements IServerExtensionProvider<EnergyView.Data>, IClientExtensionProvider<EnergyView.Data, EnergyView> {
        INSTANCE;

        @Override
        public @Nullable List<ViewGroup<EnergyView.Data>> getGroups(Accessor<?> accessor) {
            ConduitBlockEntity conduit = conduit(accessor);
            if (conduit == null || conduit.getConduitType() != ConduitType.ENERGY || !(network(accessor) instanceof ActiveConduitNetwork<?> network)) {
                return null;
            }
            return List.of(new ViewGroup<>(List.of(new EnergyView.Data(network.getStored(), network.getCapacity()))));
        }

        @Override
        public List<ClientViewGroup<EnergyView>> getClientGroups(Accessor<?> accessor, List<ViewGroup<EnergyView.Data>> groups) {
            return ClientViewGroup.map(groups, data -> EnergyView.read(data, "FE"), null);
        }

        @Override
        public Identifier getUid() {
            return Identifier.fromNamespaceAndPath(Arcforge.MODID, "conduit_energy");
        }
    }

    public enum Fluid implements IServerExtensionProvider<FluidView.Data>, IClientExtensionProvider<FluidView.Data, FluidView> {
        INSTANCE;

        @Override
        public @Nullable List<ViewGroup<FluidView.Data>> getGroups(Accessor<?> accessor) {
            ConduitBlockEntity conduit = conduit(accessor);
            if (conduit == null || (conduit.getConduitType() != ConduitType.FLUID && conduit.getConduitType() != ConduitType.GAS)
                    || !(network(accessor) instanceof FluidConduitNetwork network)) {
                return null;
            }
            JadeFluidObject fluid = network.getFluid().isEmpty() || network.getAmount() <= 0
                    ? JadeFluidObject.empty()
                    : JadeFluidObject.of(network.getFluid().getFluid(), network.getAmount());
            return List.of(new ViewGroup<>(List.of(new FluidView.Data(fluid, network.getCapacity()))));
        }

        @Override
        public List<ClientViewGroup<FluidView>> getClientGroups(Accessor<?> accessor, List<ViewGroup<FluidView.Data>> groups) {
            return ClientViewGroup.map(groups, FluidView::readDefault, null);
        }

        @Override
        public Identifier getUid() {
            return Identifier.fromNamespaceAndPath(Arcforge.MODID, "conduit_fluid");
        }
    }

    public enum Items implements IServerExtensionProvider<ItemStack>, IClientExtensionProvider<ItemStack, ItemView> {
        INSTANCE;

        @Override
        public @Nullable List<ViewGroup<ItemStack>> getGroups(Accessor<?> accessor) {
            ConduitBlockEntity conduit = conduit(accessor);
            if (conduit == null || conduit.getConduitType() != ConduitType.ITEM) {
                return null;
            }
            List<ItemStack> stacks = new ArrayList<>();
            for (ItemPacket packet : conduit.getPackets()) {
                stacks.add(packet.stack.copy());
            }
            conduit.getStoredItems().forEach(stack -> stacks.add(stack.copy()));
            return stacks.isEmpty() ? null : List.of(new ViewGroup<>(stacks));
        }

        @Override
        public List<ClientViewGroup<ItemView>> getClientGroups(Accessor<?> accessor, List<ViewGroup<ItemStack>> groups) {
            return ClientViewGroup.map(groups, ItemView::new, null);
        }

        @Override
        public Identifier getUid() {
            return Identifier.fromNamespaceAndPath(Arcforge.MODID, "conduit_items");
        }
    }

    // The conduit's tier and what it moves, e.g. "Wrought · up to 256 FE/t"; and, when a lower-tier conduit in its network
    // holds the whole network to that tier's rate (see ConduitNetworkManager), a warning with the rate it really runs at.
    public enum Info implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (accessor.getBlock() instanceof ConduitBlock conduit) {
                tooltip.add(Component.translatable("jade.arcforge.conduit_rate", conduit.getTier().getDisplayName(),
                        conduit.getTier().describeThroughput(conduit.getConduitType())));
                NetworkTier.INSTANCE.decodeFromData(accessor).ifPresent(limit -> {
                    if (limit.tier() >= 0 && limit.tier() < net.zagdrath.arcforge.conduit.ConduitTier.values().length) {
                        net.zagdrath.arcforge.conduit.ConduitTier tier = net.zagdrath.arcforge.conduit.ConduitTier.values()[limit.tier()];
                        tooltip.add(Component.translatable("jade.arcforge.conduit_network_limited", tier.getDisplayName())
                                .withStyle(net.minecraft.ChatFormatting.RED));
                        net.minecraft.core.BlockPos at = limit.at();
                        tooltip.add(Component.translatable("jade.arcforge.conduit_network_limited_at", at.getX(), at.getY(), at.getZ())
                                .withStyle(net.minecraft.ChatFormatting.RED));
                    }
                });
            }
        }

        @Override
        public Identifier getUid() {
            return Identifier.fromNamespaceAndPath(Arcforge.MODID, "conduit_info");
        }
    }

    // Info's server half: when a lower-tier conduit holds the conduit's network to its rate, that tier and where the
    // nearest conduit of it is (so it can be found: the network takes every conduit joined to it, on any branch).
    public record Limit(int tier, net.minecraft.core.BlockPos at) {
        static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, Limit> CODEC =
                net.minecraft.network.codec.StreamCodec.composite(net.minecraft.network.codec.ByteBufCodecs.VAR_INT, Limit::tier,
                        net.minecraft.core.BlockPos.STREAM_CODEC, Limit::at, Limit::new);
    }

    public enum NetworkTier implements snownee.jade.api.StreamServerDataProvider<BlockAccessor, Limit> {
        INSTANCE;

        @Override
        public @Nullable Limit streamData(BlockAccessor accessor) {
            if (!(accessor.getBlock() instanceof ConduitBlock conduit) || !(network(accessor) instanceof ConduitNetwork<?> network)
                    || network.getTier().ordinal() >= conduit.getTier().ordinal()) {
                return null;
            }
            net.minecraft.core.BlockPos looked = accessor.getPosition(), nearest = null;
            double best = Double.MAX_VALUE;
            for (net.minecraft.core.BlockPos member : network.getMembers()) {
                if (accessor.getLevel().getBlockState(member).getBlock() instanceof ConduitBlock other && other.getTier() == network.getTier()
                        && member.distSqr(looked) < best) {
                    best = member.distSqr(looked);
                    nearest = member;
                }
            }
            return nearest == null ? null : new Limit(network.getTier().ordinal(), nearest);
        }

        @Override
        public net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, Limit> streamCodec() {
            return Limit.CODEC;
        }

        @Override
        public Identifier getUid() {
            return Info.INSTANCE.getUid();
        }
    }

    // One line per Conduit Filter, e.g. "Filter North: Allowlist · Insert (3)", the side looked at first, and under a
    // filter with a redstone mode its mode and whether it's open now. Filters (and the conduit's signal) are synced with
    // the conduit (they're drawn on it), so this reads the client's copy.
    public enum Filters implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (!(accessor.getBlockEntity() instanceof ConduitBlockEntity conduit)) {
                return;
            }
            Direction looked = ConduitBlock.sideAt(accessor.getPosition(), accessor.getHitResult().getLocation());
            List<Direction> sides = new ArrayList<>(List.of(Direction.values()));
            sides.remove(looked);
            sides.addFirst(looked);
            for (Direction side : sides) {
                if (conduit.hasFilter(side)) {
                    FilterSettings settings = FilterSettings.of(conduit.getFilter(side));
                    tooltip.add(Component.translatable("jade.arcforge.conduit_filter",
                            Component.translatable("conduit_side.arcforge." + side.getSerializedName()),
                            settings.listName(), settings.flow().displayName(), settings.count()));
                    if (settings.redstone() != FilterSettings.Redstone.IGNORE) {
                        boolean open = settings.redstone().isOpen(conduit.isPowered());
                        tooltip.add(Component.translatable("jade.arcforge.conduit_filter.redstone", settings.redstone().displayName(),
                                Component.translatable(open ? "jade.arcforge.conduit_filter.open" : "jade.arcforge.conduit_filter.closed")
                                        .withStyle(open ? ChatFormatting.GREEN : ChatFormatting.RED)));
                    }
                }
            }
        }

        @Override
        public Identifier getUid() {
            return Identifier.fromNamespaceAndPath(Arcforge.MODID, "conduit_filters");
        }
    }
}
