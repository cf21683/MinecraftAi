package com.minecraftai.client;

import com.minecraftai.MinecraftAiMod;
import net.fabricmc.api.ClientModInitializer;

/**
 * 客户端入口占位。v1 服务端为主；客户端后续可做渲染 / 指令体验增强（M10 自定义模型）。
 */
public final class MinecraftAiClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		MinecraftAiMod.LOGGER.info("MinecraftAi client entry loaded (no client features in M0)");
	}
}
