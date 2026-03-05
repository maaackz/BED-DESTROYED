package com.maaackz.bedbroken;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BEDDESTROYED implements ModInitializer {
	public static final String MOD_ID = "bed-destroyed";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		BedDestroyedNetworking.registerPayloadTypes();
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer player = handler.getPlayer();
			if (ServerPlayNetworking.canSend(player, BedDestroyedNetworking.ServerPresentPayload.TYPE)) {
				ServerPlayNetworking.send(player, BedDestroyedNetworking.SERVER_PRESENT_PAYLOAD);
			}
		});

		PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
			if (!(world instanceof ServerLevel serverLevel)) {
				return;
			}
			if (!(player instanceof ServerPlayer serverPlayer)) {
				return;
			}
			if (!(state.getBlock() instanceof BedBlock)) {
				return;
			}

			Integer breakerBedColorRgb = BedColorUtil.resolveServerRespawnBedColorRgb(serverPlayer);
			BedBreakTracker.record(serverLevel, pos, serverPlayer.getUUID(), serverPlayer.getName().getString(), breakerBedColorRgb);

			Direction facing = state.getValue(BedBlock.FACING);
			BedPart part = state.getValue(BedBlock.PART);
			BlockPos otherHalfPos = part == BedPart.FOOT ? pos.relative(facing) : pos.relative(facing.getOpposite());
			BedBreakTracker.record(serverLevel, otherHalfPos, serverPlayer.getUUID(), serverPlayer.getName().getString(), breakerBedColorRgb);
		});
	}
}
