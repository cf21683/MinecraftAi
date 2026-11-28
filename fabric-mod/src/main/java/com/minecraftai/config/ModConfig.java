package com.minecraftai.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.minecraftai.MinecraftAiMod;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

/**
 * 模组配置（M1）：Runtime 地址与聊天触发前缀。
 */
public final class ModConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	public String runtimeHttpBase = "http://127.0.0.1:8787";
	public int httpTimeoutMs = 8000;
	/** 聊天触发前缀（忽略大小写）；匹配后去掉前缀再转发 Runtime。 */
	public List<String> chatPrefixes = defaultPrefixes();
	/** 是否在聊天里广播 AI 回复（false = 仅发送给触发玩家）。 */
	public boolean broadcastReplies = false;

	private static List<String> defaultPrefixes() {
		List<String> list = new ArrayList<>();
		list.add("ai:");
		list.add("@AI");
		list.add("@ai");
		return list;
	}

	public static ModConfig load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve("minecraft_ai.json");
		if (Files.isRegularFile(path)) {
			try (Reader reader = Files.newBufferedReader(path)) {
				ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
				if (loaded == null) {
					return saveDefaults(path);
				}
				if (loaded.chatPrefixes == null || loaded.chatPrefixes.isEmpty()) {
					loaded.chatPrefixes = defaultPrefixes();
				}
				if (loaded.runtimeHttpBase == null || loaded.runtimeHttpBase.isBlank()) {
					loaded.runtimeHttpBase = "http://127.0.0.1:8787";
				}
				if (loaded.httpTimeoutMs <= 0) {
					loaded.httpTimeoutMs = 8000;
				}
				MinecraftAiMod.LOGGER.info("Loaded config from {}", path);
				return loaded;
			} catch (Exception e) {
				MinecraftAiMod.LOGGER.error("Failed to read {}, using defaults", path, e);
				return new ModConfig();
			}
		}
		return saveDefaults(path);
	}

	private static ModConfig saveDefaults(Path path) {
		ModConfig defaults = new ModConfig();
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path)) {
				GSON.toJson(defaults, writer);
			}
			MinecraftAiMod.LOGGER.info("Wrote default config to {}", path);
		} catch (IOException e) {
			MinecraftAiMod.LOGGER.warn("Could not write default config to {}: {}", path, e.toString());
		}
		return defaults;
	}
}
