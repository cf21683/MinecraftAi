import { createServer } from "node:http";
import { WebSocketServer } from "ws";
import { handleHealth } from "./health.js";
import { IpcBridge } from "./bridge/ipc.js";
import { loadPersona } from "./persona/loader.js";
import { SessionStore } from "./session/store.js";
import { OpenAiCompatibleProvider } from "./providers/openai-compatible.js";

const PORT = Number(process.env.PORT ?? 8787);
const HOST = process.env.HOST ?? "127.0.0.1";

async function main(): Promise<void> {
  const persona = await loadPersona(process.env.PERSONA_ID ?? "default");
  const sessions = new SessionStore();
  const provider = new OpenAiCompatibleProvider();
  const ipc = new IpcBridge({ sessions, provider, persona });

  const server = createServer(async (req, res) => {
    const url = new URL(req.url ?? "/", `http://${HOST}:${PORT}`);

    if (req.method === "GET" && url.pathname === "/health") {
      handleHealth(res, { personaId: persona.id, sessions: sessions.size() });
      return;
    }

    if (req.method === "POST" && url.pathname === "/ipc") {
      let body = "";
      for await (const chunk of req) {
        body += chunk;
      }
      try {
        const message = JSON.parse(body) as unknown;
        const reply = await ipc.handleMessage(message);
        res.writeHead(200, { "content-type": "application/json; charset=utf-8" });
        res.end(JSON.stringify(reply));
      } catch (err) {
        const detail = err instanceof Error ? err.message : String(err);
        res.writeHead(400, { "content-type": "application/json; charset=utf-8" });
        res.end(JSON.stringify({ ok: false, error: detail }));
      }
      return;
    }

    res.writeHead(404, { "content-type": "application/json; charset=utf-8" });
    res.end(JSON.stringify({ ok: false, error: "not_found" }));
  });

  const wss = new WebSocketServer({ server, path: "/ws" });
  wss.on("connection", (socket) => {
    console.log("[ipc] websocket client connected");
    socket.send(
      JSON.stringify({
        type: "handshake",
        ok: true,
        milestone: "M1",
        message: "Agent Runtime IPC ready (chat bridge)",
      }),
    );
    socket.on("message", async (data) => {
      try {
        const message = JSON.parse(String(data)) as unknown;
        const reply = await ipc.handleMessage(message);
        socket.send(JSON.stringify(reply));
      } catch (err) {
        const detail = err instanceof Error ? err.message : String(err);
        socket.send(JSON.stringify({ ok: false, error: detail }));
      }
    });
  });

  server.listen(PORT, HOST, () => {
    console.log(`[agent-runtime] listening on http://${HOST}:${PORT}`);
    console.log(`[agent-runtime] health: GET /health`);
    console.log(`[agent-runtime] ipc http: POST /ipc`);
    console.log(`[agent-runtime] ipc ws:   ws://${HOST}:${PORT}/ws`);
    console.log(`[agent-runtime] persona: ${persona.id} (${persona.name})`);
    console.log(`[agent-runtime] provider: ${provider.describe()}`);
  });
}

main().catch((err) => {
  console.error("[agent-runtime] fatal:", err);
  process.exit(1);
});
