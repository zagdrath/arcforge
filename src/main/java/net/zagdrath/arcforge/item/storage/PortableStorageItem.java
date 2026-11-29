/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.item.storage;

import java.util.function.Consumer;
import java.util.function.IntUnaryOperator;
import java.util.function.ToIntFunction;

import org.jspecify.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.zagdrath.arcforge.client.gui.HeatScale;
import net.zagdrath.arcforge.conduit.ConduitTier;
import net.zagdrath.arcforge.heat.HeatBuffer;
import net.zagdrath.arcforge.registry.ModDataComponents;
import net.zagdrath.arcforge.steam.SteamGrade;

// Batteries (FE), Canisters (liquids), Gas Cartridges (gases) and Thermal Capsules (heat), in four tiers.
// Contents live in the same data components the storage blocks use as items (ENERGY, FLUID_CONTENTS,
// HEAT), so upgrading one keeps what it holds. They are filled and emptied in the item slots of the
// Energy Cell, Fluid Tank, Pressurized Cylinder and Heat Cell. Energy and fluids are exposed through the
// standard item capabilities (see ModCapabilities); heat, which has none, through the helpers here.
// A Thermal Capsule leaks like the Heat Cell of its tier while it's carried.
public class PortableStorageItem extends Item {
    public enum Kind {
        BATTERY, CANISTER, GAS_CARTRIDGE, THERMAL_CAPSULE
    }

    private static final int BATTERY_COLOR = 0xFFE5483C;
    private static final int CANISTER_FALLBACK = 0xFF3F76E4;
    private static final int GAS_FALLBACK = 0xFFDCEBF2;
    private static final int LEAK_INTERVAL = 20;

    // The client sets this to read a fluid's tint from its model, for the fill bar.
    public static ToIntFunction<FluidStack> fluidTint = stack -> -1;

    private final Kind kind;
    private final ConduitTier tier;

    public PortableStorageItem(Kind kind, ConduitTier tier, Item.Properties properties) {
        super(properties.stacksTo(1));
        this.kind = kind;
        this.tier = tier;
    }

    public Kind kind() {
        return kind;
    }

    public ConduitTier tier() {
        return tier;
    }

    public static boolean is(ItemStack stack, Kind kind) {
        return stack.getItem() instanceof PortableStorageItem item && item.kind == kind;
    }

    public int capacity() {
        return switch (kind) {
            case BATTERY -> tier.batteryCapacity();
            case CANISTER -> tier.canisterCapacity();
            case GAS_CARTRIDGE -> tier.gasCartridgeCapacity();
            case THERMAL_CAPSULE -> tier.thermalCapsuleCapacity();
        };
    }

    // Most it takes in or gives out per tick.
    public int rate() {
        return switch (kind) {
            case BATTERY -> tier.batteryRate();
            case CANISTER -> tier.canisterRate();
            case GAS_CARTRIDGE -> tier.gasCartridgeRate();
            case THERMAL_CAPSULE -> tier.thermalCapsuleRate();
        };
    }

    // How much it holds, in FE, mB or HU.
    public int amount(ItemStack stack) {
        return switch (kind) {
            case BATTERY -> stack.getOrDefault(ModDataComponents.ENERGY.get(), 0);
            case CANISTER, GAS_CARTRIDGE -> fluid(stack).getAmount();
            case THERMAL_CAPSULE -> stack.getOrDefault(ModDataComponents.HEAT.get(), 0);
        };
    }

