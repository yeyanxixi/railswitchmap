package com.railswitchmap.server;

import com.railswitchmap.RailSwitchConfig;
import com.railswitchmap.network.SwitchToggleResultPayload;
import com.railswitchmap.network.SwitchToggleResultPayload.Status;
import com.railswitchmap.network.ToggleSwitchPayload;
import com.railswitchmap.network.ToggleSwitchPayload.Action;
import com.railswitchmap.switchdata.SwitchDirection;
import com.railwayteam.railways.content.switches.TrackSwitch;
import com.railwayteam.railways.content.switches.TrackSwitchBlock.SwitchConstraint;
import com.railwayteam.railways.content.switches.TrackSwitchBlock.SwitchState;
import com.railwayteam.railways.content.switches.TrackSwitchBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server-side handling of map toggle requests. Performs the same state transitions as
 * {@code TrackSwitchBlockEntity#onUse(boolean)} / {@code TrackSwitch#trySetSwitchState(SwitchState)}
 * using only Steam 'n' Rails' public API, so the result is identical to clicking the switch in the world.
 */
public final class ServerSwitchHandler {
    private ServerSwitchHandler() {
    }

    public static void handle(ToggleSwitchPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            SwitchToggleResultPayload result = process(player, payload.pos(), payload.action());
            PacketDistributor.sendToPlayer(player, result);
        });
    }

    private static SwitchToggleResultPayload process(ServerPlayer player, BlockPos pos, Action action) {
        ServerLevel level = player.serverLevel();

        if (!RailSwitchConfig.SERVER.allowToggling.get()) {
            return new SwitchToggleResultPayload(pos, Status.DISABLED, null);
        }
        if (player.isSpectator()) {
            return new SwitchToggleResultPayload(pos, Status.DENIED, null);
        }
        int maxDistance = RailSwitchConfig.SERVER.maxToggleDistance.get();
        if (maxDistance > 0 && player.distanceToSqr(Vec3.atCenterOf(pos)) > (double) maxDistance * maxDistance) {
            return new SwitchToggleResultPayload(pos, Status.TOO_FAR, null);
        }
        if (!level.isLoaded(pos)) {
            return new SwitchToggleResultPayload(pos, Status.NOT_FOUND, null);
        }
        if (!level.mayInteract(player, pos)) {
            return new SwitchToggleResultPayload(pos, Status.DENIED, null);
        }

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof TrackSwitchBlockEntity switchEntity)) {
            return new SwitchToggleResultPayload(pos, Status.NOT_FOUND, null);
        }

        SwitchState current = switchEntity.getState();
        SwitchDirection currentDirection = SwitchDirection.fromState(current);
        if (switchEntity.isLocked()) {
            return new SwitchToggleResultPayload(pos, Status.LOCKED, currentDirection);
        }

        TrackSwitch trackSwitch = switchEntity.getSwitch();
        if (trackSwitch == null) {
            // No valid track edge resolved for this switch, nothing we can do.
            return new SwitchToggleResultPayload(pos, Status.NO_EXIT, currentDirection);
        }

        switch (action) {
            case CYCLE_RIGHT, CYCLE_LEFT -> {
                SwitchConstraint constraint = action == Action.CYCLE_LEFT ? SwitchConstraint.TO_LEFT : SwitchConstraint.TO_RIGHT;
                SwitchState next = current.nextStateFor(trackSwitch, constraint);
                if (next == current) {
                    return new SwitchToggleResultPayload(pos, Status.NO_CHANGE, currentDirection);
                }
                boolean changed = trackSwitch.setSwitchState(next);
                return changed
                        ? new SwitchToggleResultPayload(pos, Status.OK, SwitchDirection.fromState(next))
                        : new SwitchToggleResultPayload(pos, Status.NO_CHANGE, currentDirection);
            }
            case SET_STRAIGHT, SET_LEFT, SET_RIGHT -> {
                SwitchState target = switch (action) {
                    case SET_LEFT -> SwitchState.REVERSE_LEFT;
                    case SET_RIGHT -> SwitchState.REVERSE_RIGHT;
                    default -> SwitchState.NORMAL;
                };
                if (target == current) {
                    return new SwitchToggleResultPayload(pos, Status.NO_CHANGE, currentDirection);
                }
                boolean hasExit = switch (target) {
                    case REVERSE_LEFT -> trackSwitch.hasLeftExit();
                    case REVERSE_RIGHT -> trackSwitch.hasRightExit();
                    default -> trackSwitch.hasStraightExit();
                };
                if (!hasExit) {
                    return new SwitchToggleResultPayload(pos, Status.NO_EXIT, currentDirection);
                }
                boolean changed = trackSwitch.trySetSwitchState(target);
                return changed
                        ? new SwitchToggleResultPayload(pos, Status.OK, SwitchDirection.fromState(target))
                        : new SwitchToggleResultPayload(pos, Status.NO_CHANGE, currentDirection);
            }
        }
        return new SwitchToggleResultPayload(pos, Status.NO_CHANGE, currentDirection);
    }
}
