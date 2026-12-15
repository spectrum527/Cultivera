package com.cultivera.cvera.protocol;

import com.cultivera.cvera.catalog.CatalogSnapshot;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/**
 * Bounded server-to-client catalog update. The initial packet is self-contained; reloads are
 * deltas.
 */
public final class CatalogFrame {
    /** Required channel revision. */
    public static final String VERSION = "5"; // Adds the server-owned preset page to machine menus.

    /** Hard cap below the smallest supported clientbound transport limit. */
    public static final int MAX_BYTES = 768 * 1024;

    private static final int MAGIC = 0x43565204;

    private CatalogFrame() {}

    /**
     * Required channel path, including human-readable content branches and stable registry digest.
     */
    public static String channel(Map<String, String> modules, CatalogSnapshot plan) {
        var digest = sha256();
        var names = new TreeSet<String>();
        names.addAll(plan.cans().keySet());
        names.addAll(plan.liquids().keySet());
        names.addAll(plan.containers().keySet());
        names.addAll(plan.machines().keySet());
        names.addAll(plan.wines().keySet());
        names.addAll(plan.crops().keySet());
        plan.liquids().values().forEach(l -> names.add(l.filled()));
        plan.wines().values().forEach(w -> names.add(w.barrelProduct()));
        names.forEach(s -> digest.update((s + "\n").getBytes(StandardCharsets.UTF_8)));
        StringBuilder path = new StringBuilder("cvera:catalog/fe4/");
        new TreeMap<>(modules)
                .forEach(
                        (id, version) -> {
                            path.append(id).append('/');
                            digest.update(
                                    (id + "=" + version + "\n").getBytes(StandardCharsets.UTF_8));
                        });
        return path + HexFormat.of().formatHex(digest.digest(), 0, 16);
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Fully expanded and bounds-checked payload. Profiles still pass the schema before publication.
     */
    public record Update(
            UUID session,
            long generation,
            Map<String, String> profiles,
            Map<String, Set<String>> tags) {
        /** Makes the decoded maps immutable. */
        public Update {
            profiles = Map.copyOf(profiles);
            var copy = new TreeMap<String, Set<String>>();
            tags.forEach((id, values) -> copy.put(id, Set.copyOf(values)));
            tags = Map.copyOf(copy);
        }
    }

    private static void write(DataOutputStream out, String text, int max) throws IOException {
        byte[] body = text.getBytes(StandardCharsets.UTF_8);
        require(body.length <= max);
        out.writeShort(body.length);
        out.write(body);
        require(out.size() <= MAX_BYTES);
    }

    private static String read(DataInputStream in, int max) throws IOException {
        int length = in.readUnsignedShort();
        require(length <= max && length <= in.available());
        return StandardCharsets.UTF_8
                .newDecoder()
                .decode(ByteBuffer.wrap(in.readNBytes(length)))
                .toString();
    }

    private static void require(boolean condition) {
        if (!condition)
            throw new IllegalArgumentException("Invalid or oversized Cultivera catalog frame");
    }

    /**
     * Encodes a full join snapshot when previous is null, otherwise changes from the last reload.
     */
    public static byte[] encode(
            String channel, UUID session, CatalogSnapshot previous, CatalogSnapshot current) {
        var bytes = new ByteArrayOutputStream();
        try (var out = new DataOutputStream(bytes)) {
            out.writeInt(MAGIC);
            write(out, channel, 256);
            out.writeLong(session.getMostSignificantBits());
            out.writeLong(session.getLeastSignificantBits());
            long base = previous == null ? 0 : previous.generation();
            require(current.generation() > base);
            out.writeLong(base);
            out.writeLong(current.generation());
            Map<String, String> before = previous == null ? Map.of() : previous.profiles();
            var changes = new TreeSet<>(before.keySet());
            changes.addAll(current.profiles().keySet());
            changes.removeIf(id -> Objects.equals(before.get(id), current.profiles().get(id)));
            require(changes.size() <= 4096);
            out.writeShort(changes.size());
            for (String id : changes) {
                write(out, id, 256);
                write(out, current.profiles().getOrDefault(id, ""), 16384);
            }
            require(current.tags().size() <= 2048);
            out.writeShort(current.tags().size());
            for (var entry : current.tags().entrySet()) {
                write(out, entry.getKey(), 256);
                require(entry.getValue().size() <= 4096);
                out.writeShort(entry.getValue().size());
                for (String item : new TreeSet<>(entry.getValue())) write(out, item, 256);
            }
            require(out.size() <= MAX_BYTES);
            return bytes.toByteArray();
        } catch (IOException impossible) {
            throw new UncheckedIOException(impossible);
        }
    }

    /** Rejects malformed frames and stale deltas before any game state can change. */
    public static Update decode(
            String channel, byte[] bytes, UUID expected, CatalogSnapshot previous) {
        require(bytes.length <= MAX_BYTES);
        try (var in = new DataInputStream(new ByteArrayInputStream(bytes))) {
            require(in.readInt() == MAGIC);
            String remote = read(in, 256);
            if (!remote.equals(channel))
                throw new IllegalArgumentException(
                        "Cultivera content mismatch: server " + remote + ", client " + channel);
            var session = new UUID(in.readLong(), in.readLong());
            long base = in.readLong(), generation = in.readLong();
            require(generation > base && base >= 0);
            if (expected != null)
                require(session.equals(expected) && generation > previous.generation());
            if (base > 0) require(expected != null && base == previous.generation());
            var profiles = new TreeMap<String, String>();
            if (base > 0) profiles.putAll(previous.profiles());
            int count = in.readUnsignedShort();
            require(count <= 4096);
            var changed = new HashSet<String>();
            for (int i = 0; i < count; i++) {
                String key = read(in, 256), value = read(in, 16384);
                require(changed.add(key));
                if (value.isEmpty()) require(profiles.remove(key) != null);
                else profiles.put(key, value);
            }
            require(profiles.size() <= 2048);
            var tags = new TreeMap<String, Set<String>>();
            int tagCount = in.readUnsignedShort();
            require(tagCount <= 2048);
            for (int i = 0; i < tagCount; i++) {
                String tag = read(in, 256);
                int size = in.readUnsignedShort();
                require(size > 0 && size <= 4096);
                var contents = new TreeSet<String>();
                for (int j = 0; j < size; j++) require(contents.add(read(in, 256)));
                require(tags.put(tag, Set.copyOf(contents)) == null);
            }
            require(in.available() == 0);
            return new Update(session, generation, profiles, tags);
        } catch (IOException e) {
            throw new IllegalArgumentException("Truncated catalog frame", e);
        }
    }
}