    public static FluidStack fluid(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.FLUID_CONTENTS.get(), SimpleFluidContent.EMPTY).copy();
    }

    // --- A Canister in the hand, like a bucket ---

    // On a block with fluid storage: pours what it holds in, or fills from it, up to its rate a click (NeoForge's
    // FluidUtil, as Fluid Tanks, Reservoirs and fluid machines already do on a plain click: see MachineInteractions). A
    // machine that opens its GUI on a click gets this on a sneak-click. Anything else goes on to use(), the world's fluids.
    @Override
    public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
        net.minecraft.world.entity.player.Player player = context.getPlayer();
        if (kind != Kind.CANISTER || player == null) {
            return super.useOn(context);
        }
        net.minecraft.world.level.Level level = context.getLevel();
        net.minecraft.core.BlockPos pos = context.getClickedPos();
        var block = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Fluid.BLOCK, pos, context.getClickedFace());
        if (block == null) {
            block = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Fluid.BLOCK, pos, null);
        }
        if (block == null) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        return net.neoforged.neoforge.transfer.fluid.FluidUtil.interactWithFluidHandler(player, context.getHand(), pos, block, null)
                ? net.minecraft.world.InteractionResult.SUCCESS : net.minecraft.world.InteractionResult.FAIL;
    }

    // At the world's fluids, a bucket at a time (as a bucket would): a source block it can take is picked up; otherwise
    // (or sneaking) a bucket of what it holds is placed.
    @Override
    public net.minecraft.world.InteractionResult use(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player,
            net.minecraft.world.InteractionHand hand) {
        if (kind != Kind.CANISTER) {
            return super.use(level, player, hand);
        }
        ItemStack stack = player.getItemInHand(hand);
        var hit = getPlayerPOVHitResult(level, player, player.isShiftKeyDown() ? net.minecraft.world.level.ClipContext.Fluid.NONE
                : net.minecraft.world.level.ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        net.minecraft.core.BlockPos pos = hit.getBlockPos();
        net.minecraft.core.Direction face = hit.getDirection();
        if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos.relative(face), face, stack)) {
            return net.minecraft.world.InteractionResult.FAIL;
        }
        if (level.isClientSide()) {
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        var canister = net.neoforged.neoforge.transfer.access.ItemAccess.forPlayerInteraction(player, hand)
                .getCapability(net.neoforged.neoforge.capabilities.Capabilities.Fluid.ITEM);
        if (canister == null) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        if (!player.isShiftKeyDown() && pickUp(level, player, pos, canister)) {
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        return place(level, player, pos, face, hit, stack, canister) ? net.minecraft.world.InteractionResult.SUCCESS
                : net.minecraft.world.InteractionResult.FAIL;
    }

    // Picks up the source block at pos into the canister, if it has room for a bucket of it. Public for the GameTests.
    public static boolean pickUp(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player, net.minecraft.core.BlockPos pos,
            net.neoforged.neoforge.transfer.ResourceHandler<net.neoforged.neoforge.transfer.fluid.FluidResource> canister) {
        net.minecraft.world.level.block.state.BlockState state = level.getBlockState(pos);
        net.minecraft.world.level.material.FluidState fluidState = level.getFluidState(pos);
        if (!fluidState.isSource() || !(state.getBlock() instanceof net.minecraft.world.level.block.BucketPickup pickup)) {
            return false;
        }
        var resource = net.neoforged.neoforge.transfer.fluid.FluidResource.of(fluidState.getType());
        int bucket = net.neoforged.neoforge.fluids.FluidType.BUCKET_VOLUME;
        if (net.zagdrath.arcforge.transfer.Transactions.transact(true, tx -> canister.insert(resource, bucket, tx)) < bucket) {
            return false;
        }
        if (pickup.pickupBlock(player, level, pos, state).isEmpty()) {
            return false;
        }
        net.zagdrath.arcforge.transfer.Transactions.transact(false, tx -> canister.insert(resource, bucket, tx));
        pickup.getPickupSound(state).ifPresent(sound -> level.playSound(null, pos, sound, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F));
        level.gameEvent(player, net.minecraft.world.level.gameevent.GameEvent.FLUID_PICKUP, pos);
        return true;
    }

    // Places a bucket of what the canister holds at the block it was used on (into it, if it takes the liquid, as a
    // waterlogged block does; else beside it), through the liquid's own bucket, so it behaves as that bucket would. Public for
    // the GameTests.
    public static boolean place(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player, net.minecraft.core.BlockPos pos,
            net.minecraft.core.Direction face, net.minecraft.world.phys.BlockHitResult hit, ItemStack stack,
            net.neoforged.neoforge.transfer.ResourceHandler<net.neoforged.neoforge.transfer.fluid.FluidResource> canister) {
        FluidStack held = fluid(stack);
        int bucket = net.neoforged.neoforge.fluids.FluidType.BUCKET_VOLUME;
        if (held.getAmount() < bucket || !(held.getFluid().getBucket() instanceof net.minecraft.world.item.BucketItem bucketItem)
                || bucketItem.getContent() != held.getFluid()) {
            return false;
        }
        var resource = net.neoforged.neoforge.transfer.fluid.FluidResource.of(held.getFluid());
        if (net.zagdrath.arcforge.transfer.Transactions.transact(true, tx -> canister.extract(resource, bucket, tx)) < bucket) {
            return false;
        }
        net.minecraft.world.level.block.state.BlockState clicked = level.getBlockState(pos);
        net.minecraft.core.BlockPos at = clicked.getBlock() instanceof net.minecraft.world.level.block.LiquidBlockContainer container
                && container.canPlaceLiquid(player, level, pos, clicked, held.getFluid()) ? pos : pos.relative(face);
        if (!bucketItem.emptyContents(player, level, at, hit, null)) {
            return false;
        }
        net.zagdrath.arcforge.transfer.Transactions.transact(false, tx -> canister.extract(resource, bucket, tx));
        return true;
    }

    // A full one of this item, for the creative tab (fluid items take the fluid to fill with).
    public ItemStack filled(@Nullable FluidStack fluid) {
        ItemStack stack = new ItemStack(this);
        switch (kind) {
            case BATTERY -> stack.set(ModDataComponents.ENERGY.get(), capacity());
            case THERMAL_CAPSULE -> stack.set(ModDataComponents.HEAT.get(), capacity());
            case CANISTER, GAS_CARTRIDGE -> {
                if (fluid != null && !fluid.isEmpty()) {
                    stack.set(ModDataComponents.FLUID_CONTENTS.get(), SimpleFluidContent.copyOf(fluid.copyWithAmount(capacity())));
                }
            }
        }
        return stack;
    }

    // --- Heat (Thermal Capsules) ---

    public int temperature(ItemStack stack) {
        return temperatureAt(amount(stack));
    }

    // The temperature it would be at holding this much heat: 20°C empty up to its tier's maximum full.
    public int temperatureAt(int heat) {
        return HeatBuffer.temperature(heat, capacity(), tier.thermalCapsuleMaxTemperature());
    }

    public static void setHeat(ItemStack stack, int heat) {
        DataComponentType<Integer> component = ModDataComponents.HEAT.get();
        if (heat > 0) {
            stack.set(component, heat);
        } else {
            stack.remove(component);
        }
    }

    // How much of up to `max` HU can move from a source to a target before the source would be the
    // colder of the two: heat only flows from hot to cold. The arguments give each side's temperature
    // after `amount` has moved.
    public static int heatFlow(int max, IntUnaryOperator sourceAfter, IntUnaryOperator targetAfter) {
        if (max <= 0 || sourceAfter.applyAsInt(0) <= targetAfter.applyAsInt(0)) {
            return 0;
        }
        int low = 0, high = max;
        while (low < high) {
            int mid = low + (high - low + 1) / 2;
            if (sourceAfter.applyAsInt(mid) >= targetAfter.applyAsInt(mid)) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        return low;
    }

    // Carried capsules leak like the Heat Cell of their tier, once a second; carried canisters and cartridges let
    // tritium permeate out (see Tritium.leak; a Tritium Canister keeps it).
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (level.getGameTime() % LEAK_INTERVAL != 0) {
            return;
        }
        if (kind == Kind.CANISTER || kind == Kind.GAS_CARTRIDGE) {
            FluidStack fluid = fluid(stack);
            int lost = fluid.isEmpty() ? 0 : net.zagdrath.arcforge.fusion.Tritium.leak(level, owner.position(),
                    net.neoforged.neoforge.transfer.fluid.FluidResource.of(fluid), fluid.getAmount());
            if (lost > 0) {
                fluid.shrink(lost);
                stack.set(ModDataComponents.FLUID_CONTENTS.get(), SimpleFluidContent.copyOf(fluid));
            }
            return;
        }
        if (kind != Kind.THERMAL_CAPSULE) {
            return;
        }
        int heat = amount(stack);
        if (heat <= 0) {
            return;
        }
        double perSecond = heat * tier.heatCellLeakPercentPerMinute() / 100.0 / 60.0;
        int lost = (int) perSecond;
        // The fraction is lost now and then, so small amounts still drain away.
        if (level.getRandom().nextDouble() < perSecond - lost) {
            lost++;
        }
        if (lost > 0) {
            setHeat(stack, heat - lost);
        }
    }

    // --- Display ---

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return amount(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(Mth.clamp((float) amount(stack) / capacity(), 0.0F, 1.0F) * 13.0F);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return switch (kind) {
            case BATTERY -> BATTERY_COLOR;
            case THERMAL_CAPSULE -> HeatScale.color(temperature(stack));
            case CANISTER, GAS_CARTRIDGE -> {
                FluidStack fluid = fluid(stack);
                SteamGrade grade = fluid.isEmpty() ? null : SteamGrade.of(fluid.getFluid());
                int tint = grade != null ? grade.tint() : fluid.isEmpty() ? -1 : fluidTint.applyAsInt(fluid);
                yield tint != -1 ? tint : kind == Kind.CANISTER ? CANISTER_FALLBACK : GAS_FALLBACK;
            }
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        String amount = String.format("%,d", amount(stack));
        String capacity = String.format("%,d", capacity());
        switch (kind) {
            case BATTERY -> builder.accept(Component.translatable("gui.arcforge.fe_stored", amount, capacity).withStyle(ChatFormatting.GRAY));
            case CANISTER, GAS_CARTRIDGE -> {
                FluidStack fluid = fluid(stack);
                builder.accept(fluid.isEmpty()
                        ? Component.translatable("gui.arcforge.empty").withStyle(ChatFormatting.GRAY)
                        : Component.translatable("tooltip.arcforge.portable.fluid", fluid.getHoverName(), amount, capacity).withStyle(ChatFormatting.GRAY));
            }
            case THERMAL_CAPSULE -> {
                builder.accept(Component.translatable("gui.arcforge.hu_stored", amount, capacity).withStyle(ChatFormatting.GRAY));
                builder.accept(Component.translatable("gui.arcforge.celsius", temperature(stack)).withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
