/**
 * Aslen Edge AI Proxy — Cloudflare Worker.
 * Kurulum:
 *   cd worker
 *   npx wrangler secret put GEMINI_API_KEY
 *   npx wrangler secret put ASLEN_APP_TOKEN   # önerilen güvenlik anahtarı
 *   # İsteğe bağlı: ASLEN_APP_TOKEN olmadan POST'u tamamen kapatmak için REQUIRE_APP_TOKEN=true
 *   npx wrangler deploy
 */
const MAX_BODY_BYTES = 8 * 1024 * 1024;
const ALLOWED_MODELS = new Set([
  "gemini-3.8-flash",
  "gemini-3.5-flash-lite",
  "gemini-3.6-flash",
  "gemini-helium"
]);
const DEFAULT_MODEL = "gemini-3.8-flash";
const textEncoder = new TextEncoder();

export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: corsHeaders() });
    }

    const configuredToken = typeof env.ASLEN_APP_TOKEN === "string" ? env.ASLEN_APP_TOKEN.trim() : "";
    const requireToken = String(env.REQUIRE_APP_TOKEN || "").toLowerCase() === "true";

    if (request.method === "GET") {
      return jsonResponse(
        {
          ok: true,
          service: "aslen-gemini-worker",
          authConfigured: configuredToken.length > 0,
          authRequired: requireToken
        },
        200
      );
    }
    if (request.method !== "POST") {
      return jsonResponse({ error: "Method not allowed" }, 405);
    }

    const extraHeaders = {};
    if (configuredToken.length > 0) {
      const providedToken = request.headers.get("x-aslen-token")?.trim() || "";
      if (!providedToken || !(await timingSafeTokenMatch(providedToken, configuredToken))) {
        return jsonResponse({ error: "Unauthorized" }, 401);
      }
    } else {
      console.warn(
        "[aslen-worker] ASLEN_APP_TOKEN ayarlı değil; Worker uygulama token doğrulaması olmadan çalışıyor."
      );
      if (requireToken) {
        return jsonResponse(
          { error: "Server auth misconfigured: ASLEN_APP_TOKEN secret missing" },
          403
        );
      }
      extraHeaders["X-Aslen-Auth-Warning"] = "ASLEN_APP_TOKEN-not-configured";
    }

    if (!env.GEMINI_API_KEY) {
      return jsonResponse({ error: "GEMINI_API_KEY secret missing" }, 500, extraHeaders);
    }

    const contentTypeHeader = request.headers.get("content-type")?.toLowerCase() || "";
    if (contentTypeHeader && !contentTypeHeader.includes("application/json")) {
      return jsonResponse({ error: "Content-Type must be application/json" }, 415, extraHeaders);
    }

    const declaredLength = request.headers.get("content-length");
    if (declaredLength) {
      const parsedLength = Number.parseInt(declaredLength, 10);
      if (Number.isFinite(parsedLength) && parsedLength > MAX_BODY_BYTES) {
        return jsonResponse({ error: "Payload too large", maxBytes: MAX_BODY_BYTES }, 413, extraHeaders);
      }
    }

    const body = await request.text();
    const bodyBytes = textEncoder.encode(body).byteLength;
    if (bodyBytes === 0) {
      return jsonResponse({ error: "Request body cannot be empty" }, 400, extraHeaders);
    }
    if (bodyBytes > MAX_BODY_BYTES) {
      return jsonResponse({ error: "Payload too large", maxBytes: MAX_BODY_BYTES }, 413, extraHeaders);
    }

    const validationError = validateGenerateContentBody(body);
    if (validationError) {
      return jsonResponse({ error: validationError }, 400, extraHeaders);
    }

    const requestedModel = request.headers.get("x-aslen-model")?.trim();
    const envModel = typeof env.GEMINI_MODEL === "string" ? env.GEMINI_MODEL.trim() : "";
    const model =
      requestedModel && ALLOWED_MODELS.has(requestedModel)
        ? requestedModel
        : ALLOWED_MODELS.has(envModel)
          ? envModel
          : DEFAULT_MODEL;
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
      const respContentType = resp.headers.get("Content-Type") || "application/json";
      return new Response(text, {
        status: resp.status,
        headers: { "Content-Type": respContentType, ...corsHeaders(), ...extraHeaders }
      });
    } catch (err) {
      const message = err instanceof Error ? err.message : "Upstream fetch failed";
      return jsonResponse({ error: message }, 502, extraHeaders);
    }
  }
};

function validateGenerateContentBody(rawBody) {
  let parsed;
  try {
    parsed = JSON.parse(rawBody);
  } catch {
    return "Invalid JSON body";
  }
  if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) {
    return "JSON body must be an object";
  }
  if (!Array.isArray(parsed.contents) || parsed.contents.length === 0) {
    return "Field 'contents' must be a non-empty array";
  }
  for (let i = 0; i < parsed.contents.length; i++) {
    const entry = parsed.contents[i];
    if (!entry || typeof entry !== "object" || Array.isArray(entry)) {
      return `contents[${i}] must be an object`;
    }
    if (!Array.isArray(entry.parts) || entry.parts.length === 0) {
      return `contents[${i}].parts must be a non-empty array`;
    }
  }
  if (
    parsed.generationConfig !== undefined &&
    (parsed.generationConfig === null ||
      typeof parsed.generationConfig !== "object" ||
      Array.isArray(parsed.generationConfig))
  ) {
    return "Field 'generationConfig' must be an object";
  }
  return null;
}

async function timingSafeTokenMatch(provided, expected) {
  const [hashA, hashB] = await Promise.all([
    crypto.subtle.digest("SHA-256", textEncoder.encode(provided)),
    crypto.subtle.digest("SHA-256", textEncoder.encode(expected))
  ]);
  const a = new Uint8Array(hashA);
  const b = new Uint8Array(hashB);
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) {
    diff |= a[i] ^ b[i];
  }
  return diff === 0;
}

function jsonResponse(payload, status, extraHeaders = {}) {
  return new Response(JSON.stringify(payload), {
    status,
    headers: { "Content-Type": "application/json", ...corsHeaders(), ...extraHeaders }
  });
}

function corsHeaders() {
  return {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "POST, GET, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type, x-aslen-token, x-aslen-model",
    "Access-Control-Expose-Headers": "X-Aslen-Auth-Warning"
  };
}
