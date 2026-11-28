package com.minecraftai;

import com.minecraftai.command.AiCommands;
import com.minecraftai.fakeplayer.FakePlayerManager;
import com.minecraftai.ipc.RuntimeIpcClient;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * MinecraftAi Fabric 模组入口（M0 脚手架）。
 * <p>
 * 负责注册指令、初始化 Runtime IPC 客户端占位，以及 Fake Player 管理器占位。
 */
public final class MinecraftAiMod implements ModInitializer {
	public static final String MOD_ID = "minecraft_ai";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static RuntimeIpcClient ipcClient;
	private static FakePlayerManager fakePlayerManager;

	@Override
	public void onInitialize() {
		LOGGER.info("MinecraftAi M0 scaffold loading (Minecraft 1.21.11 / Fabric)");

		ipcClient = new RuntimeIpcClient();
		fakePlayerManager = new FakePlayerManager();

		AiCommands.register();

		LOGGER.info("MinecraftAi initialized: /ai status available; IPC + FakePlayer are stubs");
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
