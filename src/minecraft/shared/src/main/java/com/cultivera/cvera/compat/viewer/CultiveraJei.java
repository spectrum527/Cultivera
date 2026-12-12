package com.cultivera.cvera.compat.viewer;

import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.compat.viewer.RecipePages.Page;
import com.cultivera.cvera.machine.MachineMenu;
import com.cultivera.cvera.machine.Machines;
import com.machinera.mhera.industrial.WorkshopPlatform;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Optional JEI entry point. The host owns solid canning and both bottling directions. */
@JeiPlugin
public final class CultiveraJei extends JeiPlatform {
    private final Set<Page> known = new HashSet<>();
    private Set<Page> visible = Set.of();
    private AutoCloseable subscription;
    private IJeiRuntime runtime;

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        // JEI may construct the plugin on a loader worker before Cultivera has bootstrapped.
        types.clear();
        for (var key : RecipePages.CATEGORIES)
            if (!key.equals("soil_enricher") || Catalogs.modules().enabled("farmersdelight"))
                types.put(key, type(key));
        var gui = registration.getJeiHelpers().getGuiHelper();
        types.forEach(
                (path, type) -> registration.addRecipeCategories(new Category(gui, type, path)));
    }

    static ItemStack icon(String path) {
        return WorkshopPlatform.itemStack("cvera:" + path, 1);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        types.forEach((path, type) -> station(registration, icon(path), type));
        super.registerRecipeCatalysts(registration);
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
        super.registerRecipeTransferHandlers(registration);
    }

    interface MachineTransfer<R> extends IRecipeTransferInfo<MachineMenu, R> {
        String path();

        @Override
        default Class<? extends MachineMenu> getContainerClass() {
            return MachineMenu.class;
        }

        @Override
        default Optional<MenuType<MachineMenu>> getMenuType() {
            return Optional.of(Machines.menu());
        }

        @Override
        default boolean canHandle(MachineMenu menu, R recipe) {
            return RecipeTransfer.accepts(menu, path(), recipe instanceof Page p ? p : null);
        }

        @Override
        default List<Slot> getRecipeSlots(MachineMenu menu, R recipe) {
            return RecipeTransfer.inputs(menu, true);
        }

        @Override
        default List<Slot> getInventorySlots(MachineMenu menu, R recipe) {
            return RecipeTransfer.inventory(menu);
        }
    }
}
