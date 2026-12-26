/**
 * Aslen Edge AI Proxy — Ücretsiz Cloudflare Worker (günde 100.000 istek bedava).
 * Kullanıcıya sıfır API key ayarı yaptırmak için GEMINI_API_KEY sadece Worker Secret'ta durur.
 * Kurulum:
 *   cd worker
 *   npx wrangler secret put GEMINI_API_KEY
 *   npx wrangler deploy
 */
export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: corsHeaders() });
    }
    if (request.method !== "POST") {
      return new Response(JSON.stringify({ ok: true, service: "aslen-gemini-worker" }), {
        status: 200,
        headers: { "Content-Type": "application/json", ...corsHeaders() }
      });
    }
    if (!env.GEMINI_API_KEY) {
      return new Response(JSON.stringify({ error: "GEMINI_API_KEY secret missing" }), {
        status: 500,
        headers: { "Content-Type": "application/json", ...corsHeaders() }
      });
    }

    const model = env.GEMINI_MODEL || "gemini-3.8-flash";
    const upstream = `https://generativelanguage.googleapis.com/v1beta/models/${model}:generateContent`;
    const body = await request.text();

    const resp = await fetch(upstream, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "x-goog-api-key": env.GEMINI_API_KEY
      },
      body
    });

    const text = await resp.text();
    return new Response(text, {
      status: resp.status,
      headers: { "Content-Type": "application/json", ...corsHeaders() }
    });
  }
};

function corsHeaders() {
  return {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "POST, GET, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type"
  };
}
