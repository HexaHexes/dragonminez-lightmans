package org.bitwisemadness.dragonminezlightmans.network;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;
import org.bitwisemadness.dragonminezlightmans.display.TournamentPurseState;

/**
 * Server to client: the tournament purse table (issue #18) - every
 * configured `id=amount` entry, the per-star fallback for tournaments
 * this pack has never heard of, and the two currency toggles the client
 * needs to name the venue's ladder. Sent once at login alongside the
 * naming flags; the bracket screen resolves its own line from it
 * (`amount = configured ?? stars x perStar`, chain from the dimension it
 * is viewed in).
 *
 * <p>Protocol 3: the purse message is new, so an older client (which
 * registered no handler for it) must not negotiate - the version bump
 * fails the handshake instead of erroring mid-join.</p>
 *
 * <p>Forge 1.20.1 has no {@code StreamCodec}: the record is written and
 * read by hand, which is what {@link ZeniNamingChannel} wires into its
 * {@code SimpleChannel} encoder/decoder pair.</p>
 *
 * @param amounts      configured tournament id -> purse in zeni
 * @param perStar      fallback purse per difficulty star
 * @param dokuroEnabled the server's dokuroEnabled, for chain naming
 * @param polEnabled   the server's polEnabled, for chain naming
 */
public record TournamentPursePayload(Map<String, Long> amounts, long perStar,
        boolean dokuroEnabled, boolean polEnabled) {

    /** Writes the table. */
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(amounts.size());
        for (Map.Entry<String, Long> entry : amounts.entrySet()) {
            buffer.writeUtf(entry.getKey());
            buffer.writeLong(entry.getValue());
        }
        buffer.writeLong(perStar);
        buffer.writeBoolean(dokuroEnabled);
        buffer.writeBoolean(polEnabled);
    }

    /** Reads what {@link #encode} wrote. */
    public static TournamentPursePayload decode(FriendlyByteBuf buffer) {
        int size = buffer.readVarInt();
        Map<String, Long> amounts = new LinkedHashMap<>();
        for (int index = 0; index < size; index++) {
            amounts.put(buffer.readUtf(), buffer.readLong());
        }
        return new TournamentPursePayload(amounts, buffer.readLong(),
                buffer.readBoolean(), buffer.readBoolean());
    }

    /** Applies the table to the client-side state. */
    public void apply() {
        TournamentPurseState.set(amounts, perStar, dokuroEnabled, polEnabled);
    }
}
