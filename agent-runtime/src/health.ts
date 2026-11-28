import type { ServerResponse } from "node:http";

export interface HealthInfo {
  personaId: string;
  sessions: number;
}

/** GET /health — M0 健康检查。 */
export function handleHealth(res: ServerResponse, info: HealthInfo): void {
  const body = {
    ok: true,
    service: "minecraft-ai-agent-runtime",
    milestone: "M0",
    personaId: info.personaId,
    sessions: info.sessions,
    uptimeSec: Math.floor(process.uptime()),
  };
  res.writeHead(200, { "content-type": "application/json; charset=utf-8" });
  res.end(JSON.stringify(body));
}
