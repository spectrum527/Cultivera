package com.cultivera.cvera.machine;

import com.cultivera.cvera.ports.FaceRoutes.Channel;
import com.cultivera.cvera.power.MachinePower;
import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.industrial.WorkshopPlatform;
import java.util.function.LongSupplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** One inventory session bound to the exact working block and its original power source. */
public final class MachineMenu extends AbstractContainerMenu {
    /** Fields synchronized in one ordered, versioned snapshot. */
    public enum Field {
        ENERGY,
        CAPACITY,
        INPUT_LIMIT,
        MODE,
        REDSTONE,
        PROGRESS,
        DURATION,
        POWER,
        STATUS,
        LOCKS,
        FILTER,
        ATTACHED,
        ITEM,
        FLUID,
        FE,
        AMOUNT0,
        ID0,
        DOSE0,
        AMOUNT1,
        ID1,
        DOSE1,
        YIELD,
        GRADE,
        BATCHES,
        OPENED,
        PRESET,
        PAGE,
        PAGES
    }

    private final int[][] words = new int[Field.values().length][4];
    private final long[] visible = new long[Field.values().length];
    private final long[] captured = new long[Field.values().length];
    private boolean changed;
    private int sequence;
    private final MachineNode node;
    private final MachineNode supply;
    private final Player opener;
    private final MachineLayout layout;
    private final PresetPage book;
    private final int facing;
    private final int powerFacing;

    static MachineMenu read(int id, Inventory inventory, FriendlyByteBuf buf) {
        return new MachineMenu(id, inventory, null, MachineLayout.get(buf.readUtf(64)));
    }

    MachineMenu(int id, Inventory player, MachineNode machine, MachineLayout layout) {
        super(Machines.menu(), id);
        this.node = machine;
        this.supply = machine == null ? null : machine.supply();
        this.layout = layout;
        this.book = layout.hasPresets() ? new PresetPage(machine) : null;
        this.opener = player.player;
        facing = MachineAccess.front(node).ordinal();
        powerFacing = MachineAccess.front(supply).ordinal();
        var mirror = new SimpleContainer(layout.size());
        for (int i = 0; i < layout.slots().size(); i++) {
            var spec = layout.slots().get(i);
            if (spec.player()) {
                int index = i - layout.size();
                addSlot(new Slot(player, (index + 9) % 36, spec.x(), spec.y()));
                continue;
            }
            MachineNode owner = spec.power() ? supply : node;
            int slot =
                    owner != null && spec.power()
                            ? i - layout.battery() + owner.layout.battery()
                            : i;
            int index = i;
            addSlot(
                    new Slot(owner == null ? mirror : owner.inventory, slot, spec.x(), spec.y()) {
                        @Override
                        public boolean mayPlace(ItemStack stack) {
                            if (spec.output() || spec.role().equals("holding") || !isActive())
                                return false;
                            if (owner != null) return owner.accepts(slot, stack);
                            if (spec.role().equals("battery"))
                                return com.machinera.mhera.power.FeItems.canDischarge(stack);
                            if (spec.power()) return true;
                            return !locked(index) || MachineHost.same(getItem(), stack);
                        }

                        @Override
                        public boolean mayPickup(Player player) {
                            return isActive()
                                    && !locked(index)
                                    && !spec.role().equals("holding")
                                    && stillValid(player);
                        }

                        @Override
                        public void onTake(Player player, ItemStack taken) {
                            super.onTake(player, taken);
                            if (node != null
                                    && !taken.isEmpty()
                                    && layout.path().equals("electric_pot")
                                    && spec.role().equals("output")
                                    && stillValid(player))
                                com.cultivera.cvera.GuideTriggers.meal(player, taken);
                        }

                        @Override
                        public boolean isActive() {
                            return !spec.power() || !layout.kitchen() || value(Field.ATTACHED) != 0;
                        }

                        @Override
                        public int getMaxStackSize() {
                            return spec.limit();
                        }

                        @Override
                        public int getMaxStackSize(ItemStack stack) {
                            return owner == null
                                    ? Math.min(spec.limit(), stack.getMaxStackSize())
                                    : owner.itemLimit(slot, stack);
                        }
                    });
        }
        for (var field : Field.values())
            for (int half = 0; half < 4; half++) word(field, half, () -> readField(field));
        if (book != null) book.bind(this::addDataSlot);
        // Data slots are sent in registration order, including the initial full snapshot.
        // Publish the staged unsigned words only when the final sequence slot arrives.
        addDataSlot(
                new DataSlot() {
                    @Override
                    public int get() {
                        if (changed) {
                            sequence = (sequence + 1) & 0x7fff;
                            changed = false;
                        }
                        return sequence;
                    }

                    @Override
                    public void set(int value) {
                        sequence = value & 0x7fff;
                        for (int i = 0; i < words.length; i++) {
                            var w = words[i];
                            visible[i] = MachinePower.unpack(w[0], w[1], w[2], w[3]);
                        }
                    }
                });
    }

