package com.cultivera.cvera.api;

import java.util.Set;

/** Existence checks after registry freeze. Air and the empty fluid are never valid fallbacks. */
public interface RegistryView {
    /** Tests an item by exact ID. */
    boolean item(String id);

    /** Tests a source fluid by exact ID. */
    boolean fluid(String id);

    /** Tests a block by exact ID. */
    boolean block(String id);

    /** Tests a status effect by exact ID. */
    boolean effect(String id);

    /** Tests a component type before decoding a stored stack on component-based platforms. */
    default boolean component(String id) {
        return true;
    }

    /** Returns the current tag members, never a placeholder item. */
    Set<String> itemsInTag(String id);
}
