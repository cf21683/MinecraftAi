package com.minecraftai.ipc;

import com.google.gson.JsonObject;

/**
 * Runtime IPC 调用结果。
 */
public final class IpcResult {
	public final boolean ok;
	public final String type;
	public final String text;
	public final String error;
	public final JsonObject raw;
	public final long latencyMs;

	private IpcResult(boolean ok, String type, String text, String error, JsonObject raw, long latencyMs) {
		this.ok = ok;
		this.type = type;
		this.text = text;
		this.error = error;
		this.raw = raw;
		this.latencyMs = latencyMs;
	}

	public static IpcResult success(String type, String text, JsonObject raw, long latencyMs) {
		return new IpcResult(true, type, text, null, raw, latencyMs);
	}

	public static IpcResult failure(String error, JsonObject raw, long latencyMs) {
		return new IpcResult(false, "error", null, error, raw, latencyMs);
	}

	public String displayError() {
		return error == null ? "unknown_error" : error;
	}
}
