package com.cultivera.cvera.machine;

import com.cultivera.cvera.SaveTags;
import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.catalog.Profiles;
import com.cultivera.cvera.compat.optional.Quarantine;
import com.cultivera.cvera.ports.FaceRoutes;
import com.cultivera.cvera.ports.FaceRoutes.Channel;
import com.cultivera.cvera.power.MachinePower;
import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.content.ProcessingUpgrades;
import com.machinera.mhera.content.UpgradeIds;
import com.machinera.mhera.energy.graph.EnergyGraph.Ports;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.machinera.mhera.logistics.FluidContents;
import com.machinera.mhera.logistics.FluidContentsProvider;
import com.machinera.mhera.platform.CapabilityFacade.Face;
import com.machinera.mhera.power.EraMachineSupport;
import com.machinera.mhera.power.EuBuffer;
import com.machinera.mhera.power.FeItems;
import com.machinera.mhera.power.WorldPowerPort;
import com.machinera.mhera.world.MachineAutomation;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Server-owned inventory, FE endpoint and transaction coordinator for one physical machine. */
public final class MachineNode extends MachineHost
        implements WorldPowerPort, EuBuffer, FluidContentsProvider, MenuProvider {
    final MachineLayout layout;
    final List<Integer> ingredients;
    final int holdingSlot;
    final int vesselSlot;
    final SimpleContainer inventory;
    final MachineTank[] tanks;
    final MachineInput input = new MachineInput(this);
    final MachineBatch batch = new MachineBatch(this);
    final MachinePower energy = new MachinePower();
    final FaceRoutes routes;
    private final EraMachineSupport support = new EraMachineSupport();
    private long lastTick = Long.MIN_VALUE;
    private MachineNode lastPartner;
    private CompoundTag isolated;

    /** Missing optional content is retained as one opaque, non-operational payload. */
    public boolean isolated() {
        return isolated != null;
    }

    int mode, redstone;
    int batches = 1;
    String filter = "";
    boolean preset;
    MachineStatus status = MachineStatus.IDLE;

    MachineNode(BlockPos pos, BlockState state) {
        super(pos, state);
        layout = ((MachineBlock) state.getBlock()).layout;
        ingredients = layout.group("ingredient");
        holdingSlot = layout.group("holding").stream().findFirst().orElse(-1);
        vesselSlot = layout.group("dish").stream().findFirst().orElse(-1);
        routes = new FaceRoutes(layout);
        inventory =
                new SimpleContainer(layout.kitchen() ? layout.materials() : layout.size()) {
                    @Override
                    public void setChanged() {
                        super.setChanged();
                        MachineNode.this.changed();
                    }
                };
        tanks =
                layout.tanks().stream()
                        .map(t -> new MachineTank(t.capacity()))
                        .toArray(MachineTank[]::new);
    }

    void changed() {
        batch.dirty();
        setChanged();
    }

    private boolean electrical() {
        return !isolated()
                && !layout.passive()
                && !layout.kitchen()
                && spec().supply().receivesFe();
    }

    private Profiles.Machine spec() {
        return Catalogs.active().machines().get("cvera:" + layout.path());
    }

    MachineNode partner() {
        if ((!layout.kitchen() && !layout.base()) || level == null || isRemoved() || isolated())
            return null;
        BlockPos paired = layout.base() ? worldPosition.above() : worldPosition.below();
        if (level.hasChunkAt(paired)
                && level.getBlockEntity(paired) instanceof MachineNode other
                && !other.isRemoved()
                && !other.isolated()
                && (layout.base() ? other.layout.kitchen() : other.layout.base())) return other;
        return null;
    }

    MachineNode work() {
        var other = layout.base() ? partner() : null;
        return other == null ? this : other;
    }

    MachineNode supply() {
        return layout.kitchen() ? partner() : this;
    }

    @Override
    public BlockEntity accessController() {
        return layout.kitchen() ? partner() : null;
    }

    @Override
    public void visitAccessPorts(ServerLevel server, Consumer<BlockEntity> visitor) {
        var other = partner();
        if (other != null) visitor.accept(other);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        lastTick = Long.MIN_VALUE;
        if (electrical() && level instanceof ServerLevel) support.connect(this);
    }

    @Override
    public void onChunkUnloaded() {
        support.disconnect(this);
        lastPartner = null;
        super.onChunkUnloaded();
    }

    @Override
    public void setRemoved() {
        support.disconnect(this);
        lastPartner = null;
        super.setRemoved();
    }

    void refresh() {
        MachineAccess.refresh(this);
        if (electrical() && level instanceof ServerLevel) {
            support.disconnect(this);
            support.connect(this);
        }
    }

    @Override
    public boolean ranThisTick(ServerLevel server) {
        return support.ranThisTick(this, server);
    }

    @Override
    public Ports energyPorts() {
        var faces = EnumSet.noneOf(Face.class);
        if (electrical())
            for (int i = 0; i < 6; i++) {
                var side = MachineAccess.worldSide(MachineAccess.front(this), i);
                if (routes.get(Channel.POWER, i) == 1 && (!layout.base() || side != Direction.UP))
                    faces.add(Face.valueOf(side.name()));
            }
        return new Ports(faces, Set.of(), false);
    }

    private List<ItemStack> upgrades() {
        if (!electrical()) return List.of();
        var list = new ArrayList<ItemStack>(4);
        for (int i = 1; i <= 4; i++) {
            var s = inventory.getItem(layout.battery() + i);
            if (!s.isEmpty()) list.add(s);
        }
        return list;
    }

    ProcessingUpgrades.Stats stats(int duration, int draw) {
        var stacks = upgrades();
        var installed = EraMachineSupport.upgrades(stacks);
        if (draw < 0 || draw * Math.pow(1.6, installed.overclockers()) > Integer.MAX_VALUE)
            throw new IllegalArgumentException("Cultivera batch exceeds supported FE/t");
        return EraMachineSupport.stats(Math.max(1, duration), draw, spec().reserve(), 1, stacks);
    }

    long baseCapacity() {
        if (!electrical()) return 0;
        return MachinePower.capacity(
                spec().reserve(), 0, 0, EraMachineSupport.upgrades(upgrades()).storage());
    }

    long batchCapacity(ProcessingUpgrades.Stats stats) {
        long normal =
                MachinePower.capacity(baseCapacity(), stats.duration(), stats.energyPerTick(), 0);
        return stats.capacity() == Integer.MAX_VALUE
                ? Math.max(normal, stats.capacity())
                : Math.max(stats.capacity(), stats.energyPerTick());
    }

    long capacity() {
        if (!electrical()) return 0;
        var job = work();
        if (job.batch.busy()) return job.batch.capacity(baseCapacity());
        try {
            return batchCapacity(stats(job.spec().ticks(), job.spec().fePerTick()));
        } catch (IllegalArgumentException | ArithmeticException invalid) {
            return baseCapacity();
        }
    }

    @Override
    public long maxReceive() {
        if (!electrical()) return 0;
        var job = work();
        return EraMachineSupport.upgrades(upgrades())
                .inputLimit(job.batch.basePower(job.spec().fePerTick()));
    }

    @Override
    public long maxExtract() {
        return 0;
    }

    @Override
    public long feStored() {
        return energy.stored();
    }

    @Override
    public long feCapacity() {
        return Math.max(feStored(), capacity());
    }

    @Override
    public Reading bufferedEu() {
        return EraMachineSupport.bufferedEu(feStored(), feCapacity());
    }

    @Override
    public long receiveFe(long offered, boolean simulate) {
        if (offered <= 0 || !electrical() || isRemoved()) return 0;
        // FeTransfer has already reserved the shared port allowance. The battery
        // slot can instead reserve one whole disposable cell in a single step.
        long cap = capacity();
        if (simulate) return Math.min(offered, energy.space(cap));
        long moved = energy.receive(offered, cap);
        if (moved > 0) setChanged();
        return moved;
    }

    @Override
    public double receive(double offered) {
        return Double.isFinite(offered)
                ? receiveFe(Math.min((long) offered, maxReceive()), false)
                : 0;
    }

    @Override
    public List<FluidContents> fluidContents() {
        var result = new ArrayList<FluidContents>();
        for (var tank : tanks)
            result.add(
                    tank.amount() == 0
                            ? FluidContents.empty(tank.capacity)
                            : new FluidContents(
                                    WorkshopPlatform.previewFluid(
                                            WorkshopPlatform.previewFluidId(tank.id())),
                                    tank.amount(),
                                    tank.capacity));
        return List.copyOf(result);
    }

    /** Server tick entry. The bottom half alone advances a paired kitchen. */
    public void tick(ServerLevel server) {
        advance(server, server.getGameTime());
    }

    void advance(ServerLevel server, long time) {
        if (isRemoved()
                || isolated()
                || server != level
                || time == lastTick
                || server.getBlockEntity(worldPosition) != this) return;
        var other = partner();
        if (other != lastPartner) {
            lastPartner = other;
            MachineAccess.refresh(this);
        }
        if (layout.kitchen()) {
            if (other == null) {
                status = MachineStatus.DETACHED;
                active(false);
            }
            return;
        }
        lastTick = time;
        if (electrical()) {
            support.connect(this);
            support.markTicked(server);
        }
        var job = work();
        if (job != this) {
            if (job.lastTick == time) return;
            job.lastTick = time;
        }
        var installed = upgrades();
        if (electrical()) {
            var stack = inventory.getItem(layout.battery());
            if (!stack.isEmpty()) {
                com.machinera.mhera.power.FeTransfer.discharge(this, stack, maxReceive());
            }
        }
        boolean paused =
                redstone != 1
                        && (EraMachineSupport.isRedstoneSuppressed(server, worldPosition, installed)
                                ^ (redstone == 2));
        boolean operating = false;
        if (paused) job.status = MachineStatus.REDSTONE;
        else if (job.layout.base()) job.status = MachineStatus.DETACHED;
        else operating = job.batch.run(this, Catalogs.active().generation());
        if (!paused && !installed.isEmpty()) {
            MachineTransfers.apply(this, server, installed);
            if (job != this) MachineTransfers.apply(job, server, installed);
        }
        active(operating);
        if (job != this) job.active(operating);
    }

    private void active(boolean value) {
        var current = getBlockState();
        if (current.getValue(MachineBlock.ACTIVE) != value)
            level.setBlockAndUpdate(worldPosition, current.setValue(MachineBlock.ACTIVE, value));
    }

    MachineStatus missing() {
        if (preset && selectedPreset() == null) return MachineStatus.INVALID;
        if (layout.path().equals("electric_board") && inventory.getItem(1).isEmpty())
            return MachineStatus.NEED_TOOL;
        if (holdingSlot >= 0 && !inventory.getItem(holdingSlot).isEmpty())
            return !batch.dish.isEmpty() && !same(batch.dish, inventory.getItem(vesselSlot))
                    ? MachineStatus.NEED_DISH
                    : MachineStatus.BLOCKED;
        if (layout.path().equals("organic_chamber") && amount(0) < 250)
            return MachineStatus.NEED_WATER;
        if (mode == 2
                && (layout.path().equals("organic_chamber")
                        || layout.path().equals("soil_enricher"))) return MachineStatus.NEED_BOOST;
        return MachineRecipes.missing(input);
    }

    /** Number of paid ticks in the current operation. */
    public int progress() {
        return work().batch.progress();
    }

    /** Total number of ticks in the live operation, including the paired appliance. */
    public int duration() {
        return work().batch.duration;
    }

    /** Number of fully completed rounds in a sealed barrel. */
    public int grade() {
        return work().batch.grade();
    }

    /** Read-only process state for tooltips and query integrations. */
    public MachineStatus status() {
        return isolated() ? MachineStatus.INVALID : work().status;
    }

    /** Non-mutating view of one of this machine's own physical slots. */
    public ItemStack item(int slot) {
        return inventory.getItem(slot).copy();
    }

    /** Validated single-slot insertion. Returns the unaccepted remainder. */
    public ItemStack put(int slot, ItemStack stack) {
        return insert(slot, stack, false);
    }

    /** Current preselected recipe ID. An empty ID means ordinary slot-based operation. */
    public String presetId() {
        return preset ? filter : "";
    }

    java.util.Map<String, MachinePreset> presets() {
        return level instanceof ServerLevel server
                ? MachineRecipes.presets(server, layout)
                : java.util.Map.of();
    }

    MachinePreset selectedPreset() {
        return preset ? presets().get(filter) : null;
    }

    /**
     * Select a server recipe before loading the buffer, or clear it with an empty ID. Call on the
     * server thread after checking the caller's access. Never discards a paid batch or food.
     */
    public boolean selectPreset(String id) {
        if (!(level instanceof ServerLevel)
                || isRemoved()
                || isolated()
                || !layout.hasPresets()
                || batch.busy()
                || id == null
                || !id.isEmpty() && !presets().containsKey(id)) return false;
        if (holdingSlot >= 0 && !inventory.getItem(holdingSlot).isEmpty()) return false;
        filter = id;
        preset = !id.isEmpty();
        changed();
        return true;
    }

    // A locked pot can require the same ingredient in multiple distinct slots. A pipe may
    // repeatedly offer a whole stack to the first matching slot. Accept only that slot's share.
    int portion(int slot, ItemStack stack) {
        if (preset || holdingSlot < 0 || filter.isEmpty() || !ingredients.contains(slot))
            return stack.getCount();
        int matched = 0, total = stack.getCount();
        for (int other : ingredients) {
            var stored = inventory.getItem(other);
            if (!stored.isEmpty() && !same(stored, stack) || !accepts(other, stack)) continue;
            matched++;
            total += stored.getCount();
        }
        if (matched <= 1) return stack.getCount();
        return Math.min(
                stack.getCount(),
                Math.max(0, (total + matched - 1) / matched - inventory.getItem(slot).getCount()));
    }

    int itemLimit(int slot, ItemStack stack) {
        var spec = layout.slots().get(slot);
        int physical = Math.min(spec.limit(), stack.getMaxStackSize());
        if (!spec.input() || stack.isEmpty() || spec.role().equals("dish") || preset)
            return physical;
        return Math.max(
                0,
                Math.min(
                        physical,
                        MachineRecipes.forLayout(layout)
                                .inputLimit(input, slot, spec.role(), stack)));
    }

    ItemStack insert(int slot, ItemStack stack, boolean simulate) {
        if (!accepts(slot, stack)) return stack;
        var current = inventory.getItem(slot);
        if (!current.isEmpty() && !same(stack, current)) return stack;
        int take = Math.min(portion(slot, stack), itemLimit(slot, stack) - current.getCount());
        if (take <= 0) return stack;
        if (!simulate) {
            var result = stack.copy();
            result.setCount(current.getCount() + take);
            inventory.setItem(slot, result);
        }
        var rest = stack.copy();
        rest.shrink(take);
        return rest;
    }

    ItemStack extract(int slot, int count, boolean simulate) {
        if (count <= 0 || batch.locksItem(slot)) return ItemStack.EMPTY;
        return simulate ? item(slot).split(count) : inventory.removeItem(slot, count);
    }

    boolean accepts(int slot, ItemStack stack) {
        if (isRemoved()
                || isolated()
                || slot < 0
                || slot >= inventory.getContainerSize()
                || stack.isEmpty()
                || batch.sealed()) return false;
        var spec = layout.slots().get(slot);
        if (spec.output() || spec.role().equals("holding")) return false;
        if (batch.locksItem(slot) && !same(stack, inventory.getItem(slot))) return false;
        if (preset && spec.input()) {
            var selected = selectedPreset();
            try {
                return selected != null && selected.accepts(this, slot, stack);
            } catch (RuntimeException | LinkageError error) {
                MachineRecipes.failed(filter, "preset admission", error);
                return false;
            }
        }
        return switch (spec.role()) {
            case "battery" -> FeItems.canDischarge(stack);
            case "upgrade" -> upgrade(stack);
            case "dish" ->
                    batch.dish.isEmpty()
                            ? MachineRecipes.forLayout(layout).accepts(input, slot, "dish", stack)
                            : same(stack, batch.dish);
            default -> MachineRecipes.forLayout(layout).accepts(input, slot, spec.role(), stack);
        };
    }

    private boolean upgrade(ItemStack stack) {
        var key = MachineAutomation.id(stack);
        return ProcessingUpgrades.accepts(key)
                || key.equals(UpgradeIds.REDSTONE_INVERTER)
                || key.equals(UpgradeIds.FLUID_PULLING)
                        && layout.tanks().stream().anyMatch(MachineLayout.Tank::input)
                || key.equals(UpgradeIds.FLUID_EJECTOR)
                        && layout.tanks().stream().anyMatch(t -> !t.input());
    }

    /** Current fluid registry key, empty for an unused tank. */
    public String fluid(int tank) {
        return tanks[tank].id();
    }

    /** Current millibuckets in a physical tank. */
    public int amount(int tank) {
        return tanks[tank].amount();
    }

    boolean acceptsFluid(int tank, String id) {
        if (isRemoved()
                || isolated()
                || batch.sealed()
                || id == null
                || id.isBlank()
                || tank < 0
                || tank >= tanks.length) return false;
        var info = layout.tanks().get(tank);
        return info.input()
                && (amount(tank) == 0 || fluid(tank).equals(id))
                && MachineRecipes.forLayout(layout).acceptsFluid(info.role(), id);
    }

    /**
     * Simulates or commits delivery to an input reservoir. Rejects unregistered or mixed liquids.
     */
    public int fill(int tank, String id, int mb, boolean simulate) {
        if (!acceptsFluid(tank, id) || WorkshopPlatform.fluid(id, 1).isEmpty()) return 0;
        if (layout.passive()) mb = Math.min(mb, 1000 * batches - amount(tank));
        int moved = tanks[tank].fill(id, mb, simulate);
        if (!simulate && moved > 0) changed();
        return moved;
    }

    boolean canDrain(int tank, boolean manual) {
        if (layout.tanks().get(tank).input()) return manual && !batch.locksTank(tank);
        return !layout.passive() || batch.canPour();
    }

    int drain(int tank, int mb, boolean simulate) {
        int moved = tanks[tank].drain(mb, simulate);
        if (!simulate && moved > 0) {
            if (batch.sealed()) batch.open();
            changed();
        }
        return moved;
    }

    private boolean accessible(Direction face) {
        return !isRemoved()
                && !isolated()
                && level != null
                && (!layout.kitchen()
                        || face != null && partner() != null && face != Direction.DOWN)
                && (!layout.base() || face != null && partner() != null && face != Direction.UP);
    }

    private int local(Direction face) {
        if (face == null) return -1;
        var front = MachineAccess.front(this);
        for (int i = 0; i < 6; i++) if (MachineAccess.worldSide(front, i) == face) return i;
        throw new IllegalArgumentException("Unknown face");
    }

    boolean itemPort(Direction face, int slot, boolean input) {
        if (!accessible(face) || slot < 0) return false;
        var job = work();
        if (slot >= job.layout.materials()) return false;
        var spec = job.layout.slots().get(slot);
        return (input ? spec.input() : spec.output())
                && job.routes.allows(Channel.ITEM, local(face), spec.role(), input);
    }

    boolean allowsItems(Direction face) {
        for (int i = 0; i < work().layout.materials(); i++)
            if (itemPort(face, i, true) || itemPort(face, i, false)) return true;
        return false;
    }

    boolean fluidPort(Direction face, int tank) {
        var spec = layout.tanks().get(tank);
        return accessible(face)
                && routes.allows(Channel.FLUID, local(face), spec.role(), spec.input());
    }

    boolean allowsFluids(Direction face) {
        for (int i = 0; i < tanks.length; i++) if (fluidPort(face, i)) return true;
        return false;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.cvera." + layout.path());
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return isolated() ? null : new MachineMenu(id, inventory, this, layout);
    }

    void dropInventory() {
        if (isolated()) return;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (!layout.slots().get(slot).role().equals("holding"))
                Block.popResource(level, worldPosition, inventory.removeItemNoUpdate(slot));
        }
    }

    void writeCarry(ItemStack stack) {
        if (isolated()) {
            stack.setCount(1);
            MachineHost.carry(stack, isolated.copy());
            return;
        }
        var data = new CompoundTag();
        if (layout.passive() && (batch.sealed() || amount(0) > 0 || amount(1) > 0)) {
            data = saveMachine(this::encode);
            data.remove("inventory");
        } else if (holdingSlot >= 0 && !inventory.getItem(holdingSlot).isEmpty()) {
            data.put("holding", encode(inventory.getItem(holdingSlot)));
            if (!batch.dish.isEmpty()) data.put("serving", encode(batch.dish));
        }
        if (!data.isEmpty()) {
            stack.setCount(1);
            MachineHost.carry(stack, data);
        }
    }

    void restoreCarry(ItemStack stack) {
        var data = MachineHost.readCarry(stack);
        if (data.isEmpty()) return;
        if (layout.path().equals(SaveTags.getString(data, "machine"))) {
            loadMachine(data, this::decode);
        } else if (holdingSlot >= 0 && data.contains("holding")) {
            if (Quarantine.unavailable(data)) {
                isolated = data.copy();
                changed();
                return;
            }
            inventory.setItem(holdingSlot, decode(SaveTags.getCompound(data, "holding")));
            if (data.contains("serving"))
                batch.dish = decode(SaveTags.getCompound(data, "serving"));
        }
        changed();
    }

    CompoundTag saveMachine(Function<ItemStack, CompoundTag> encode) {
        if (isolated()) return isolated.copy();
        var data = new CompoundTag();
        data.putInt("version", 2);
        data.putString("machine", layout.path());
        data.putInt("mode", mode);
        data.putInt("batches", batches);
        data.putInt("redstone", redstone);
        data.putString("filter", filter);
        if (preset) data.putBoolean("preset", true);
        data.putLong("fe", energy.stored());
        for (var channel : Channel.values()) data.putInt(channel.name(), routes.packed(channel));
        var items = new CompoundTag();
        for (int i = 0; i < inventory.getContainerSize(); i++)
            if (!inventory.getItem(i).isEmpty())
                items.put(Integer.toString(i), encode.apply(inventory.getItem(i)));
        data.put("inventory", items);
        for (int t = 0; t < tanks.length; t++) {
            data.putString("fluid" + t, fluid(t));
            data.putInt("amount" + t, amount(t));
        }
        batch.save(data, encode);
        return data;
    }

    private static CompoundTag restoreEthanol(CompoundTag data) {
        boolean tank = "cvera:ethanol".equals(SaveTags.getString(data, "fluid1"));
        boolean batch =
                "cvera:ethanol"
                        .equals(
                                SaveTags.getString(
                                        SaveTags.getCompound(data, "signature"), "output1"));
        if (!tank && !batch) return data;
        var current = data.copy();
        if (tank) current.putString("fluid1", "mhera:ethanol");
        if (batch) SaveTags.getCompound(current, "signature").putString("output1", "mhera:ethanol");
        return current;
    }

    void loadMachine(CompoundTag data, Function<CompoundTag, ItemStack> decode) {
        if (data.isEmpty()) return;
        // A saved rectifier uses plain IDs for both its output tank and pending batch.
        // Upgrade these before checking for absent optional fluids or resuming the recipe.
        if (layout.path().equals("rectifier")) data = restoreEthanol(data);
        if (!data.contains("machine") && holdingSlot >= 0 && data.contains("holding")) {
            if (Quarantine.unavailable(data)) {
                isolated = data.copy();
                return;
            }
            isolated = null;
            inventory.setItem(holdingSlot, decode.apply(SaveTags.getCompound(data, "holding")));
            if (data.contains("serving"))
                batch.dish = decode.apply(SaveTags.getCompound(data, "serving"));
            return;
        }
        if (!layout.path().equals(SaveTags.getString(data, "machine"))
                || Quarantine.unavailable(data)) {
            isolated = data.copy();
            return;
        }
        isolated = null;
        mode = Math.max(0, Math.min(layout.modes() - 1, SaveTags.getInt(data, "mode")));
        batches =
                layout.path().equals("iron_barrel")
                        ? Math.max(1, Math.min(4, SaveTags.getInt(data, "batches")))
                        : 1;
        redstone = Math.max(0, Math.min(2, SaveTags.getInt(data, "redstone")));
        filter = SaveTags.getString(data, "filter");
        preset = layout.hasPresets() && !filter.isEmpty() && SaveTags.getBoolean(data, "preset");
        energy.restore(SaveTags.getLong(data, "fe"));
        for (var channel : Channel.values())
            if (data.contains(channel.name()))
                routes.restore(channel, SaveTags.getInt(data, channel.name()));
        var items = SaveTags.getCompound(data, "inventory");
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var key = Integer.toString(i);
            inventory.setItem(
                    i,
                    items.contains(key)
                            ? decode.apply(SaveTags.getCompound(items, key))
                            : ItemStack.EMPTY);
        }
        for (int t = 0; t < tanks.length; t++) {
            tanks[t].drain(tanks[t].amount(), false);
            tanks[t].fill(
                    SaveTags.getString(data, "fluid" + t),
                    SaveTags.getInt(data, "amount" + t),
                    false);
        }
        batch.load(data, decode);
    }
}
