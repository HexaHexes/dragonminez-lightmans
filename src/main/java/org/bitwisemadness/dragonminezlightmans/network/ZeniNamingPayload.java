package org.bitwisemadness.dragonminezlightmans.network;

import net.minecraft.network.FriendlyByteBuf;
import org.bitwisemadness.dragonminezlightmans.display.ZeniNamingState;

/**
 * Server to client: the joining player's server's naming flags - one bit
 * per renamed chain of this mod's own (issues #2, #16 and #55) - so this
 * client formats money totals the way that server policy says. One
 * direction, sent once at login - a client without this mod never
 * receives it and simply renders Lightman's stock names, while totals
 * stay correct either way because they arrive as ordinary component text.
 *
 * <p>Bit layout mirrors {@link ZeniNamingState#flags()}: 1 = zeni,
 * 8 = dokuro, 16 = pol, 64 = the ATM hide-builtin switch. Bits 2, 4 and
 * 32 (chocolate, antique, emeralds) were retired by issue #55 and stay
 * unused in place, so no protocol bump was needed. The payload widened
 * from one boolean to this bitmask when issue #16 split the flag per
 * chain - a breaking change, which is why the channel's protocol version
 * moved to "2" with it.</p>
 *
 * <p>Forge 1.20.1 has no {@code StreamCodec}: the record is written and
 * read by hand, which is what {@link ZeniNamingChannel} wires into its
 * {@code SimpleChannel} encoder/decoder pair.</p>
 *
 * @param flags the server's naming flags at their historic bit positions
 */
public record ZeniNamingPayload(int flags) {

    /** Writes the bitmask. */
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(flags);
    }

    /** Reads what {@link #encode} wrote. */
    public static ZeniNamingPayload decode(FriendlyByteBuf buffer) {
        return new ZeniNamingPayload(buffer.readVarInt());
    }

    /** Applies the flags to the client-side state. */
    public void apply() {
        ZeniNamingState.applyFlags(flags);
    }
}
