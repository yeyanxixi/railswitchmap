package com.railswitchmap.network;

import com.railswitchmap.RailSwitchMap;
import com.railswitchmap.switchdata.SwitchDirection;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server -&gt; client: result of a {@link ToggleSwitchPayload} request.
 *
 * @param direction the resulting route (or {@code null} when the server could not tell)
 */
public record SwitchToggleResultPayload(BlockPos pos, Status status, SwitchDirection direction)
        implements CustomPacketPayload {
    public static final Type<SwitchToggleResultPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RailSwitchMap.MODID, "toggle_switch_result"));

    public static final StreamCodec<ByteBuf, SwitchToggleResultPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                BlockPos.STREAM_CODEC.encode(buf, payload.pos());
                buf.writeByte(payload.status().ordinal());
                buf.writeByte(payload.direction() == null ? -1 : payload.direction().ordinal());
            },
            buf -> {
                BlockPos pos = BlockPos.STREAM_CODEC.decode(buf);
                Status status = Status.byId(buf.readUnsignedByte());
                int dir = buf.readByte();
                SwitchDirection direction = dir >= 0 && dir < SwitchDirection.values().length
                        ? SwitchDirection.values()[dir]
                        : null;
                return new SwitchToggleResultPayload(pos, status, direction);
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public enum Status {
        /** The switch changed to {@link SwitchToggleResultPayload#direction()}. */
        OK,
        /** The request was valid but the switch did not change. */
        NO_CHANGE,
        /** The switch is locked by a redstone signal. */
        LOCKED,
        /** The player is too far away (server config {@code maxToggleDistance}). */
        TOO_FAR,
        /** No switch block entity at that position. */
        NOT_FOUND,
        /** The switch does not have the requested exit. */
        NO_EXIT,
        /** The player is not allowed to interact with that position. */
        DENIED,
        /** Toggling from the map is disabled on this server. */
        DISABLED;

        private static final Status[] VALUES = values();

        public static Status byId(int id) {
            return id >= 0 && id < VALUES.length ? VALUES[id] : NO_CHANGE;
        }
    }
}
