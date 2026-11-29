/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.network;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.zagdrath.arcforge.Arcforge;
import net.zagdrath.arcforge.machine.control.MachineControls;
import net.zagdrath.arcforge.menu.machine.MachineMenu;
import net.zagdrath.arcforge.registry.ModItems;

// Client to server: the player clicked a machine GUI's tank gauge with the Pipette on the cursor. The tank showing that
// fluid (and amount, to pick between two tanks of one fluid) is emptied and its fluid destroyed (MachineControls.emptyTank).
public record PipettePayload(int containerId, Identifier fluid, int amount) implements CustomPacketPayload {
    public static final Type<PipettePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Arcforge.MODID, "pipette"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PipettePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PipettePayload::containerId,
            Identifier.STREAM_CODEC, PipettePayload::fluid,
            ByteBufCodecs.VAR_INT, PipettePayload::amount,
            PipettePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(PipettePayload payload, IPayloadContext context) {
        apply(context.player(), payload);
    }

    // Empties the tank if the player still has that machine open and the Pipette on the cursor. Returns the mB emptied.
    public static int apply(Player player, PipettePayload payload) {
        if (!(player.containerMenu instanceof MachineMenu menu) || menu.containerId != payload.containerId() || !menu.stillValid(player)
                || !menu.getCarried().is(ModItems.PIPETTE.get())) {
            return 0;
        }
        Fluid fluid = BuiltInRegistries.FLUID.getValue(payload.fluid());
        BlockEntity machine = player.level().getBlockEntity(menu.getPos());
        if (fluid == null || fluid == Fluids.EMPTY || machine == null) {
            return 0;
        }
        int emptied = MachineControls.emptyTank(machine, fluid, payload.amount());
        if (emptied > 0) {
            player.level().playSound(null, menu.getPos(), SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.6F, 1.2F);
        }
        return emptied;
    }
}
