package com.maaackz.bedbroken;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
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
		PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
			if (!(world instanceof ServerLevel serverLevel)) {
				return;
			}
			if (!(state.getBlock() instanceof BedBlock)) {
				return;
			}

			BedBreakTracker.record(serverLevel, pos, player.getUUID(), player.getName().getString());

			Direction facing = state.getValue(BedBlock.FACING);
			BedPart part = state.getValue(BedBlock.PART);
			BlockPos otherHalfPos = part == BedPart.FOOT ? pos.relative(facing) : pos.relative(facing.getOpposite());
			BedBreakTracker.record(serverLevel, otherHalfPos, player.getUUID(), player.getName().getString());
		});
	}
}
