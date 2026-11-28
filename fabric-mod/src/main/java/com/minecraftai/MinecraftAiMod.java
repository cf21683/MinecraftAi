package com.minecraftai;

import com.minecraftai.chat.ChatBridge;
import com.minecraftai.command.AiCommands;
import com.minecraftai.config.ModConfig;
import com.minecraftai.fakeplayer.FakePlayerManager;
import com.minecraftai.ipc.RuntimeIpcClient;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * MinecraftAi Fabric 模组入口（M1：指令 + 聊天桥）。
 */
public final class MinecraftAiMod implements ModInitializer {
	public static final String MOD_ID = "minecraft_ai";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static ModConfig config;
	private static RuntimeIpcClient ipcClient;
	private static FakePlayerManager fakePlayerManager;

	@Override
	public void onInitialize() {
		LOGGER.info("MinecraftAi M1 loading (Minecraft 1.21.11 / Fabric)");

		config = ModConfig.load();
		ipcClient = new RuntimeIpcClient(config);
		fakePlayerManager = new FakePlayerManager();

		AiCommands.register();
		new ChatBridge(config).register();

		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			ipcClient.handshakeAsync().whenComplete((result, err) -> {
				if (err != null) {
					LOGGER.warn("Runtime handshake failed: {}", err.toString());
					return;
				}
				if (result != null && result.ok) {
					LOGGER.info("Runtime handshake ok ({}ms) displayName={}", result.latencyMs, ipcClient.getLastDisplayName());
				} else {
					LOGGER.warn(
						"Runtime handshake unsuccessful: {}",
						result == null ? "null" : result.displayError()
					);
				}
			});
		});

		LOGGER.info("MinecraftAi M1 ready: /ai status + chat prefixes {}", config.chatPrefixes);
	}

	public static ModConfig getConfig() {
		return config;
	}

	public static RuntimeIpcClient getIpcClient() {
		return ipcClient;
	}

	public static FakePlayerManager getFakePlayerManager() {
		return fakePlayerManager;
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
