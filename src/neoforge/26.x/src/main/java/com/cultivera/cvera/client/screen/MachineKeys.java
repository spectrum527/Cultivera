package com.cultivera.cvera.client.screen;

import com.cultivera.cvera.machine.MachineMenu;
import com.machinera.mhera.gui.AuthoredScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

abstract class MachineKeys extends AuthoredScreen<MachineMenu> {
    MachineKeys(MachineMenu menu, Inventory player, Component title, int width, int height) {
        super(menu, player, title, width, height);
    }

    abstract boolean machineKey(int key, int modifiers);

    abstract void drawIcons(PresetPanel.Painter painter);

    @Override
    protected void extractLabels(
            net.minecraft.client.gui.GuiGraphicsExtractor graphics, int x, int y) {
        drawIcons(graphics::fakeItem);
    }

    @Override
    protected boolean panelKeyPressed(net.minecraft.client.input.KeyEvent event) {
        return machineKey(event.key(), event.modifiers()) || super.panelKeyPressed(event);
    }
}
