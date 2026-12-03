package org.alexdev.unlimitednametags.packet;

import me.tofaa.entitylib.meta.Metadata;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ConcurrentModificationException;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A refresh thread adds and flushes the owner entity's pending changes while another thread shows the nametag to a
 * viewer, which copies the owner's metadata (Opale 2026-12-03: ConcurrentModificationException in Metadata.copyTo).
 */
class MetadataCopyRaceTest {

    @Test
    void copyingWhileTheOwnerIsRefreshedNeverThrows() throws Exception {
        final Metadata owner = new Metadata(1);
        final Metadata viewer = new Metadata(2);
        final Map<Byte, Object> ownerPending = pending(owner);
        final AtomicBoolean stop = new AtomicBoolean();

        // Same writes as EntityLib's setIndex (notify off) and MetadataFlushHelper.flushPending, under the same lock.
        final Thread refresh = new Thread(() -> {
            byte index = 0;
            while (!stop.get()) {
                synchronized (ownerPending) {
                    ownerPending.put(index, "text");
                    index = (byte) ((index + 1) % 16);
                    if (index == 0) {
                        ownerPending.clear();
                    }
                }
            }
        });
        refresh.start();

        int failures = 0;
        try {
            final long end = System.nanoTime() + 300_000_000L;
            while (System.nanoTime() < end) {
                try {
                    MetadataFlushHelper.copyFrom(viewer, owner);
                } catch (ConcurrentModificationException e) {
                    failures++;
                }
            }
        } finally {
            stop.set(true);
            refresh.join();
        }
        assertEquals(0, failures);
    }

    @SuppressWarnings("unchecked")
    private static Map<Byte, Object> pending(final Metadata metadata) throws ReflectiveOperationException {
        final Field field = Metadata.class.getDeclaredField("notNotifiedChanges");
        field.setAccessible(true);
        return (Map<Byte, Object>) field.get(metadata);
    }
}
