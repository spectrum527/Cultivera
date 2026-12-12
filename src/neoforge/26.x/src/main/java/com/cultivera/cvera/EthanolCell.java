package com.cultivera.cvera;

import net.minecraft.world.item.Item;

/** Machinera registers the capability for all named cells during RegisterCapabilitiesEvent. */
final class EthanolCell extends Item {
    EthanolCell() {
        super(GameBindings.item("ethanol_cell"));
    }
}
