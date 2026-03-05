package com.maaackz.bedbroken;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class BedColorUtil {

	public static final int TITLE_RED_RGB = 0xFF0000;
	public static final int NEUTRAL_GRAY_RGB = 0xAAAAAA;
	public static final int CLIENT_BREAKER_RED_RGB = 0xFF5555;
	public static final String UNKNOWN_BREAKER = "Unknown";
	public static final String DEFAULT_BED_NAME = "Bed";

	private BedColorUtil() {
	}

	public static Integer resolveBedColorRgb(BlockState state) {
		if (!(state.getBlock() instanceof BedBlock bedBlock)) {
			return null;
		}

		return bedBlock.getColor().getTextColor() & 0xFFFFFF;
	}

	public static String resolveBedName(BlockState state) {
		if (!(state.getBlock() instanceof BedBlock)) {
			return DEFAULT_BED_NAME;
		}

		return state.getBlock().getName().getString();
	}

	public static Integer resolveServerRespawnBedColorRgb(ServerPlayer player) {
		var respawnConfig = player.getRespawnConfig();
		if (respawnConfig == null) {
			return null;
		}

		var respawnData = respawnConfig.respawnData();
		if (respawnData == null) {
			return null;
		}

		ServerLevel currentLevel = (ServerLevel) player.level();
		ServerLevel respawnLevel = currentLevel.getServer().getLevel(respawnData.dimension());
		if (respawnLevel == null) {
			return null;
		}

		BlockPos respawnPos = respawnData.pos();
		if (respawnPos == null || !respawnLevel.hasChunkAt(respawnPos)) {
			return null;
		}

		return resolveBedColorRgb(respawnLevel.getBlockState(respawnPos));
	}
}
