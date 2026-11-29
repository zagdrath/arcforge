/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.blockentity.multiblock;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.CombinedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.zagdrath.arcforge.block.multiblock.ArcforgeFurnaceArrayCasingBlock;
import net.zagdrath.arcforge.conduit.ConduitType;
import net.zagdrath.arcforge.conduit.ConnectionMode;
import net.zagdrath.arcforge.config.ArcforgeConfig;
import net.zagdrath.arcforge.machine.ExperienceBank;
import net.zagdrath.arcforge.machine.MachineStatus;
import net.zagdrath.arcforge.machine.config.SideConfig;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.menu.data.WideIntContainerData;
import net.zagdrath.arcforge.menu.multiblock.ArcforgeFurnaceArrayMenu;
import net.zagdrath.arcforge.multiblock.CubeMultiblockStructure;
import net.zagdrath.arcforge.multiblock.ModelFrame;
import net.zagdrath.arcforge.multiblock.MultiblockPorts;
import net.zagdrath.arcforge.recipe.ArcforgeSmeltingRecipe;
import net.zagdrath.arcforge.recipe.MachineRecipes;
import net.zagdrath.arcforge.recipe.RecyclingRecipe;
import net.zagdrath.arcforge.registry.ModBlockEntityTypes;
import net.zagdrath.arcforge.registry.ModFluids;
import net.zagdrath.arcforge.registry.ModItems;
import net.zagdrath.arcforge.steam.ArcforgeFurnaceArrayLayout;
import net.zagdrath.arcforge.tag.ModItemTags;
import net.zagdrath.arcforge.transfer.AutomationResourceHandler;
import net.zagdrath.arcforge.transfer.fluid.FilteredFluidTank;
import net.zagdrath.arcforge.transfer.item.MachineItemHandler;
import net.zagdrath.arcforge.upgrade.UpgradeType;

// The Arcforge Furnace Array (see CubeMultiblockBlockEntity): a solid 3x3x3 electric arc furnace that runs every Arcforge
// Furnace recipe (arcforge:arcforge_smelting) by the same rules, in three lanes at once, and recycles worn metal gear
// (arcforge:recycling, see RecyclingRecipe). It runs on FE alone: the arc heats the bath towards maxHeat while it has FE
// and work (drawing heatingEnergyPerTick), and it cools by heatLossPerTick otherwise. Coal coke is only ever a recipe's
// reagent, taken from the one shared coke slot at the recipe's count (a coke block counts as nine), never burned. A lane's
// smelt progresses only while the bath is at least as hot as its recipe needs, at timeMultiplier of the recipe's time,
// drawing energyPerTick. Each lane has a metal slot, two additive slots (either way round, as the furnace's), a result slot
// and a slag slot. Oxygen (or Oxy-Acetylene) piped in boosts a smelt that starts with the furnace's oxygenPerSmelt in the
// tank, at the furnace's speed-ups. The recipes' experience is banked as Liquid Experience (ExperienceBank), given out of
// Experience faces.
public class ArcforgeFurnaceArrayBlockEntity extends CubeMultiblockBlockEntity {
    public static final int LANES = 3;
    // Per lane: metal, two additives, result, slag. Then the shared coke slot.
    public static final int METAL = 0, ADDITIVE = 1, ADDITIVE_2 = 2, RESULT = 3, SLAG = 4, LANE_SLOTS = 5;
    public static final int COKE_SLOT = LANES * LANE_SLOTS;
    public static final int MACHINE_SLOTS = COKE_SLOT + 1;
    public static final int AMBIENT_HEAT = 20;
    private static final int BLOCK_COKE = 9;
    public static final Set<UpgradeType> UPGRADES = EnumSet.of(UpgradeType.SPEED, UpgradeType.ENERGY);
    private static final List<SideMode> MODES = List.of(SideMode.NONE, SideMode.INPUT, SideMode.OUTPUT, SideMode.BYPRODUCT, SideMode.ENERGY,
            SideMode.OXYGEN, SideMode.EXPERIENCE);

    private final ResourceHandler<ItemResource> routedInput;
    private final ResourceHandler<ItemResource> resultOutput;
    private final ResourceHandler<ItemResource> slagOutput;
    private final ResourceHandler<ItemResource> automation;
    private final FilteredFluidTank oxygen;
    private final ResourceHandler<FluidResource> oxygenInput;
    private final ExperienceBank bank;
    private final ResourceHandler<FluidResource> fluidAll;
    private final ContainerData data;

