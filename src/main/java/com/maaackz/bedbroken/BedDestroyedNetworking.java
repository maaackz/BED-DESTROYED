package com.maaackz.bedbroken;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class BedDestroyedNetworking {

	public static final Identifier SERVER_PRESENT_ID = Identifier.fromNamespaceAndPath(BEDDESTROYED.MOD_ID, "server_present");
	public static final ServerPresentPayload SERVER_PRESENT_PAYLOAD = new ServerPresentPayload();
	private static boolean payloadTypesRegistered = false;

	private BedDestroyedNetworking() {
	}

	public static void registerPayloadTypes() {
		if (payloadTypesRegistered) {
			return;
		}

		payloadTypesRegistered = true;
		PayloadTypeRegistry.playS2C().register(ServerPresentPayload.TYPE, ServerPresentPayload.CODEC);
	}

	public record ServerPresentPayload() implements CustomPacketPayload {
		public static final Type<ServerPresentPayload> TYPE = new Type<>(SERVER_PRESENT_ID);
		public static final StreamCodec<RegistryFriendlyByteBuf, ServerPresentPayload> CODEC = StreamCodec.unit(new ServerPresentPayload());

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