    private void word(Field field, int half, LongSupplier source) {
        int index = field.ordinal();
        addDataSlot(
                new DataSlot() {
                    @Override
                    public int get() {
                        if (node == null) return words[index][half];
                        if (half == 0) {
                            long next = source.getAsLong();
                            changed |= next != captured[index];
                            captured[index] = next;
                        }
                        return (short) (captured[index] >>> (16 * half));
                    }

                    @Override
                    public void set(int value) {
                        words[index][half] = value & 65535;
                    }
                });
    }

    private long readField(Field field) {
        var batch = node.batch;
        int index =
                switch (field) {
                    case AMOUNT1, ID1, DOSE1 -> 1;
                    default -> 0;
                };
        return switch (field) {
            case ENERGY -> supply == null ? 0 : supply.feStored();
            case CAPACITY -> supply == null ? 0 : supply.feCapacity();
            case INPUT_LIMIT -> supply == null ? 0 : supply.maxReceive();
            case MODE -> node.mode;
            case REDSTONE -> supply == null ? 0 : supply.redstone;
            case PROGRESS -> batch.progress();
            case DURATION -> batch.duration;
            case POWER -> batch.draw;
            case STATUS -> node.status.ordinal();
            case LOCKS -> {
                int bits = 0;
                for (int i = 0; i < layout.materials(); i++) if (batch.locksItem(i)) bits |= 1 << i;
                yield bits;
            }
            case FILTER -> node.filter.isEmpty() ? 0 : 1;
            case PRESET -> book == null ? 0 : book.update(node);
            case PAGE -> book == null ? 0 : book.page();
            case PAGES -> book == null ? 0 : book.pages();
            case ATTACHED -> supply == null ? 0 : 1;
            case ITEM -> node.routes.packed(Channel.ITEM);
            case FLUID -> node.routes.packed(Channel.FLUID);
            case FE -> supply == null ? 0 : supply.routes.packed(Channel.POWER);
            case ID0, ID1 ->
                    index < node.tanks.length && node.amount(index) > 0
                            ? WorkshopPlatform.previewFluidId(node.fluid(index))
                            : 0;
            case AMOUNT0, AMOUNT1 -> index < node.tanks.length ? node.amount(index) : 0;
            case DOSE0, DOSE1 -> batch.amounts[index];
            case YIELD -> batch.yield;
            case GRADE -> batch.grade();
            case BATCHES -> node.batches;
            case OPENED -> batch.opened() ? 1 : 0;
        };
    }

    /** Returns the latest complete signed 64-bit value. */
    public long valueLong(Field field) {
        return node != null ? readField(field) : visible[field.ordinal()];
    }

    /** Reads a bounded status, slot count or duration. */
    public int value(Field field) {
        return Math.toIntExact(valueLong(field));
    }

    /** True when the slot belongs to the current reservation. */
    public boolean locked(int slot) {
        return (value(Field.LOCKS) & (1 << slot)) != 0;
    }

    /** Native panel layout from the same data that created the server slots. */
    public MachineLayout layout() {
        return layout;
    }