    private int heat = AMBIENT_HEAT;
    // Coal coke left from a coke block broken open in the coke slot (0-8).
    private int looseCoke;
    private final int[] progress = new int[LANES];
    private final int[] total = new int[LANES];
    // The min temperature of each lane's recipe (-1: none), for the GUI's ticks.
    private final int[] laneMinHeat = { -1, -1, -1 };
    // Whether each lane's current (or next) smelt has paid for its oxygen boost, and whether in Oxy-Acetylene.
    private final boolean[] boosted = new boolean[LANES];
    private final boolean[] boostedAcetylene = new boolean[LANES];
    // Whether each lane is recycling (for the GUI), and whether the arc drew FE last tick.
    private final boolean[] recycling = new boolean[LANES];
    private boolean arcOn;

    public ArcforgeFurnaceArrayBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.ARCFORGE_FURNACE_ARRAY.get(), pos, state, MACHINE_SLOTS, ArcforgeFurnaceArrayBlockEntity::isItemValid, UPGRADES,
                new SideConfig(SideMode.INPUT, SideMode.OUTPUT, SideMode.NONE, SideMode.NONE, SideMode.ENERGY, SideMode.NONE), MODES, true,
                ArcforgeConfig.FURNACE_ARRAY_ENERGY_CAPACITY.getAsInt(), ArcforgeConfig.FURNACE_ARRAY_MAX_INPUT.getAsInt(),
                new int[] { slot(0, METAL), slot(1, METAL), slot(2, METAL) }, ArcforgeFurnaceArrayBlockEntity::isResultSlot);
        this.routedInput = new RoutedInput(slot -> false);
        this.resultOutput = new AutomationResourceHandler<>(items, slot -> false, ArcforgeFurnaceArrayBlockEntity::isResultSlot);
        this.slagOutput = new AutomationResourceHandler<>(items, slot -> false, ArcforgeFurnaceArrayBlockEntity::isSlagSlot);
        this.automation = new RoutedInput(slot -> isResultSlot(slot) || isSlagSlot(slot));
        this.oxygen = new FilteredFluidTank(ArcforgeConfig.FURNACE_ARRAY_OXYGEN_CAPACITY.getAsInt(), net.zagdrath.arcforge.heat.OxyFuel::isOxidizer,
                this::setChanged);
        this.oxygenInput = new AutomationResourceHandler<>(oxygen, index -> true, index -> false);
        this.bank = new ExperienceBank(ArcforgeConfig.FURNACE_ARRAY_EXPERIENCE_TANK.getAsInt(), this::setChanged);
        this.fluidAll = new CombinedResourceHandler<>(oxygenInput, bank.getOutput());
        this.data = new WideIntContainerData(ArcforgeFurnaceArrayMenu.DATA_VALUES) {
            @Override
            protected int getValue(int index) {
                if (index >= ArcforgeFurnaceArrayMenu.DATA_PROGRESS_FIRST && index < ArcforgeFurnaceArrayMenu.DATA_PROGRESS_FIRST + LANES) {
                    return progress[index - ArcforgeFurnaceArrayMenu.DATA_PROGRESS_FIRST];
                }
                if (index >= ArcforgeFurnaceArrayMenu.DATA_TOTAL_FIRST && index < ArcforgeFurnaceArrayMenu.DATA_TOTAL_FIRST + LANES) {
                    return total[index - ArcforgeFurnaceArrayMenu.DATA_TOTAL_FIRST];
                }
                if (index >= ArcforgeFurnaceArrayMenu.DATA_MIN_HEAT_FIRST && index < ArcforgeFurnaceArrayMenu.DATA_MIN_HEAT_FIRST + LANES) {
                    return laneMinHeat[index - ArcforgeFurnaceArrayMenu.DATA_MIN_HEAT_FIRST];
                }
                return switch (index) {
                    case ArcforgeFurnaceArrayMenu.DATA_ENERGY -> energy.getAmountAsInt();
                    case ArcforgeFurnaceArrayMenu.DATA_CAPACITY -> energy.getCapacityAsInt();
                    case ArcforgeFurnaceArrayMenu.DATA_USAGE -> usage;
                    case ArcforgeFurnaceArrayMenu.DATA_STATUS -> status.ordinal();
                    case ArcforgeFurnaceArrayMenu.DATA_REDSTONE_MODE -> redstoneMode.ordinal();
                    case ArcforgeFurnaceArrayMenu.DATA_SIDE_CONFIG -> packedSides();
                    case ArcforgeFurnaceArrayMenu.DATA_HEAT -> heat;
                    case ArcforgeFurnaceArrayMenu.DATA_MAX_HEAT -> ArcforgeConfig.FURNACE_ARRAY_MAX_HEAT.getAsInt();
                    case ArcforgeFurnaceArrayMenu.DATA_OXYGEN -> oxygen.getAmount();
                    case ArcforgeFurnaceArrayMenu.DATA_OXYGEN_CAPACITY -> oxygen.getCapacity();
                    case ArcforgeFurnaceArrayMenu.DATA_OXYGEN_KIND -> oxygen.getAmount() == 0 ? 0
                            : oxygen.getResource(0).is(ModFluids.OXY_ACETYLENE.get()) ? 2 : 1;
                    case ArcforgeFurnaceArrayMenu.DATA_XP -> bank.getAmount();
                    case ArcforgeFurnaceArrayMenu.DATA_XP_CAPACITY -> bank.getCapacity();
                    case ArcforgeFurnaceArrayMenu.DATA_LANE_FLAGS -> laneFlags();
                    case ArcforgeFurnaceArrayMenu.DATA_COKE -> cokeCount();
                    default -> 0;
                };
            }
        };
    }

    // The slot index of a lane's metal, additive, result or slag slot.
    public static int slot(int lane, int which) {
        return lane * LANE_SLOTS + which;
    }

    public static boolean isResultSlot(int slot) {
        return slot < COKE_SLOT && slot % LANE_SLOTS == RESULT;
    }

    public static boolean isSlagSlot(int slot) {
        return slot < COKE_SLOT && slot % LANE_SLOTS == SLAG;
    }

    private static boolean isInputSlot(int slot) {
        return slot == COKE_SLOT || slot < COKE_SLOT && slot % LANE_SLOTS <= ADDITIVE_2;
    }

    // Each slot takes its part of some recipe: a recipe metal or something to recycle in a metal slot, an additive in an
    // additive slot, coal coke (or its block) in the coke slot. The client passes a null level.
    public static boolean isItemValid(@Nullable Level level, int slot, ItemResource resource) {
        ItemStack stack = resource.toStack(1);
        if (slot == COKE_SLOT) {
            return isCoke(stack);
        }
        if (slot >= COKE_SLOT) {
            return false;
        }
        return switch (slot % LANE_SLOTS) {
            case METAL -> MachineRecipes.isArcforgeMetal(level, stack) || MachineRecipes.isRecyclable(level, stack);
            case ADDITIVE, ADDITIVE_2 -> MachineRecipes.isArcforgeAdditive(level, stack);
            default -> false;
        };
    }

    public static boolean isCoke(ItemStack stack) {
        return stack.is(ModItemTags.ARCFORGE_FURNACE_FUELS);
    }

    // A client-side copy of the slots, for the menu.
    public static MachineItemHandler clientItems() {
        return new MachineItemHandler(MACHINE_SLOTS, (slot, resource) -> isItemValid(null, slot, resource), UPGRADES, () -> {});
    }

    // --- Input routing ---

    // Where an item put in through an input face goes, across three lanes, never where no recipe could use it with what
    // the lane holds: coal coke to the coke slot (and what doesn't fit there to a metal slot already baking it into
    // Graphite); first onto the stacks already holding it; then a metal to the emptiest lane whose additives wait for it,
    // an additive to a lane whose metal (and other additive) some recipe makes with it, never twice in one lane; then a
    // metal to the emptiest empty lane, an additive no lane holds yet to the emptiest lane without a metal. An item that's
    // both (Silica Dust) is a metal in a lane already holding it as one, an additive in a lane holding another metal,
    // else a metal. Empty: nowhere.
    private int[] routeSlots(ItemResource resource) {
        ItemStack stack = resource.toStack(1);
        if (isCoke(stack)) {
            List<Integer> slots = new ArrayList<>(List.of(COKE_SLOT));
            for (int lane = 0; lane < LANES; lane++) {
                if (MachineRecipes.isArcforgeMetal(level, stack) && ItemStack.isSameItemSameComponents(items.getStack(slot(lane, METAL)), stack)) {
                    slots.add(slot(lane, METAL));
                }
            }
            return slots.stream().mapToInt(Integer::intValue).toArray();
        }
        boolean metal = MachineRecipes.isArcforgeMetal(level, stack) || MachineRecipes.isRecyclable(level, stack);
        boolean additive = MachineRecipes.isArcforgeAdditive(level, stack);
        List<Integer> slots = new ArrayList<>();
        boolean heldAsAdditive = false;
        // Topping up: the stacks already holding it.
        for (int lane = 0; lane < LANES; lane++) {
            if (metal && ItemStack.isSameItemSameComponents(items.getStack(slot(lane, METAL)), stack)) {
                slots.add(slot(lane, METAL));
            }
            for (int which : new int[] { ADDITIVE, ADDITIVE_2 }) {
                if (additive && ItemStack.isSameItemSameComponents(items.getStack(slot(lane, which)), stack)) {
                    slots.add(slot(lane, which));
                    heldAsAdditive = true;
                }
            }
        }
        // A lane waiting for it: an additive for its metal, a metal for its additives.
        if (additive) {
            for (int lane = 0; lane < LANES; lane++) {
                ItemStack held = items.getStack(slot(lane, METAL));
                int free = freeAdditiveSlot(lane, stack);
                if (!held.isEmpty() && !ItemStack.isSameItemSameComponents(held, stack) && free >= 0 && !slots.contains(free)) {
                    slots.add(free);
                }
            }
        }
        if (metal) {
            for (int lane : emptiestLanes()) {
                ItemStack a = items.getStack(slot(lane, ADDITIVE)), b = items.getStack(slot(lane, ADDITIVE_2));
                if (items.getStack(slot(lane, METAL)).isEmpty() && !(a.isEmpty() && b.isEmpty())
                        && MachineRecipes.arcforgeCouldMake(level, stack, a, b)) {
                    slots.add(slot(lane, METAL));
                }
            }
            // Else a lane of its own.
            for (int lane : emptiestLanes()) {
                if (isEmptyLane(lane)) {
                    slots.add(slot(lane, METAL));
                }
            }
        }
        if (additive && !metal && !heldAsAdditive) {
            for (int lane : emptiestLanes()) {
                int free = freeAdditiveSlot(lane, stack);
                if (items.getStack(slot(lane, METAL)).isEmpty() && free >= 0 && !slots.contains(free)) {
                    slots.add(free);
                    break;
                }
            }
        }
        return slots.stream().mapToInt(Integer::intValue).toArray();
    }

    // A free additive slot of the lane that could take this additive (some recipe makes the lane's metal, if any, with it
    // and its other additive, if any), or -1.
    private int freeAdditiveSlot(int lane, ItemStack stack) {
        ItemStack metal = items.getStack(slot(lane, METAL));
        ItemStack a = items.getStack(slot(lane, ADDITIVE)), b = items.getStack(slot(lane, ADDITIVE_2));
        if (a.isEmpty() && MachineRecipes.arcforgeCouldMake(level, metal, stack, b)) {
            return slot(lane, ADDITIVE);
        }
        if (b.isEmpty() && MachineRecipes.arcforgeCouldMake(level, metal, a, stack)) {
            return slot(lane, ADDITIVE_2);
        }
        return -1;
    }

    private boolean isEmptyLane(int lane) {
        for (int which = METAL; which <= ADDITIVE_2; which++) {
            if (!items.getStack(slot(lane, which)).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    // The lanes, those holding the fewest items first.
    private int[] emptiestLanes() {
        Integer[] order = { 0, 1, 2 };
        java.util.Arrays.sort(order, java.util.Comparator.comparingInt(lane -> {
            int count = 0;
            for (int which = METAL; which <= ADDITIVE_2; which++) {
                count += items.getStack(slot(lane, which)).getCount();
            }
            return count;
        }));
        return java.util.Arrays.stream(order).mapToInt(Integer::intValue).toArray();
    }

    // Input faces: an insert without a slot goes where routeSlots says, filling each in turn; into a slot as it allows.
    private final class RoutedInput extends AutomationResourceHandler<ItemResource> {
        RoutedInput(java.util.function.IntPredicate canExtract) {
            super(items, ArcforgeFurnaceArrayBlockEntity::isInputSlot, canExtract);
        }

        @Override
        public int insert(ItemResource resource, int amount, TransactionContext transaction) {
            int inserted = 0;
            for (int slot : routeSlots(resource)) {
                if (inserted >= amount) {
                    break;
                }
                inserted += insert(slot, resource, amount - inserted, transaction);
            }
            return inserted;
        }
    }

    // --- Coke (only ever a reagent) ---

    // How many coal coke the coke slot holds, counting nine a block and the loose coke of one broken open.
    public int cokeCount() {
        ItemStack slot = items.getStack(COKE_SLOT);
        return looseCoke + (slot.is(ModItemTags.COAL_COKE_BLOCKS) ? slot.getCount() * BLOCK_COKE : slot.getCount());
    }

    private void takeCoke() {
        ItemStack slot = items.getStack(COKE_SLOT);
        if (looseCoke == 0 && slot.is(ModItemTags.COAL_COKE_BLOCKS)) {
            items.setStack(COKE_SLOT, slot.copyWithCount(slot.getCount() - 1));
            looseCoke = BLOCK_COKE;
        }
        if (looseCoke > 0) {
            looseCoke--;
            setChanged();
        } else if (!slot.isEmpty()) {
            items.setStack(COKE_SLOT, slot.copyWithCount(slot.getCount() - 1));
        }
    }

    // --- Running ---

    // What a lane would make now: an Arcforge smelt or a recycling, its products, its heat, time and coke.
    private record Plan(@Nullable ArcforgeSmeltingRecipe smelt, @Nullable RecyclingRecipe recycle, List<ItemStack> products, int minHeat, int time,
            int coke, float experience) {}

    private @Nullable Plan plan(ServerLevel level, int lane) {
        ItemStack metal = items.getStack(slot(lane, METAL));
        if (metal.isEmpty()) {
            return null;
        }
        ItemStack a = items.getStack(slot(lane, ADDITIVE)), b = items.getStack(slot(lane, ADDITIVE_2));
        Optional<RecipeHolder<ArcforgeSmeltingRecipe>> smelt = MachineRecipes.arcforgeSmelting(level, metal, a, b);
        if (smelt.isPresent()) {
            ArcforgeSmeltingRecipe recipe = smelt.get().value();
            List<ItemStack> products = new ArrayList<>(List.of(recipe.result().create()));
            recipe.byproduct().ifPresent(byproduct -> products.add(byproduct.create()));
            return new Plan(recipe, null, products, recipe.minHeat(), recipe.time(), recipe.coke(), recipe.experience());
        }
        if (!a.isEmpty() || !b.isEmpty()) {
            return null;
        }
        Optional<RecipeHolder<RecyclingRecipe>> recycle = MachineRecipes.recycling(level, metal);
        if (recycle.isEmpty()) {
            return null;
        }
        RecyclingRecipe recipe = recycle.get().value();
        return new Plan(null, recipe, recycledProducts(recipe, metal), recipe.minHeat(), recipe.time(), 0, 0.0F);
    }

    // What recycling this item gives: its whole results, the rest as nuggets, one Slag if nothing's left, and the
    // recipe's by-product. Enchantments are lost.
    public static List<ItemStack> recycledProducts(RecyclingRecipe recipe, ItemStack item) {
        RecyclingRecipe.Return back = recipe.returnFor(item);
        List<ItemStack> products = new ArrayList<>();
        if (back.whole() > 0) {
            products.add(recipe.result().create().copyWithCount(back.whole() * recipe.result().count()));
        }
        if (back.nuggets() > 0) {
            recipe.nugget().ifPresent(nugget -> products.add(nugget.create().copyWithCount(back.nuggets())));
        }
        if (back.wornOut()) {
            products.add(new ItemStack(ModItems.SLAG.get()));
        }
        recipe.byproduct().ifPresent(byproduct -> products.add(byproduct.create()));
        return products;
    }

    // Where each product goes (its result slot first, else its slag slot), or null when they don't all fit.
    private int @Nullable [] placement(int lane, List<ItemStack> products) {
        int result = slot(lane, RESULT), slag = slot(lane, SLAG);
        ItemStack[] slots = { items.getStack(result).copy(), items.getStack(slag).copy() };
        int[] where = new int[products.size()];
        for (int i = 0; i < products.size(); i++) {
            ItemStack product = products.get(i);
            // A smelt's first product is its result, the rest its slag; recycling's metal tries the result slot first.
            int[] order = i == 0 ? new int[] { 0, 1 } : new int[] { 1, 0 };
            int chosen = -1;
            for (int k : order) {
                ItemStack held = slots[k];
                if (held.isEmpty() || ItemStack.isSameItemSameComponents(held, product) && held.getCount() + product.getCount() <= held.getMaxStackSize()) {
                    chosen = k;
                    break;
                }
            }
            if (chosen < 0) {
                return null;
            }
            slots[chosen] = slots[chosen].isEmpty() ? product.copy() : slots[chosen].copyWithCount(slots[chosen].getCount() + product.getCount());
            where[i] = chosen == 0 ? result : slag;
        }
        return where;
    }

    // FE/t per working lane: Speed draws it faster, Energy cuts it.
    public int energyPerTick() {
        return (int) Math.ceil(ArcforgeConfig.FURNACE_ARRAY_ENERGY_PER_TICK.getAsInt() * speedMultiplier()
                * UpgradeType.energyCostMultiplier(upgrades(UpgradeType.ENERGY)));
    }

    // FE/t the arc draws to heat the bath (Energy upgrades cut it).
    public int heatingEnergyPerTick() {
        return (int) Math.ceil(ArcforgeConfig.FURNACE_ARRAY_HEATING_ENERGY.getAsInt() * UpgradeType.energyCostMultiplier(upgrades(UpgradeType.ENERGY)));
    }

    // Ticks a lane's smelt takes: the recipe's time times timeMultiplier, divided by Speed and by the oxygen speed-up.
    private int timeFor(int lane, Plan plan) {
        double speed = speedMultiplier() * (boosted[lane] ? oxygenSpeed(lane) : 1.0);
        return Math.max(1, (int) Math.ceil(plan.time() * ArcforgeConfig.FURNACE_ARRAY_TIME_MULTIPLIER.getAsDouble() / speed));
    }

    private double oxygenSpeed(int lane) {
        return boostedAcetylene[lane] ? ArcforgeConfig.FURNACE_OXY_ACETYLENE_SPEED.getAsDouble() : ArcforgeConfig.FURNACE_OXYGEN_SPEED.getAsDouble();
    }

    // Pays for a lane's starting smelt's boost, if there's enough oxygen (the Arcforge Furnace's oxygenPerSmelt).
    private void boostWithOxygen(int lane) {
        int needed = ArcforgeConfig.FURNACE_OXYGEN_PER_SMELT.getAsInt();
        if (oxygen.getAmount() < needed) {
            return;
        }
        boostedAcetylene[lane] = oxygen.getResource(0).is(ModFluids.OXY_ACETYLENE.get());
        try (Transaction tx = Transaction.openRoot()) {
            oxygen.extract(0, oxygen.getResource(0), needed, tx);
            tx.commit();
        }
        boosted[lane] = true;
    }

    @Override
    protected CubeMultiblockStructure<?> structure() {
        return ArcforgeFurnaceArrayCasingBlock.STRUCTURE;
    }

    @Override
    public void serverTick(ServerLevel level, BlockPos pos, BlockState state) {
        tickPorts(level);
        if (!isFormed()) {
            return;
        }
        usage = 0;
        // The Energy bay takes in what the arc and the three lanes draw at full speed, Speed upgrades and all.
        energy.fitDraw((int) Math.min(Integer.MAX_VALUE, (long) LANES * energyPerTick() + heatingEnergyPerTick()));
        int previousHeat = heat;
        boolean enabled = canRun(level);
        Plan[] plans = new Plan[LANES];
        int[][] placements = new int[LANES][];
        boolean anyWork = false, full = false, missing = false;
        // Coke is shared: each lane in turn keeps back what its recipe needs.
        int coke = cokeCount();
        for (int lane = 0; lane < LANES; lane++) {
            Plan plan = enabled ? plan(level, lane) : null;
            laneMinHeat[lane] = plan != null ? plan.minHeat() : -1;
            recycling[lane] = plan != null && plan.recycle() != null;
            if (plan == null) {
                missing |= enabled && !items.getStack(slot(lane, METAL)).isEmpty();
                continue;
            }
            int[] where = placement(lane, plan.products());
            if (where == null) {
                full = true;
                continue;
            }
            if (coke < plan.coke()) {
                missing = true;
                continue;
            }
            coke -= plan.coke();
            plans[lane] = plan;
            placements[lane] = where;
            anyWork = true;
        }

        // The arc: heats while there's work and FE, holds at maxHeat, cools otherwise.
        int maxHeat = ArcforgeConfig.FURNACE_ARRAY_MAX_HEAT.getAsInt();
        boolean heating = false;
        if (anyWork && heat < maxHeat) {
            int cost = heatingEnergyPerTick();
            if (energy.consume(cost)) {
                heat = Math.min(maxHeat, heat + ArcforgeConfig.FURNACE_ARRAY_HEAT_GAIN.getAsInt());
                usage += cost;
                heating = true;
            }
        }
        if (!anyWork || !heating && heat < maxHeat) {
            heat = Math.max(AMBIENT_HEAT, heat - ArcforgeConfig.FURNACE_ARRAY_HEAT_LOSS.getAsInt());
        }

        boolean working = false, noPower = anyWork && !heating && heat < maxHeat, tooCold = false;
        for (int lane = 0; lane < LANES; lane++) {
            Plan plan = plans[lane];
            if (plan == null) {
                progress[lane] = 0;
                total[lane] = 0;
                continue;
            }
            if (heat < plan.minHeat()) {
                tooCold = true;
                total[lane] = timeFor(lane, plan);
                continue;
            }
            if (progress[lane] == 0 && !boosted[lane]) {
                boostWithOxygen(lane);
            }
            total[lane] = timeFor(lane, plan);
            int cost = energyPerTick();
            if (!energy.consume(cost)) {
                noPower = true;
                continue;
            }
            usage += cost;
            working = true;
            if (++progress[lane] >= total[lane]) {
                finish(lane, plan, placements[lane]);
                progress[lane] = 0;
                boosted[lane] = false;
            }
        }
        arcOn = heating || working;
        if (!enabled) {
            status = stoppedStatus();
        } else if (working) {
            status = MachineStatus.SMELTING;
        } else if (noPower) {
            status = MachineStatus.NO_POWER;
        } else if (tooCold) {
            status = MachineStatus.HEATING;
        } else if (full) {
            status = MachineStatus.OUTPUT_FULL;
        } else if (missing) {
            status = MachineStatus.MISSING_ITEMS;
        } else {
            status = MachineStatus.IDLE;
        }
        setLit(arcOn);
        if (heat != previousHeat || working) {
            setChanged();
        }
        if (level.getGameTime() % ArcforgeConfig.MULTIBLOCK_PUSH_INTERVAL.getAsInt() == 0) {
            pushOutputs(level);
        }
    }

    private void finish(int lane, Plan plan, int[] where) {
        int used = 0;
        ItemStack metal = items.getStack(slot(lane, METAL));
        ArcforgeSmeltingRecipe smelt = plan.smelt();
        if (smelt != null) {
            boolean swapped = smelt.swapped(new ArcforgeSmeltingRecipe.Input(metal, items.getStack(slot(lane, ADDITIVE)), items.getStack(slot(lane, ADDITIVE_2))));
            take(slot(lane, METAL), smelt.metal().count());
            used += smelt.metal().count();
            int first = slot(lane, swapped ? ADDITIVE_2 : ADDITIVE), second = slot(lane, swapped ? ADDITIVE : ADDITIVE_2);
            used += smelt.additive().map(additive -> {
                take(first, additive.count());
                return additive.count();
            }).orElse(0);
            used += smelt.additive2().map(additive -> {
                take(second, additive.count());
                return additive.count();
            }).orElse(0);
        } else {
            take(slot(lane, METAL), 1);
            used++;
        }
        for (int i = 0; i < plan.coke(); i++) {
            takeCoke();
        }
        used += plan.coke();
        List<ItemStack> made = new ArrayList<>();
        for (int i = 0; i < plan.products().size(); i++) {
            ItemStack product = plan.products().get(i).copy();
            made.add(product.copy());
            ItemStack held = items.getStack(where[i]);
            items.setStack(where[i], held.isEmpty() ? product : held.copyWithCount(held.getCount() + product.getCount()));
        }
        if (plan.experience() > 0) {
            bank.bank(plan.experience());
        }
        controlState.completed(made, List.of(), used, boosted[lane] ? ArcforgeConfig.FURNACE_OXYGEN_PER_SMELT.getAsInt() : 0);
    }

    private void take(int slot, int count) {
        ItemStack stack = items.getStack(slot);
        items.setStack(slot, stack.copyWithCount(Math.max(0, stack.getCount() - count)));
    }

    private int laneFlags() {
        int flags = 0;
        for (int lane = 0; lane < LANES; lane++) {
            flags |= (boosted[lane] ? 1 : 0) << lane;
            flags |= (recycling[lane] ? 1 : 0) << (lane + 3);
        }
        return flags | (arcOn ? 1 << 6 : 0);
    }

    // --- Getters (the GUI, Jade, the machine control API and the GameTests) ---

    public int getHeat() {
        return heat;
    }

    // For tests: skip the warm-up.
    public void setHeat(int celsius) {
        heat = Math.max(AMBIENT_HEAT, Math.min(ArcforgeConfig.FURNACE_ARRAY_MAX_HEAT.getAsInt(), celsius));
        setChanged();
    }

    public int getProgress(int lane) {
        return progress[lane];
    }

    public int getTotal(int lane) {
        return total[lane];
    }

    public boolean isBoosted(int lane) {
        return boosted[lane];
    }

    // How many lanes are smelting or recycling now (at heat, with FE).
    public int workingLanes() {
        int count = 0;
        for (int lane = 0; lane < LANES; lane++) {
            count += progress[lane] > 0 ? 1 : 0;
        }
        return count;
    }

    public boolean isArcOn() {
        return arcOn;
    }

    public FilteredFluidTank getOxygen() {
        return oxygen;
    }

    public ExperienceBank getBank() {
        return bank;
    }

    // --- Ports: a new array's on the model's fitted spots (see ArcforgeFurnaceArrayLayout) ---

    // The model's frame: u from the back to the front (the facing), x across (see ModelFrame).
    public ModelFrame frame() {
        return ModelFrame.toward(getStructureFacing(), 3, 3, 3);
    }

    @Override
    public Map<BlockPos, MultiblockPorts.DefaultPort> defaultPorts(Level level) {
        ModelFrame frame = frame();
        BlockPos min = getMinCorner();
        Map<BlockPos, MultiblockPorts.DefaultPort> ports = new LinkedHashMap<>();
        for (ArcforgeFurnaceArrayLayout.Spot spot : ArcforgeFurnaceArrayLayout.Spot.values()) {
            if (spot.defaultMode == null) {
                continue;
            }
            SideMode mode = SideMode.valueOf(spot.defaultMode);
            float[] world = frame.worldPoint((spot.x + 0.5F) * 16.0F, (spot.y + 0.5F) * 16.0F, (spot.u + 0.5F) * 16.0F);
            BlockPos pos = min.offset((int) Math.floor(world[0] / 16.0F), (int) Math.floor(world[1] / 16.0F), (int) Math.floor(world[2] / 16.0F));
            ports.putIfAbsent(pos, new MultiblockPorts.DefaultPort(mode, worldFace(frame, spot.nx, spot.ny, spot.nu)));
        }
        return ports;
    }

    // A face in the model's frame {x, y, u} as a world direction (the inverse of ModelFrame.frameNormal).
    public static Direction worldFace(ModelFrame frame, int nx, int ny, int nu) {
        if (ny != 0) {
            return ny > 0 ? Direction.UP : Direction.DOWN;
        }
        int fx = frame.flip() ? -nx : nx, fu = frame.flip() ? -nu : nu;
        int sx = frame.alongX() ? fu : fx, sz = frame.alongX() ? -fx : fu;
        return sx > 0 ? Direction.EAST : sx < 0 ? Direction.WEST : sz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    // --- Capabilities ---

    @Override
    public @Nullable ResourceHandler<ItemResource> getItemHandler(@Nullable SideMode mode) {
        if (mode == null) {
            return automation;
        }
        return switch (mode) {
            case INPUT -> routedInput;
            case OUTPUT -> resultOutput;
            case BYPRODUCT -> slagOutput;
            default -> null;
        };
    }

    // Oxygen faces fill the oxygen tank; Experience faces give the banked Liquid Experience. Unsided, both.
    @Override
    public @Nullable ResourceHandler<FluidResource> getFluidHandler(@Nullable SideMode mode) {
        if (mode == null) {
            return fluidAll;
        }
        return switch (mode) {
            case OXYGEN -> oxygenInput;
            case EXPERIENCE -> bank.getOutput();
            default -> null;
        };
    }

    @Override
    public ConnectionMode getConduitConnection(SideMode mode, ConduitType type) {
        return switch (type) {
            case ITEM -> mode == SideMode.INPUT ? ConnectionMode.INPUT : mode == SideMode.OUTPUT || mode == SideMode.BYPRODUCT ? ConnectionMode.OUTPUT
                    : ConnectionMode.NONE;
            case ENERGY -> mode == SideMode.ENERGY ? ConnectionMode.INPUT : ConnectionMode.NONE;
            case GAS -> mode == SideMode.OXYGEN ? ConnectionMode.INPUT : ConnectionMode.NONE;
            case FLUID -> mode == SideMode.EXPERIENCE ? ConnectionMode.OUTPUT : mode == SideMode.OXYGEN ? ConnectionMode.INPUT : ConnectionMode.NONE;
            case THERMAL -> ConnectionMode.NONE;
        };
    }

    // The centre broken: the loose coke of a broken-open block drops with the slots.
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && looseCoke > 0) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(ModItems.COAL_COKE.get(), looseCoke));
            looseCoke = 0;
        }
    }

    // --- Saving ---

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        heat = input.getIntOr("heat", AMBIENT_HEAT);
        looseCoke = input.getIntOr("loose_coke", 0);
        arcOn = input.getBooleanOr("arc", false);
        int lane = 0;
        for (ValueInput entry : input.childrenListOrEmpty("lanes")) {
            if (lane < LANES) {
                progress[lane] = entry.getIntOr("progress", 0);
                total[lane] = entry.getIntOr("total", 0);
                boosted[lane] = entry.getBooleanOr("boosted", false);
                boostedAcetylene[lane] = entry.getBooleanOr("boosted_acetylene", false);
                lane++;
            }
        }
        oxygen.deserialize(input.childOrEmpty("oxygen"));
        bank.deserialize(input);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("heat", heat);
        output.putInt("loose_coke", looseCoke);
        output.putBoolean("arc", arcOn);
        ValueOutput.ValueOutputList list = output.childrenList("lanes");
        for (int lane = 0; lane < LANES; lane++) {
            ValueOutput entry = list.addChild();
            entry.putInt("progress", progress[lane]);
            entry.putInt("total", total[lane]);
            entry.putBoolean("boosted", boosted[lane]);
            entry.putBoolean("boosted_acetylene", boostedAcetylene[lane]);
        }
        oxygen.serialize(output.child("oxygen"));
        bank.serialize(output);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.arcforge.arcforge_furnace_array");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ArcforgeFurnaceArrayMenu(containerId, inventory, worldPosition, items, data);
    }
}
