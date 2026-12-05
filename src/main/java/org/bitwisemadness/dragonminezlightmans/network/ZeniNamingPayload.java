package org.bitwisemadness.dragonminezlightmans.network;

import net.minecraft.network.FriendlyByteBuf;

/**
 * Server to client: the joining player's server's {@code zeniNaming}
 * setting, so this client formats money totals and coin names the way that
 * server policy says (issue #2). One boolean, one direction, sent once at
 * login - a client without this mod never receives it and simply renders
 * Lightman's stock names, while totals stay correct either way because
 * they arrive as ordinary component text.
 *
 * <p>Forge 1.20.1 has no {@code StreamCodec}: the record is written and
 * read by hand, which is what {@link ZeniNamingChannel} wires into its
 * {@code SimpleChannel} encoder/decoder pair.</p>
 *
 * @param enabled the server's current {@code zeniNaming} value
 */
public record ZeniNamingPayload(boolean enabled) {

    /** Writes the single flag. */
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(enabled);
    }

    /** Reads what {@link #encode} wrote. */
    public static ZeniNamingPayload decode(FriendlyByteBuf buffer) {
        return new ZeniNamingPayload(buffer.readBoolean());
    }
}
