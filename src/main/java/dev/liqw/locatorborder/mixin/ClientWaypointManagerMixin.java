package dev.liqw.locatorborder.mixin;

import com.mojang.datafixers.util.Either;
import dev.liqw.locatorborder.config.ConfigManager;
import dev.liqw.locatorborder.config.LocatorBorderConfig.Miscellaneous;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.waypoints.ClientWaypointManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.waypoints.TrackedWaypoint;
import net.minecraft.world.waypoints.Waypoint;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

@Mixin(ClientWaypointManager.class)
public abstract class ClientWaypointManagerMixin {
    @Shadow @Final private Map<Either<UUID, String>, TrackedWaypoint> waypoints;

    @Inject(method = "forEachWaypoint", at = @At("HEAD"), cancellable = true)
    private void populateWaypointsMap(Entity fromEntity, Consumer<TrackedWaypoint> consumer, CallbackInfo ci) {
        if (!(fromEntity.level() instanceof ClientLevel level)) return;

        Miscellaneous misc = ConfigManager.get().miscellaneous;
        boolean force = misc.forceWaypoints;
        boolean hideOffline = force && misc.hideOffline;
        ClientPacketListener connection = Minecraft.getInstance().getConnection();

        if (force) {
            for (Player player : level.players()) {
                if (player == fromEntity || player.isInvisible()) continue;
                if (hideOffline && isOffline(player.getUUID(), connection)) continue;
                if (waypoints.containsKey(Either.<UUID, String>left(player.getUUID()))) continue;

                consumer.accept(
                        TrackedWaypoint.setPosition(player.getUUID(), Waypoint.Icon.NULL, player.blockPosition())
                );
            }
        }

        for (TrackedWaypoint waypoint : waypoints.values()) {
            if (hideOffline && isOffline(waypoint, connection)) continue;
            consumer.accept(waypoint);
        }

        ci.cancel();
    }

    @Inject(method = "hasWaypoints", at = @At("HEAD"), cancellable = true)
    private void forceHasWaypoints(CallbackInfoReturnable<Boolean> cir) {
        if (ConfigManager.get().miscellaneous.forceWaypoints) {
            cir.setReturnValue(true);
        }
    }

    @Unique private static boolean isOffline(UUID uuid, ClientPacketListener connection) {
        return connection != null && connection.getPlayerInfo(uuid) == null;
    }

    @Unique private static boolean isOffline(TrackedWaypoint waypoint, ClientPacketListener connection) {
        return waypoint.id().left().map(uuid -> isOffline(uuid, connection)).orElse(false);
    }
}