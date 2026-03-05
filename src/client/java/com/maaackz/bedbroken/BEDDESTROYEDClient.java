package com.maaackz.bedbroken;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;

public class BEDDESTROYEDClient implements ClientModInitializer {

	private static final int CLIENT_TRACK_RADIUS = 32;
	private static final int BED_SCAN_VERTICAL_RANGE = 4;
	private static final int BED_SCAN_INTERVAL_TICKS = 10;
	private static final int ALERT_COOLDOWN_TICKS = 20;

	private static boolean receiverRegistered = false;
	private static boolean serverHasBedDestroyedMod = false;
	private static BlockPos trackedBedPos = null;
	private static int trackedBedColorRgb = BedColorUtil.TITLE_RED_RGB;
	private static String trackedBedName = BedColorUtil.DEFAULT_BED_NAME;
	private static boolean monitorArmed = false;
	private static int scanCountdown = 0;
	private static int alertCooldown = 0;

	@Override
	public void onInitializeClient() {
		BedDestroyedNetworking.registerPayloadTypes();
		registerPresenceReceiver();

		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> resetClientState(false));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> resetClientState(false));
		ClientTickEvents.END_CLIENT_TICK.register(BEDDESTROYEDClient::onClientTick);
	}

	private static void registerPresenceReceiver() {
		if (receiverRegistered) {
			return;
		}

		receiverRegistered = true;
		ClientPlayNetworking.registerGlobalReceiver(BedDestroyedNetworking.ServerPresentPayload.TYPE, (payload, context) -> {
			serverHasBedDestroyedMod = true;
			clearTrackingState();
		});
	}

	private static void onClientTick(Minecraft client) {
		if (client.player == null || client.level == null) {
			return;
		}

		if (alertCooldown > 0) {
			alertCooldown--;
		}

		if (serverHasBedDestroyedMod) {
			return;
		}

		LocalPlayer localPlayer = client.player;
		ClientLevel level = client.level;

		if (monitorArmed && trackedBedPos != null) {
			if (!level.hasChunkAt(trackedBedPos)) {
				return;
			}

			BlockState trackedState = level.getBlockState(trackedBedPos);
			Integer bedColor = BedColorUtil.resolveBedColorRgb(trackedState);
			if (bedColor != null && trackedState.getBlock() instanceof BedBlock) {
				trackedBedColorRgb = bedColor;
				trackedBedName = BedColorUtil.resolveBedName(trackedState);
				return;
			}

			if (localPlayer.distanceToSqr(trackedBedPos.getX() + 0.5D, trackedBedPos.getY() + 0.5D, trackedBedPos.getZ() + 0.5D)
					<= (double) (CLIENT_TRACK_RADIUS * CLIENT_TRACK_RADIUS) && alertCooldown == 0) {
				Player nearestPlayer = findNearestOtherPlayer(level, localPlayer, trackedBedPos, CLIENT_TRACK_RADIUS);
				String breakerName = nearestPlayer != null ? nearestPlayer.getName().getString() : BedColorUtil.UNKNOWN_BREAKER;
				int breakerColor = nearestPlayer != null ? BedColorUtil.CLIENT_BREAKER_RED_RGB : BedColorUtil.NEUTRAL_GRAY_RGB;
				showLocalAlert(client, localPlayer, breakerName, breakerColor);
				alertCooldown = ALERT_COOLDOWN_TICKS;
			}

			clearTrackingState();
			return;
		}

		if (scanCountdown > 0) {
			scanCountdown--;
			return;
		}

		scanCountdown = BED_SCAN_INTERVAL_TICKS;
		startTrackingNearestBed(level, localPlayer);
	}

	private static void startTrackingNearestBed(ClientLevel level, LocalPlayer localPlayer) {
		BlockPos nearestBed = findNearestBed(level, localPlayer.blockPosition(), CLIENT_TRACK_RADIUS, BED_SCAN_VERTICAL_RANGE);
		if (nearestBed == null) {
			return;
		}

		BlockState bedState = level.getBlockState(nearestBed);
		Integer bedColor = BedColorUtil.resolveBedColorRgb(bedState);
		if (bedColor == null || !(bedState.getBlock() instanceof BedBlock)) {
			return;
		}

		trackedBedPos = nearestBed.immutable();
		trackedBedColorRgb = bedColor;
		trackedBedName = BedColorUtil.resolveBedName(bedState);
		monitorArmed = true;
	}

	private static BlockPos findNearestBed(ClientLevel level, BlockPos origin, int horizontalRadius, int verticalRadius) {
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		BlockPos bestPos = null;
		double bestDistanceSquared = Double.MAX_VALUE;

		for (int y = -verticalRadius; y <= verticalRadius; y++) {
			for (int x = -horizontalRadius; x <= horizontalRadius; x++) {
				for (int z = -horizontalRadius; z <= horizontalRadius; z++) {
					cursor.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
					if (!level.hasChunkAt(cursor)) {
						continue;
					}

					BlockState state = level.getBlockState(cursor);
					if (!(state.getBlock() instanceof BedBlock)) {
						continue;
					}

					double dx = cursor.getX() - origin.getX();
					double dy = cursor.getY() - origin.getY();
					double dz = cursor.getZ() - origin.getZ();
					double distanceSquared = dx * dx + dy * dy + dz * dz;
					if (distanceSquared < bestDistanceSquared) {
						bestDistanceSquared = distanceSquared;
						bestPos = cursor.immutable();
					}
				}
			}
		}

		return bestPos;
	}

	private static Player findNearestOtherPlayer(ClientLevel level, LocalPlayer localPlayer, BlockPos targetPos, double radius) {
		Player nearest = null;
		double bestDistanceSquared = radius * radius;

		for (Player player : level.players()) {
			if (player == localPlayer) {
				continue;
			}

			double distanceSquared = player.distanceToSqr(targetPos.getX() + 0.5D, targetPos.getY() + 0.5D, targetPos.getZ() + 0.5D);
			if (distanceSquared <= bestDistanceSquared) {
				bestDistanceSquared = distanceSquared;
				nearest = player;
			}
		}

		return nearest;
	}

	private static void showLocalAlert(Minecraft client, LocalPlayer localPlayer, String breakerName, int breakerColorRgb) {
		client.gui.setTimes(5, 25, 5);
		client.gui.setTitle(Component.literal("BED DESTROYED!").withStyle(style -> style.withColor(BedColorUtil.TITLE_RED_RGB)));
		client.gui.setSubtitle(Component.literal("You will no longer respawn!"));
		localPlayer.playSound(SoundEvents.ENDER_DRAGON_GROWL, 0.5F, 1.0F);
		localPlayer.displayClientMessage(buildClientBroadcastMessage(breakerName, breakerColorRgb), false);
	}

	private static Component buildClientBroadcastMessage(String breakerName, int breakerColorRgb) {
		return Component.empty()
				.append(Component.literal("\n"))
				.append(Component.literal("BED DESTRUCTION > ").setStyle(Style.EMPTY.withBold(true)))
				.append(Component.literal(trackedBedName).setStyle(Style.EMPTY.withColor(trackedBedColorRgb)))
				.append(Component.literal(" "))
				.append(Component.literal("was destroyed by ").setStyle(Style.EMPTY.withColor(BedColorUtil.NEUTRAL_GRAY_RGB)))
				.append(Component.literal(breakerName).setStyle(Style.EMPTY.withColor(breakerColorRgb)))
				.append(Component.literal("!").setStyle(Style.EMPTY.withColor(BedColorUtil.NEUTRAL_GRAY_RGB)))
				.append(Component.literal("\n"));
	}

	private static void clearTrackingState() {
		trackedBedPos = null;
		trackedBedColorRgb = BedColorUtil.TITLE_RED_RGB;
		trackedBedName = BedColorUtil.DEFAULT_BED_NAME;
		monitorArmed = false;
	}

	private static void resetClientState(boolean serverDetected) {
		serverHasBedDestroyedMod = serverDetected;
		scanCountdown = 0;
		alertCooldown = 0;
		clearTrackingState();
	}
}
