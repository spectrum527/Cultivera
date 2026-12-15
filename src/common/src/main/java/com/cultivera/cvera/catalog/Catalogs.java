package com.cultivera.cvera.catalog;

import com.cultivera.cvera.api.*;
import com.cultivera.cvera.compat.optional.Modules;
import com.cultivera.cvera.protocol.CatalogFrame;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import org.slf4j.LoggerFactory;

/**
 * Physical launch plan plus independent logical-side generations for integrated and remote play.
 */
public final class Catalogs {
    private static volatile CatalogCompiler compiler;
    private static volatile RegistryView frozen;
    private static volatile CatalogSnapshot server, client, validated;
    private static UUID serverSession = UUID.randomUUID(), clientSession;
    private static byte[] full, delta;
    private static String channel;
    private static Consumer<CatalogSnapshot> packaging = ignored -> {};
    private static final List<BiConsumer<Side, CatalogSnapshot>> listeners =
            new CopyOnWriteArrayList<>();

    private Catalogs() {}

    /** Logical side that changed. */
    public enum Side {
        SERVER,
        CLIENT
    }

    /** Called once by the mod constructor before any deferred registrations are bound. */
    public static synchronized void bootstrap(
            String minecraftVersion, Map<String, String> versions) {
        var modules = new Modules(minecraftVersion, versions);
        if (compiler != null) {
            if (!compiler.modules.equals(modules))
                throw new IllegalStateException("Cultivera was already bootstrapped");
            return;
        }
        var type = CultiveraExtensionProvider.class;
        var layer = type.getModule().getLayer();
        var services =
                layer == null
                        ? ServiceLoader.load(type, type.getClassLoader())
                        : ServiceLoader.load(layer, type);
        compiler = new CatalogCompiler(modules, services);
        LoggerFactory.getLogger(Catalogs.class)
                .info("Cultivera extensions {}", compiler.extensions.profiles.keySet());
    }

    private static CatalogCompiler compiler() {
        return Objects.requireNonNull(compiler, "Catalogs.bootstrap must run first");
    }

    /** Immutable loader environment. */
    public static Modules modules() {
        return compiler().modules;
    }

    /** Frozen adapters for the lifetime of this process. */
    public static Extensions extensions() {
        return compiler().extensions;
    }

    /** Pre-registration plan. Use runtime snapshots for processing. */
    public static CatalogSnapshot plan() {
        return compiler().plan;
    }

    /** Physical seed item for a built-in crop, including when its harvest profile is disabled. */
    public static String fieldSeed(String block) {
        return Objects.requireNonNull(compiler().fieldSeeds.get(block), block);
    }

    /** Latest server generation or the launch plan before server initialization. */
    public static CatalogSnapshot server() {
        var s = server;
        return s == null ? baseline() : s;
    }

    /** Latest synchronized generation or the launch plan outside a connection. */
    public static CatalogSnapshot client() {
        var c = client;
        return c == null ? baseline() : c;
    }

    /** Process-global bridge view. An integrated server owns this view while running. */
    public static CatalogSnapshot active() {
        var s = server;
        return s == null ? client() : s;
    }

    private static CatalogSnapshot baseline() {
        var base = validated;
        return base == null ? plan() : base;
    }

    /** Called after registry freeze to prune missing effects, ingredients and containers. */
    public static synchronized void bind(RegistryView registry) {
        validated = compiler().reload(Map.of(), registry, 0);
        frozen = registry;
    }

    // Commit packaging before exposing a generation to listeners or the network. Conflicting
    // mappings may veto publication. A null argument withdraws this owner's tables on disconnect.
    static synchronized void bind(RegistryView registry, Consumer<CatalogSnapshot> install) {
        bind(registry);
        install.accept(active());
        packaging = install;
    }

    /** Read-only physical registry used when checking stored IDs before invoking game decoders. */
    public static RegistryView registry() {
        return Objects.requireNonNull(frozen, "Cultivera registry was not bound");
    }

    /** Excludes packaged products whose source or dependency is unavailable. */
    public static boolean visible(String itemId) {
        return !plan().products().contains(itemId) || active().products().contains(itemId);
    }

    /** Required loader channel, negotiated before play. */
    public static synchronized String channel() {
        if (channel == null) channel = CatalogFrame.channel(modules().contentBranches(), plan());
        return channel;
    }

    /** Subscribes to successful publication and disconnects on the owning game thread. */
    public static AutoCloseable watch(BiConsumer<Side, CatalogSnapshot> listener) {
        listeners.add(Objects.requireNonNull(listener));
        return () -> listeners.remove(listener);
    }

    private static void publish(Side side, CatalogSnapshot value) {
        if (side == Side.SERVER) server = value;
        else client = value;
        var snapshot = value == null ? baseline() : value;
        for (var listener : listeners)
            try {
                listener.accept(side, snapshot);
            } catch (RuntimeException e) {
                LoggerFactory.getLogger(Catalogs.class)
                        .error("Cultivera catalog observer failed on {}", side, e);
            }
    }

    /**
     * Replaces the entire pack layer after validation. Failure leaves the previous generation live.
     */
    public static synchronized void reload(Map<String, String> files, RegistryView view) {
        var next =
                compiler().reload(files, Objects.requireNonNull(view), server().generation() + 1);
        var previous = server;
        if (previous != null
                && previous.profiles().equals(next.profiles())
                && previous.tags().equals(next.tags())) {
            delta = null;
            return;
        }
        var initial = CatalogFrame.encode(channel(), serverSession, null, next);
        var changes =
                previous == null
                        ? initial
                        : CatalogFrame.encode(channel(), serverSession, previous, next);
        packaging.accept(next);
        full = initial;
        delta = changes;
        publish(Side.SERVER, next);
    }

    /**
     * Returns a full join payload, or the latest reload delta. No changes yield an empty payload.
     */
    public static synchronized byte[] packet(boolean joining) {
        byte[] frame = joining ? full : delta;
        return frame == null ? new byte[0] : frame.clone();
    }

    /**
     * Applies a validated payload on the client game thread, leaving the integrated server alone.
     */
    public static synchronized void receive(byte[] body, RegistryView registry) {
        var update = CatalogFrame.decode(channel(), body, clientSession, client());
        var snapshot = compiler().synchronizedView(update, registry);
        if (server == null) packaging.accept(snapshot);
        clientSession = update.session();
        publish(Side.CLIENT, snapshot);
    }

    /** Discards only the logical side owning the terminated session. */
    public static synchronized void clear(Side side) {
        if (side == Side.SERVER) {
            serverSession = UUID.randomUUID();
            full = null;
            delta = null;
        } else clientSession = null;
        if (side == Side.SERVER || server == null) {
            var remaining = side == Side.SERVER ? client() : baseline();
            try {
                packaging.accept(remaining);
            } catch (RuntimeException conflict) {
                packaging.accept(null);
                LoggerFactory.getLogger(Catalogs.class)
                        .error("Withdrew conflicting packaging recipes on disconnect", conflict);
            }
        }
        publish(side, null);
    }
}
