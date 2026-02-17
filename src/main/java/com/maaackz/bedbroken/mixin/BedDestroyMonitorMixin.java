package com.maaackz.bedbroken.mixin;

import com.maaackz.bedbroken.BedBreakTracker;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Map;

@Mixin(ServerPlayer.class)
public abstract class BedDestroyMonitorMixin {

    private BlockPos previousBedPos = null; // Store the previous bed/spawn position for monitoring
    private ChatFormatting lastBedFormatting = ChatFormatting.RED; // Default color if bed color is unknown
    private String lastBedName = "Bed"; // Default name if the bed block cannot be determined
    private Object trackedRespawnConfig = null; // Reference to detect explicit respawn updates
    private boolean monitorArmed = false; // Only monitor one destruction per respawn config

    // Map of DyeColor to Minecraft Formatting colors
    private static final Map<DyeColor, ChatFormatting> COLOR_FORMATTING_MAP = new HashMap<>();

    static {
        COLOR_FORMATTING_MAP.put(DyeColor.WHITE, ChatFormatting.WHITE);
        COLOR_FORMATTING_MAP.put(DyeColor.ORANGE, ChatFormatting.GOLD);
        COLOR_FORMATTING_MAP.put(DyeColor.MAGENTA, ChatFormatting.LIGHT_PURPLE);
        COLOR_FORMATTING_MAP.put(DyeColor.LIGHT_BLUE, ChatFormatting.AQUA);
        COLOR_FORMATTING_MAP.put(DyeColor.YELLOW, ChatFormatting.YELLOW);
        COLOR_FORMATTING_MAP.put(DyeColor.LIME, ChatFormatting.GREEN);
        COLOR_FORMATTING_MAP.put(DyeColor.PINK, ChatFormatting.LIGHT_PURPLE);
        COLOR_FORMATTING_MAP.put(DyeColor.GRAY, ChatFormatting.DARK_GRAY);
        COLOR_FORMATTING_MAP.put(DyeColor.LIGHT_GRAY, ChatFormatting.GRAY);
        COLOR_FORMATTING_MAP.put(DyeColor.CYAN, ChatFormatting.DARK_AQUA);
        COLOR_FORMATTING_MAP.put(DyeColor.PURPLE, ChatFormatting.DARK_PURPLE);
        COLOR_FORMATTING_MAP.put(DyeColor.BLUE, ChatFormatting.BLUE);
        COLOR_FORMATTING_MAP.put(DyeColor.BROWN, ChatFormatting.GOLD);
        COLOR_FORMATTING_MAP.put(DyeColor.GREEN, ChatFormatting.DARK_GREEN);
        COLOR_FORMATTING_MAP.put(DyeColor.RED, ChatFormatting.DARK_RED);
        COLOR_FORMATTING_MAP.put(DyeColor.BLACK, ChatFormatting.BLACK);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void checkBedDestroyed(CallbackInfo ci) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        Level world = player.level();
        var respawnConfig = player.getRespawnConfig();
        if (respawnConfig == null) {
            previousBedPos = null;
            trackedRespawnConfig = null;
            monitorArmed = false;
            return;
        }

        var respawnData = respawnConfig.respawnData();
        if (respawnData == null) {
            previousBedPos = null;
            trackedRespawnConfig = null;
            monitorArmed = false;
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

        // Only proceed if there is a spawn position set
        if (spawnPos != null) {
            Block currentBlock = world.getBlockState(spawnPos).getBlock();

            // If the block at spawn position is a bed, update stored bed information
            if (currentBlock instanceof BedBlock) {
                previousBedPos = spawnPos;
                DyeColor dyeColor = ((BedBlock) currentBlock).getColor();
                lastBedName = currentBlock.getName().getString(); // Capture bed name

                // Update bed formatting based on color, default to RED if color is unknown
                lastBedFormatting = COLOR_FORMATTING_MAP.getOrDefault(dyeColor, ChatFormatting.RED);

            } else if (previousBedPos != null && previousBedPos.equals(spawnPos)) {
                // If the bed block at spawn position was destroyed
                previousBedPos = null; // Reset previous bed position to avoid repeating alerts
                monitorArmed = false;

                BedBreakTracker.BreakInfo breakInfo = BedBreakTracker.consumeRecent((ServerLevel) world, spawnPos);
                Player nearestPlayer = null;
                String playerName = null;

                if (breakInfo != null) {
                    playerName = breakInfo.breakerName();
                } else {
                    // Fallback when the bed wasn't broken directly by a player (or event wasn't captured)
                    nearestPlayer = world.getNearestPlayer(spawnPos.getX(), spawnPos.getY(), spawnPos.getZ(), 100, false);
                    if (nearestPlayer != null) {
                        playerName = nearestPlayer.getName().getString();
                    }
                }

                if (playerName != null) {
                    BlockPos soundPos = nearestPlayer != null ? nearestPlayer.blockPosition() : spawnPos;

                    player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 25, 5));
                    player.connection.send(new ClientboundSetTitleTextPacket(Component.literal("BED DESTROYED!").withStyle(style -> style.withColor(0xFF0000))));
                    player.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("You will no longer respawn!")));

                    world.playSound(null, soundPos, SoundEvents.ENDER_DRAGON_GROWL,
                            net.minecraft.sounds.SoundSource.HOSTILE, 0.5F, 1.0F);
                    player.playSound(SoundEvents.ENDER_DRAGON_GROWL, 0.5F, 1.0F);
                    for (ServerPlayer playerEntity : world.getServer().getPlayerList().getPlayers()) {
                        playerEntity.sendSystemMessage(
                                Component.empty()
                                        .append(Component.literal("\n"))
                                        .append(Component.literal("BED DESTRUCTION > ").setStyle(Style.EMPTY.withBold(true)))
                                        .append(Component.literal(lastBedName) // Use stored bed name
                                                .setStyle(Style.EMPTY.withColor(lastBedFormatting))) // Use stored bed color
                                        .append(Component.literal(" "))
                                        .append(Component.literal("was destroyed by ").setStyle(Style.EMPTY.withColor(ChatFormatting.GRAY)))
                                        .append(Component.literal(playerName).setStyle(Style.EMPTY.withColor(ChatFormatting.RED)))
                                        .append(Component.literal("!").setStyle(Style.EMPTY.withColor(ChatFormatting.GRAY)))
                                        .append(Component.literal("\n"))
                        );
                    }
                }
            }
        }
    }
}
