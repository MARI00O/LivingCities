package dev.livingcities.client;

import dev.livingcities.network.s2c.BankSyncPayload;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/** Latest bank snapshot received from the server. Client main thread only. */
public final class ClientBankCache {
    @Nullable
    private static BankSyncPayload snapshot;

    private ClientBankCache() {
    }

    public static Optional<BankSyncPayload> get() {
        return Optional.ofNullable(snapshot);
    }

    public static void update(BankSyncPayload payload) {
        snapshot = payload;
    }

    /** Called when leaving a world or server so another world never shows stale data. */
    public static void clear() {
        snapshot = null;
    }
}