    /** Optional server-synchronized recipe browser for this layout. */
    public PresetPage book() {
        return book;
    }

    @Override
    public boolean stillValid(Player player) {
        if (node == null) return true;
        if (node.isolated()
                || book != null && !book.valid(node)
                || opener != player
                || !MachineAccess.mayConfigure(node, player)
                || node.supply() != supply
                || node.work() != node
                || MachineAccess.front(node).ordinal() != facing) return false;
        return supply == null
                || supply.work() == node
                        && MachineAccess.mayConfigure(supply, player)
                        && MachineAccess.front(supply).ordinal() == powerFacing;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || !stillValid(player)) return ItemStack.EMPTY;
        Slot source = slots.get(index);
        if (!source.hasItem() || !source.mayPickup(player)) return ItemStack.EMPTY;
        var stack = source.getItem();
        var original = stack.copy();
        if (index < layout.size()) {
            if (!moveItemStackTo(stack, layout.size(), slots.size(), true)) return ItemStack.EMPTY;
        } else {
            for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++)
                for (int i = 0; i < layout.size() && !stack.isEmpty(); i++) {
                    var slot = slots.get(i);
                    boolean mergeFirst = node != null && node.preset;
                    if (!slot.mayPlace(stack) || slot.hasItem() != (pass == (mergeFirst ? 0 : 1)))
                        continue;
                    var prior = slot.getItem();
                    if (!prior.isEmpty() && !MachineHost.same(prior, stack)) continue;
                    int amount =
                            Math.min(
                                    node == null ? stack.getCount() : node.portion(i, stack),
                                    slot.getMaxStackSize(stack) - prior.getCount());
                    if (amount <= 0) continue;
                    if (prior.isEmpty()) slot.set(stack.split(amount));
                    else {
                        prior.grow(amount);
                        stack.shrink(amount);
                        slot.setChanged();
                    }
                }
        }
        if (original.getCount() == stack.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) source.set(ItemStack.EMPTY);
        else source.setChanged();
        var taken = original.copy();
        taken.setCount(original.getCount() - stack.getCount());
        source.onTake(player, taken);
        return original;
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (node == null || player.containerMenu != this || !stillValid(player)) return false;
        if (button >= 10 && button < 46) {
            var channel = Channel.values()[((button - 10) % 18) / 6];
            int face = (button - 10) % 6;
            var target = channel == Channel.POWER ? supply : node;
            if (target == null) return false;
            var routes = target.routes;
            var choices = routes.options(channel);
            int choice =
                    Math.floorMod(
                            routes.get(channel, face) + (button >= 28 ? -1 : 1), choices.size());
            if (!routes.set(channel, face, choice)) return false;
            target.setChanged();
            target.refresh();
            return true;
        }
        switch (button) {
            case 0 -> {
                if (layout.modes() < 2
                        || node.batch.busy() && !layout.passive()
                        || node.batch.opened()) return false;
                node.mode = (node.mode + 1) % layout.modes();
            }
            case 1 -> {
                if (supply == null) return false;
                supply.redstone = (supply.redstone + 1) % 3;
                supply.setChanged();
            }
            case 2 -> {
                if (node.preset) {
                    if (!node.selectPreset("")) return false;
                } else if (!node.filter.isEmpty()) node.filter = "";
                else {
                    if (node.batch.recipe().isEmpty()) return false;
                    node.filter = node.batch.recipe();
                }
            }
            case 3 -> {
                if (!node.batch.busy() || layout.passive()) return false;
                node.batch.cancel();
            }
            case 4 -> {
                if (!layout.path().equals("iron_barrel") || node.batch.busy()) return false;
                node.batches = node.batches % 4 + 1;
            }
            case 5 -> {
                if (!layout.passive() || node.batch.grade() < 1) return false;
                node.batch.open();
            }
            default -> {
                if (book == null || !getCarried().isEmpty() || !book.click(node, button))
                    return false;
            }
        }
        node.changed();
        broadcastChanges();
        return true;
    }
}
