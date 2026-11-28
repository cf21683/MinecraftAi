package com.minecraftai.ipc;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.minecraftai.MinecraftAiMod;
import com.minecraftai.config.ModConfig;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Agent Runtime HTTP IPC 客户端（M1：真实 health / handshake / chat）。
 */
public final class RuntimeIpcClient {
	private final ModConfig config;
	private final HttpClient http;
	private final ExecutorService executor;

	private volatile boolean lastHealthOk;
	private volatile String lastError = "not_checked";
	private volatile long lastLatencyMs = -1;
	private volatile String lastPersonaId = "";
	private volatile String lastDisplayName = "";

	public RuntimeIpcClient(ModConfig config) {
		this.config = config;
		this.http = HttpClient.newBuilder()
			.connectTimeout(Duration.ofMillis(Math.max(1000, config.httpTimeoutMs)))
			.build();
		this.executor = Executors.newFixedThreadPool(2, r -> {
			Thread t = new Thread(r, "minecraft-ai-ipc");
			t.setDaemon(true);
			return t;
		});
		MinecraftAiMod.LOGGER.info("Runtime IPC client ready (http={})", config.runtimeHttpBase);
	}

	public String getHttpBase() {
		return config.runtimeHttpBase;
	}

	public boolean isConnected() {
		return lastHealthOk;
	}

	public String getLastError() {
		return lastError;
	}

	public long getLastLatencyMs() {
		return lastLatencyMs;
	}

	public String getLastDisplayName() {
		return lastDisplayName.isBlank() ? "AI" : lastDisplayName;
	}

	public String describeStatus() {
		if (lastHealthOk) {
			return String.format(
				"connected latency=%dms persona=%s",
				lastLatencyMs,
				lastPersonaId.isBlank() ? "?" : lastPersonaId
			);
		}
		return "disconnected error=" + lastError;
	}

	/** 同步探测 Runtime health（供 `/ai status`）。 */
	public boolean refreshHealth() {
		long start = System.currentTimeMillis();
		try {
			HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create(trimSlash(config.runtimeHttpBase) + "/health"))
				.timeout(Duration.ofMillis(config.httpTimeoutMs))
				.GET()
				.build();
			HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
			lastLatencyMs = System.currentTimeMillis() - start;
			if (response.statusCode() != 200) {
				lastHealthOk = false;
				lastError = "health_http_" + response.statusCode();
				return false;
			}
			JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
			boolean ok = json.has("ok") && json.get("ok").getAsBoolean();
			lastHealthOk = ok;
			if (json.has("personaId")) {
				lastPersonaId = json.get("personaId").getAsString();
			}
			lastError = ok ? "none" : "health_ok_false";
			return ok;
		} catch (Exception e) {
			lastLatencyMs = System.currentTimeMillis() - start;
			lastHealthOk = false;
			lastError = e.getClass().getSimpleName() + ": " + e.getMessage();
			MinecraftAiMod.LOGGER.warn("Runtime health check failed: {}", lastError);
			return false;
		}
	}

	public CompletableFuture<IpcResult> handshakeAsync() {
		JsonObject body = new JsonObject();
		body.addProperty("type", "handshake");
		body.addProperty("modVersion", "0.1.0-m1");
		body.addProperty("minecraftVersion", "1.21.11");
		return postIpcAsync(body).thenApply(result -> {
			if (result.ok && result.raw != null) {
				if (result.raw.has("personaId")) {
					lastPersonaId = result.raw.get("personaId").getAsString();
				}
				if (result.raw.has("displayName")) {
					lastDisplayName = result.raw.get("displayName").getAsString();
				}
				lastHealthOk = true;
				lastError = "none";
			}
			return result;
		});
	}

	public CompletableFuture<IpcResult> sendChatAsync(
		String worldId,
		String playerUuid,
		String playerName,
		String text
	) {
		JsonObject body = new JsonObject();
		body.addProperty("type", "chat");
		body.addProperty("worldId", worldId);
		body.addProperty("playerUuid", playerUuid);
		body.addProperty("playerName", playerName);
		body.addProperty("text", text);
		return postIpcAsync(body);
	}

	public CompletableFuture<IpcResult> postIpcAsync(JsonObject body) {
		return CompletableFuture.supplyAsync(() -> postIpc(body), executor);
	}

	private IpcResult postIpc(JsonObject body) {
		long start = System.currentTimeMillis();
		try {
			HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create(trimSlash(config.runtimeHttpBase) + "/ipc"))
				.timeout(Duration.ofMillis(config.httpTimeoutMs))
				.header("content-type", "application/json; charset=utf-8")
				.POST(HttpRequest.BodyPublishers.ofString(body.toString()))
				.build();
			HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
			long latency = System.currentTimeMillis() - start;
			lastLatencyMs = latency;

			JsonObject json;
			try {
				json = JsonParser.parseString(response.body()).getAsJsonObject();
			} catch (Exception parseErr) {
				lastHealthOk = false;
				lastError = "invalid_json_status_" + response.statusCode();
				return IpcResult.failure(lastError, null, latency);
			}

			boolean ok = json.has("ok") && json.get("ok").getAsBoolean();
			String type = json.has("type") ? json.get("type").getAsString() : "";
			if (ok) {
				lastHealthOk = true;
				lastError = "none";
				String text = json.has("text") ? json.get("text").getAsString() : "";
				if (json.has("displayName")) {
					lastDisplayName = json.get("displayName").getAsString();
				}
				if (json.has("personaId")) {
					lastPersonaId = json.get("personaId").getAsString();
				}
				return IpcResult.success(type, text, json, latency);
			}

			String error = json.has("error") ? json.get("error").getAsString() : ("ipc_http_" + response.statusCode());
			lastError = error;
			// 能连上但业务失败，仍视为 Runtime 可达
			if (response.statusCode() >= 200 && response.statusCode() < 500) {
				lastHealthOk = true;
			}
			return IpcResult.failure(error, json, latency);
		} catch (Exception e) {
			long latency = System.currentTimeMillis() - start;
			lastLatencyMs = latency;
			lastHealthOk = false;
			lastError = e.getClass().getSimpleName() + ": " + e.getMessage();
			MinecraftAiMod.LOGGER.warn("IPC request failed: {}", lastError);
			return IpcResult.failure(lastError, null, latency);
		}
	}

	private static String trimSlash(String base) {
		if (base.endsWith("/")) {
			return base.substring(0, base.length() - 1);
		}
		return base;
	}
}
