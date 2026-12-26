/**
 * Aslen Edge AI Proxy — Cloudflare Worker.
 * Kurulum:
 *   cd worker
 *   npx wrangler secret put GEMINI_API_KEY
 *   npx wrangler secret put ASLEN_APP_TOKEN   # isteğe bağlı güvenlik anahtarı
 *   npx wrangler deploy
 */
const MAX_BODY_BYTES = 8 * 1024 * 1024;
const ALLOWED_MODELS = new Set([
  "gemini-3.8-flash",
  "gemini-3.5-flash-lite",
  "gemini-3.6-flash",
  "gemini-helium"
]);

export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: corsHeaders() });
    }
    if (request.method === "GET") {
      return new Response(JSON.stringify({ ok: true, service: "aslen-gemini-worker" }), {
        status: 200,
        headers: { "Content-Type": "application/json", ...corsHeaders() }
      });
    }
    if (request.method !== "POST") {
      return new Response(JSON.stringify({ error: "Method not allowed" }), {
        status: 405,
        headers: { "Content-Type": "application/json", ...corsHeaders() }
      });
    }
    if (env.ASLEN_APP_TOKEN && request.headers.get("x-aslen-token") !== env.ASLEN_APP_TOKEN) {
      return new Response(JSON.stringify({ error: "Unauthorized" }), {
        status: 401,
        headers: { "Content-Type": "application/json", ...corsHeaders() }
      });
    }
    if (!env.GEMINI_API_KEY) {
      return new Response(JSON.stringify({ error: "GEMINI_API_KEY secret missing" }), {
        status: 500,
        headers: { "Content-Type": "application/json", ...corsHeaders() }
      });
    }

    const body = await request.text();
    if (body.length > MAX_BODY_BYTES) {
      return new Response(JSON.stringify({ error: "Payload too large" }), {
        status: 413,
        headers: { "Content-Type": "application/json", ...corsHeaders() }
      });
    }

    const requestedModel = request.headers.get("x-aslen-model")?.trim();
    const model =
      requestedModel && ALLOWED_MODELS.has(requestedModel)
        ? requestedModel
        : env.GEMINI_MODEL || "gemini-3.8-flash";
    const upstream = `https://generativelanguage.googleapis.com/v1beta/models/${model}:generateContent`;

    try {
      const resp = await fetch(upstream, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "x-goog-api-key": env.GEMINI_API_KEY
        },
        body,
        signal: AbortSignal.timeout(55000)
      });

      const text = await resp.text();
      const contentType = resp.headers.get("Content-Type") || "application/json";
      return new Response(text, {
        status: resp.status,
        headers: { "Content-Type": contentType, ...corsHeaders() }
      });
    } catch (err) {
      const message = err instanceof Error ? err.message : "Upstream fetch failed";
      return new Response(JSON.stringify({ error: message }), {
        status: 502,
        headers: { "Content-Type": "application/json", ...corsHeaders() }
      });
    }
  }
};

function corsHeaders() {
  return {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "POST, GET, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type, x-aslen-token, x-aslen-model"
  };
}
