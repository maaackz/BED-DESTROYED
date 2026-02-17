package com.maaackz.bedbroken.mixin;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Map;

@Mixin(ServerPlayer.class)
public abstract class BedDestroyMonitorMixin {

    @Shadow public abstract void playSoundToPlayer(SoundEvent sound, SoundSource category, float volume, float pitch);

    private BlockPos previousBedPos = null; // Store the previous bed/spawn position for monitoring
    private ChatFormatting lastBedFormatting = ChatFormatting.RED; // Default color if bed color is unknown
    private String lastBedName = "Bed"; // Default name if the bed block cannot be determined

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
        BlockPos spawnPos = player.getRespawnConfig().respawnData().pos();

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

                // Find the nearest player to the destroyed bed position
                Player nearestPlayer = world.getNearestPlayer(spawnPos.getX(), spawnPos.getY(), spawnPos.getZ(), 100, false);

                // Send messages and effects if there’s a nearby player to "blame"
                if (nearestPlayer != null) {
                    String playerName = nearestPlayer.getName().getString();

                    player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 25, 5));
                    player.connection.send(new ClientboundSetTitleTextPacket(Component.literal("BED DESTROYED!").copy().styled(style -> style.withColor(0xFF0000))));
                    player.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("You will no longer respawn!")));

                    world.playSound(null, nearestPlayer.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL,
                            net.minecraft.sounds.SoundSource.HOSTILE, 0.5F, 1.0F);
                    this.playSoundToPlayer(SoundEvents.ENDER_DRAGON_GROWL,
                            net.minecraft.sounds.SoundSource.HOSTILE, 0.5F, 1.0F);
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
