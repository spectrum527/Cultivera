package com.cultivera.cvera.compat.viewer;

import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.compat.viewer.RecipePages.Page;
import com.cultivera.cvera.machine.MachineMenu;
import com.cultivera.cvera.machine.Machines;
import com.machinera.mhera.industrial.WorkshopPlatform;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import vectorwing.farmersdelight.integration.jei.FDRecipeTypes;

/** Optional JEI entry point. The host owns solid canning and both bottling directions. */
@JeiPlugin
public final class CultiveraJei implements IModPlugin {
    private final Map<String, RecipeType<Page>> types = new LinkedHashMap<>();
    private final Set<Page> known = new HashSet<>();
    private Set<Page> visible = Set.of();
    private AutoCloseable subscription;
    private IJeiRuntime runtime;

    /** Builds stable category identities before JEI starts indexing recipes. */
    public CultiveraJei() {
        for (var key : RecipePages.CATEGORIES)
            types.put(key, RecipeType.create("cvera", key, Page.class));
    }

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.tryParse("cvera:machines");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        types.forEach(
                (path, type) -> registration.addRecipeCategories(new Category(gui, type, path)));
    }

    private static ItemStack icon(String path) {
        return WorkshopPlatform.itemStack("cvera:" + path, 1);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        types.forEach((path, type) -> registration.addRecipeCatalyst(icon(path), type));
        registration.addRecipeCatalyst(icon("electric_pot"), FDRecipeTypes.COOKING);
        registration.addRecipeCatalyst(icon("electric_board"), FDRecipeTypes.CUTTING);
        registration.addRecipeCatalyst(icon("electric_skillet"), RecipeTypes.CAMPFIRE_COOKING);
        registration.addRecipeCatalyst(
                icon("kitchen_base"),
                FDRecipeTypes.COOKING,
                FDRecipeTypes.CUTTING,
                RecipeTypes.CAMPFIRE_COOKING);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        known.clear();
        var pages = RecipePages.active();
        types.forEach(
                (path, type) -> {
                    var entries = pages.stream().filter(p -> path.equals(p.machine())).toList();
                    registration.addRecipes(type, entries);
                    known.addAll(entries);
                });
        visible = Set.copyOf(known);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        this.runtime = runtime;
        subscription =
                Catalogs.watch(
                        (side, view) -> {
                            if (side == Catalogs.Side.CLIENT)
                                Minecraft.getInstance().execute(this::refresh);
                        });
        refresh();
    }

    private void refresh() {
        if (runtime == null) return;
        var manager = runtime.getRecipeManager();
        var next = new HashSet<Page>();
        var pages = RecipePages.active();
        for (var entry : types.entrySet()) {
            String path = entry.getKey();
            var type = entry.getValue();
            var incoming = pages.stream().filter(p -> path.equals(p.machine())).toList();
            next.addAll(incoming);
            var removed =
                    visible.stream()
                            .filter(p -> path.equals(p.machine()) && !next.contains(p))
                            .toList();
            var restored =
                    incoming.stream()
                            .filter(p -> known.contains(p) && !visible.contains(p))
                            .toList();
            var added = incoming.stream().filter(p -> !known.contains(p)).toList();
            if (!removed.isEmpty()) manager.hideRecipes(type, removed);
            if (!restored.isEmpty()) manager.unhideRecipes(type, restored);
            if (!added.isEmpty()) manager.addRecipes(type, added);
            known.addAll(added);
        }
        visible = next;
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
        if (subscription != null)
            try {
                subscription.close();
            } catch (Exception e) {
                com.mojang.logging.LogUtils.getLogger()
                        .warn("Could not detach JEI recipe observer", e);
            }
        subscription = null;
        known.clear();
        visible = Set.of();
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        types.forEach(
                (path, type) -> registration.addRecipeTransferHandler(new Transfer<>(type, path)));
        registration.addRecipeTransferHandler(
                new Transfer<>(FDRecipeTypes.COOKING, "electric_pot"));
        registration.addRecipeTransferHandler(
                new Transfer<>(FDRecipeTypes.CUTTING, "electric_board"));
        registration.addRecipeTransferHandler(
                new Transfer<>(RecipeTypes.CAMPFIRE_COOKING, "electric_skillet"));
    }

    private record Transfer<R>(RecipeType<R> type, String path)
            implements IRecipeTransferInfo<MachineMenu, R> {
        @Override
        public Class<? extends MachineMenu> getContainerClass() {
            return MachineMenu.class;
        }

        @Override
        public Optional<MenuType<MachineMenu>> getMenuType() {
            return Optional.of(Machines.menu());
        }

        @Override
        public RecipeType<R> getRecipeType() {
            return type;
        }

        @Override
        public boolean canHandle(MachineMenu menu, R recipe) {
            return RecipeTransfer.accepts(menu, path, recipe instanceof Page p ? p : null);
        }

        @Override
        public List<Slot> getRecipeSlots(MachineMenu menu, R recipe) {
            return RecipeTransfer.inputs(menu, true);
        }

        @Override
        public List<Slot> getInventorySlots(MachineMenu menu, R recipe) {
            return RecipeTransfer.inventory(menu);
        }
    }

    private record Category(IGuiHelper gui, RecipeType<Page> type, String path)
            implements JeiDrawing {
        @Override
        public RecipeType<Page> getRecipeType() {
            return type;
        }

        @Override
        public Component getTitle() {
            return icon(path).getHoverName();
        }

        @Override
        public IDrawable getIcon() {
            return gui.createDrawableItemStack(icon(path));
        }

        @Override
        public int getWidth() {
            return 166;
        }

        @Override
        public int getHeight() {
            return 54;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder layout, Page page, IFocusGroup focuses) {
            for (boolean output : List.of(false, true)) {
                var parts = output ? page.outputs() : page.inputs();
                var fluids = output ? page.fills() : page.drains();
                int x = output ? 115 : 3;
                int i = 0;
                for (var part : parts) {
                    var role = output ? RecipeIngredientRole.OUTPUT : RecipeIngredientRole.INPUT;
                    var slot =
                            layout.addSlot(role, x + i * 19, 5)
                                    .setBackground(gui.getSlotDrawable(), -1, -1)
                                    .addItemStacks(part.stacks());
                    if (part.retained())
                        slot.addRichTooltipCallback(
                                (v, t) -> t.add(Component.translatable("viewer.cvera.retained")));
                    i++;
                }
                for (var fluid : fluids) {
                    var stack = WorkshopPlatform.fluid(fluid.fluid(), fluid.amountMb());
                    var slot =
                            layout.addSlot(
                                            output
                                                    ? RecipeIngredientRole.OUTPUT
                                                    : RecipeIngredientRole.INPUT,
                                            x + i * 19,
                                            5)
                                    .setBackground(gui.getSlotDrawable(), -1, -1)
                                    .setFluidRenderer(fluid.amountMb(), false, 16, 16)
                                    .addFluidStack(stack.getFluid(), fluid.amountMb());
                    if (!output)
                        slot.addRichTooltipCallback(
                                (v, t) ->
                                        t.add(Component.translatable("viewer.cvera.manual_fluid")));
                    i++;
                }
            }
        }
    }
}
