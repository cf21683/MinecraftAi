package com.minecraftai.chat;

import com.minecraftai.MinecraftAiMod;
import com.minecraftai.config.ModConfig;
import com.minecraftai.ipc.IpcResult;
import com.minecraftai.ipc.RuntimeIpcClient;
import java.util.Locale;
import java.util.UUID;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * 将带前缀的玩家聊天转发到 Agent Runtime，并把回执/错误显示在游戏内（M1）。
 */
public final class ChatBridge {
	private final ModConfig config;

	public ChatBridge(ModConfig config) {
		this.config = config;
	}

	public void register() {
		ServerMessageEvents.CHAT_MESSAGE.register(this::onChatMessage);
		MinecraftAiMod.LOGGER.info(
			"Chat bridge registered; prefixes={}",
			config.chatPrefixes
		);
	}

	private void onChatMessage(PlayerChatMessage message, ServerPlayer sender, net.minecraft.network.chat.ChatType.Bound params) {
		String raw = extractText(message);
		if (raw == null || raw.isBlank()) {
			return;
		}

		String matched = matchPrefix(raw);
		if (matched == null) {
			return;
		}

		String text = raw.substring(matched.length()).trim();
		if (text.isEmpty()) {
			deliver(sender, Component.literal("[MinecraftAi] 请在前缀后输入内容，例如 ai: 你好"), true);
			return;
		}

		String worldId = resolveWorldId(sender);
		UUID uuid = sender.getUUID();
		String playerName = sender.getName().getString();
		MinecraftServer server = sender.level().getServer();
		if (server == null) {
			return;
		}

		RuntimeIpcClient ipc = MinecraftAiMod.getIpcClient();
		deliver(sender, Component.literal("[MinecraftAi] …正在询问 Runtime…"), false);

		ipc.sendChatAsync(worldId, uuid.toString(), playerName, text).whenComplete((result, error) -> {
			server.execute(() -> {
				if (error != null) {
					deliverError(sender, server, "请求失败: " + error.getMessage());
					return;
				}
				if (result == null) {
					deliverError(sender, server, "Runtime 无响应");
					return;
				}
				if (!result.ok) {
					deliverError(sender, server, result.displayError());
					return;
				}
				String reply = result.text == null || result.text.isBlank() ? "(空回复)" : result.text;
				String name = ipc.getLastDisplayName();
				Component line = Component.literal("<" + name + "> " + reply);
				if (config.broadcastReplies) {
					server.getPlayerList().broadcastSystemMessage(line, false);
				} else {
					sender.sendSystemMessage(line);
				}
			});
		});
	}

	private void deliverError(ServerPlayer sender, MinecraftServer server, String detail) {
		Component line = Component.literal("[MinecraftAi] 错误: " + detail);
		if (config.broadcastReplies) {
			server.getPlayerList().broadcastSystemMessage(line, false);
		} else {
			sender.sendSystemMessage(line);
		}
		MinecraftAiMod.LOGGER.warn("Chat bridge error for {}: {}", sender.getName().getString(), detail);
	}

	private void deliver(ServerPlayer sender, Component message, boolean isError) {
		sender.sendSystemMessage(message);
		if (isError) {
			MinecraftAiMod.LOGGER.warn("Chat bridge: {}", message.getString());
		}
	}

	private String matchPrefix(String raw) {
		String trimmed = raw.trim();
		for (String prefix : config.chatPrefixes) {
			if (prefix == null || prefix.isBlank()) {
				continue;
			}
			if (trimmed.regionMatches(true, 0, prefix, 0, prefix.length())) {
				return trimmed.substring(0, prefix.length());
			}
			// 也允许前缀后无空格 / 有空格
		}
		// 额外：整词 @AI 大小写不敏感
		String lower = trimmed.toLowerCase(Locale.ROOT);
		for (String prefix : config.chatPrefixes) {
			if (prefix == null) continue;
			String p = prefix.toLowerCase(Locale.ROOT);
			if (lower.startsWith(p)) {
				return trimmed.substring(0, p.length());
			}
		}
		return null;
	}

	private static String extractText(PlayerChatMessage message) {
		try {
			return message.decoratedContent().getString();
		} catch (Exception ignored) {
			try {
				return message.signedContent();
			} catch (Exception e) {
				MinecraftAiMod.LOGGER.warn("Could not extract chat text: {}", e.toString());
				return null;
			}
		}
	}

	private static String resolveWorldId(ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		if (server == null) {
			return "default";
		}
		return server.getWorldData().getLevelName();
	}
}
