package com.maaackz.bedbroken.mixin;

import com.maaackz.bedbroken.BedBreakTracker;
import com.maaackz.bedbroken.BedColorUtil;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class BedDestroyMonitorMixin {

    private static final double BREAKER_FALLBACK_RADIUS = 100.0D;

    private BlockPos previousBedPos = null;
    private int lastBedColorRgb = BedColorUtil.TITLE_RED_RGB;
    private String lastBedName = BedColorUtil.DEFAULT_BED_NAME;
    private Object trackedRespawnConfig = null;
    private boolean monitorArmed = false;

    @Inject(method = "tick", at = @At("HEAD"))
    private void checkBedDestroyed(CallbackInfo ci) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        Level world = player.level();
        if (!(world instanceof ServerLevel serverLevel)) {
            return;
        }

        var respawnConfig = player.getRespawnConfig();
        if (respawnConfig == null) {
            resetTracking();
            return;
        }

        var respawnData = respawnConfig.respawnData();
        if (respawnData == null) {
            resetTracking();
            return;
        }

        if (respawnConfig != trackedRespawnConfig) {
            trackedRespawnConfig = respawnConfig;
            monitorArmed = true;
            previousBedPos = null;
        }

        if (!monitorArmed) {
            return;
        }

        BlockPos spawnPos = respawnData.pos();
        if (spawnPos == null || !serverLevel.hasChunkAt(spawnPos)) {
            return;
        }

        BlockState currentState = world.getBlockState(spawnPos);
        Integer victimBedColor = BedColorUtil.resolveBedColorRgb(currentState);

        if (victimBedColor != null && currentState.getBlock() instanceof BedBlock) {
            previousBedPos = spawnPos.immutable();
            lastBedColorRgb = victimBedColor;
            lastBedName = BedColorUtil.resolveBedName(currentState);
            return;
        }

        if (previousBedPos == null || !previousBedPos.equals(spawnPos)) {
            return;
        }

        previousBedPos = null;
        monitorArmed = false;

        BedBreakTracker.BreakInfo breakInfo = BedBreakTracker.consumeRecent(serverLevel, spawnPos);
        Player nearestPlayer = null;
        String breakerName = breakInfo != null ? breakInfo.breakerName() : null;
        Integer breakerColorRgb = breakInfo != null ? breakInfo.breakerBedColorRgb() : null;

        if (breakerName == null) {
            nearestPlayer = world.getNearestPlayer(spawnPos.getX(), spawnPos.getY(), spawnPos.getZ(), BREAKER_FALLBACK_RADIUS, false);
            if (nearestPlayer != null) {
                breakerName = nearestPlayer.getName().getString();
                if (nearestPlayer instanceof ServerPlayer nearestServerPlayer) {
                    breakerColorRgb = BedColorUtil.resolveServerRespawnBedColorRgb(nearestServerPlayer);
                }
            }
        }

        if (breakerName == null) {
            breakerName = BedColorUtil.UNKNOWN_BREAKER;
        }
        if (breakerColorRgb == null) {
            breakerColorRgb = BedColorUtil.NEUTRAL_GRAY_RGB;
        }

        BlockPos soundPos = nearestPlayer != null ? nearestPlayer.blockPosition() : spawnPos;
        player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 25, 5));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.literal("BED DESTROYED!").withStyle(style -> style.withColor(BedColorUtil.TITLE_RED_RGB))));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("You will no longer respawn!")));

        world.playSound(null, soundPos, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 0.5F, 1.0F);
        player.playSound(SoundEvents.ENDER_DRAGON_GROWL, 0.5F, 1.0F);

        Component broadcast = buildBroadcastMessage(breakerName, breakerColorRgb);
        for (ServerPlayer playerEntity : serverLevel.getServer().getPlayerList().getPlayers()) {
            playerEntity.sendSystemMessage(broadcast);
        }
    }

    private void resetTracking() {
        previousBedPos = null;
        trackedRespawnConfig = null;
        monitorArmed = false;
    }

    private Component buildBroadcastMessage(String breakerName, int breakerColorRgb) {
        return Component.empty()
                .append(Component.literal("\n"))
                .append(Component.literal("BED DESTRUCTION > ").setStyle(Style.EMPTY.withBold(true)))
                .append(Component.literal(lastBedName).setStyle(Style.EMPTY.withColor(lastBedColorRgb)))
                .append(Component.literal(" "))
                .append(Component.literal("was destroyed by ").setStyle(Style.EMPTY.withColor(BedColorUtil.NEUTRAL_GRAY_RGB)))
                .append(Component.literal(breakerName).setStyle(Style.EMPTY.withColor(breakerColorRgb)))
                .append(Component.literal("!").setStyle(Style.EMPTY.withColor(BedColorUtil.NEUTRAL_GRAY_RGB)))
                .append(Component.literal("\n"));
    }
}
