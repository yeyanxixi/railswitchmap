package com.railswitchmap.network;

import com.railswitchmap.RailSwitchMap;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client -&gt; server: request a state change on the track switch at {@link #pos}.
 *
 * <p>The action names mirror what the player can do in the world:
 * {@link Action#CYCLE_RIGHT} is a plain right click, {@link Action#CYCLE_LEFT} is shift + right click.
 * The {@code SET_*} actions jump straight to a specific route.</p>
 */
public record ToggleSwitchPayload(BlockPos pos, Action action) implements CustomPacketPayload {
    public static final Type<ToggleSwitchPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RailSwitchMap.MODID, "toggle_switch"));

    public static final StreamCodec<ByteBuf, ToggleSwitchPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ToggleSwitchPayload::pos,
            ByteBufCodecs.VAR_INT.map(Action::byId, Action::ordinal), ToggleSwitchPayload::action,
            ToggleSwitchPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public enum Action {
        /** Same as right clicking the switch in the world. */
        CYCLE_RIGHT,
        /** Same as shift + right clicking the switch in the world. */
        CYCLE_LEFT,
        SET_STRAIGHT,
        SET_LEFT,
        SET_RIGHT;

        private static final Action[] VALUES = values();

        public static Action byId(int id) {
            return id >= 0 && id < VALUES.length ? VALUES[id] : CYCLE_RIGHT;
        }
    }
}
