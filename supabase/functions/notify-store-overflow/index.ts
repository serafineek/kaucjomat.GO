// Supabase Edge Function: wysyłka powiadomienia PUSH (FCM HTTP v1) po przepełnieniu automatu.
// Wywoływana WYŁĄCZNIE przez Supabase Database Webhook (INSERT na public.alerts) z nagłówkiem x-webhook-secret.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2.49.1";

interface OverflowWebhookPayload {
  record?: {
    id?: number;
    machine_id?: number;
    is_resolved?: boolean;
  };
}

interface ServiceAccount {
  project_id: string;
  client_email: string;
  private_key: string;
}

// Cache tokena OAuth2 w pamięci izolatu (ważny 60 min, odświeżany 5 min przed wygaśnięciem)
let cachedAccessToken: { token: string; expiresAtMs: number } | null = null;

Deno.serve(async (req: Request) => {
  if (req.method !== "POST") {
    return jsonResponse({ error: "Method not allowed." }, 405);
  }

  const expectedSecret = (Deno.env.get("OVERFLOW_WEBHOOK_SECRET") ?? "").trim();
  const providedSecret = (req.headers.get("x-webhook-secret") ?? "").trim();
  if (!expectedSecret || !timingSafeEqual(expectedSecret, providedSecret)) {
    return jsonResponse({ error: "Unauthorized." }, 401);
  }

  try {
    const payload: OverflowWebhookPayload = await req.json();
    const record = payload.record;
    if (record?.is_resolved) {
      return jsonResponse({ skipped: true });
    }

    const alertId = Number(record?.id);
    if (!Number.isInteger(alertId) || alertId <= 0) {
      return jsonResponse({ error: "Invalid alert record id." }, 400);
    }

    const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
    const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
    const supabase = createClient(supabaseUrl, serviceRoleKey);

    // Pobierz prawdziwy, świeży alert bezpośrednio z bazy (nie ufaj tytułowi/treści z body)
    const fiveMinutesAgoIso = new Date(Date.now() - 5 * 60 * 1000).toISOString();
    const { data: alertRow, error: alertError } = await supabase
      .from("alerts")
      .select("id, machine_id, title, message, is_resolved, created_at")
      .eq("id", alertId)
      .eq("is_resolved", false)
      .gte("created_at", fiveMinutesAgoIso)
      .single();

    if (alertError || !alertRow) {
      return jsonResponse({ skipped: true });
    }

    const { data: machine, error: machineError } = await supabase
      .from("machines")
      .select("id, name, store_name, address, store_owner_id")
      .eq("id", alertRow.machine_id)
      .single();

    if (machineError || !machine?.store_owner_id) {
      return jsonResponse({ skipped: true });
    }

    const { data: tokens } = await supabase
      .from("device_tokens")
      .select("fcm_token")
      .eq("user_id", machine.store_owner_id)
      .eq("push_enabled", true);

    if (!tokens || tokens.length === 0) {
      return jsonResponse({ skipped: true });
    }

    const serviceAccountRaw = Deno.env.get("FIREBASE_SERVICE_ACCOUNT_JSON");
    if (!serviceAccountRaw) {
      console.error("Missing FIREBASE_SERVICE_ACCOUNT_JSON secret");
      return jsonResponse({ error: "Server configuration error." }, 500);
    }

    const serviceAccount = JSON.parse(serviceAccountRaw) as ServiceAccount;
    const accessToken = await getGoogleAccessToken(serviceAccount);

    const title = String(alertRow.title || "Kaucjomat pełny – wymagana obsługa").slice(0, 120);
    const body = String(
      alertRow.message || `Automat przy ${machine.store_name} (${machine.address}) wymaga opróżnienia.`,
    ).slice(0, 300);

    const results = await Promise.all(
      tokens.map(async ({ fcm_token }) => {
        const res = await fetch(
          `https://fcm.googleapis.com/v1/projects/${serviceAccount.project_id}/messages:send`,
          {
            method: "POST",
            headers: {
              Authorization: `Bearer ${accessToken}`,
              "Content-Type": "application/json",
            },
            body: JSON.stringify({
              message: {
                token: fcm_token,
                notification: { title, body },
                data: {
                  machine_id: String(machine.id),
                  machine_name: machine.name,
                },
                android: {
                  priority: "high",
                  notification: { channel_id: "kaucjomat_alerts" },
                },
              },
            }),
          },
        );
        return { ok: res.ok, status: res.status };
      }),
    );

    const deliveredCount = results.filter((r) => r.ok).length;
    const { error: logError } = await supabase.from("push_dispatch_log").insert({
      alert_id: alertRow.id,
      machine_id: machine.id,
      recipient_user_id: machine.store_owner_id,
      status: deliveredCount > 0 ? "sent" : "failed",
      error_message: deliveredCount > 0 ? null : JSON.stringify(results),
    });

    if (logError) {
      console.error("Failed to write push_dispatch_log:", logError.message);
    }

    return jsonResponse({ delivered: deliveredCount, total: tokens.length });
  } catch (err) {
    console.error("notify-store-overflow error:", err);
    return jsonResponse({ error: "Internal server error." }, 500);
  }
});

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}

function timingSafeEqual(a: string, b: string): boolean {
  const aBytes = new TextEncoder().encode(a);
  const bBytes = new TextEncoder().encode(b);
  if (aBytes.length !== bBytes.length) return false;
  let diff = 0;
  for (let i = 0; i < aBytes.length; i++) {
    diff |= aBytes[i] ^ bBytes[i];
  }
  return diff === 0;
}

async function getGoogleAccessToken(sa: ServiceAccount): Promise<string> {
  const nowMs = Date.now();
  if (cachedAccessToken && cachedAccessToken.expiresAtMs > nowMs + 5 * 60 * 1000) {
    return cachedAccessToken.token;
  }

  const now = Math.floor(nowMs / 1000);
  const header = base64UrlEncode(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const claimSet = base64UrlEncode(
    JSON.stringify({
      iss: sa.client_email,
      scope: "https://www.googleapis.com/auth/firebase.messaging",
      aud: "https://oauth2.googleapis.com/token",
      iat: now,
      exp: now + 3600,
    }),
  );
  const unsignedJwt = `${header}.${claimSet}`;
  const key = await importPkcs8PrivateKey(sa.private_key);
  const signature = await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5",
    key,
    new TextEncoder().encode(unsignedJwt),
  );
  const jwt = `${unsignedJwt}.${base64UrlEncodeBytes(new Uint8Array(signature))}`;

  const tokenRes = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:grant-type:jwt-bearer",
      assertion: jwt,
    }),
  });
  const tokenJson = await tokenRes.json();
  if (!tokenRes.ok || !tokenJson.access_token) {
    console.error("Google OAuth2 token failure:", tokenRes.status);
    throw new Error("OAuth2 token request failed");
  }

  const expiresInSec = Number(tokenJson.expires_in ?? 3600);
  cachedAccessToken = {
    token: tokenJson.access_token as string,
    expiresAtMs: nowMs + expiresInSec * 1000,
  };
  return cachedAccessToken.token;
}

async function importPkcs8PrivateKey(pem: string): Promise<CryptoKey> {
  const cleaned = pem
    .replace("-----BEGIN PRIVATE KEY-----", "")
    .replace("-----END PRIVATE KEY-----", "")
    .replace(/\s+/g, "");
  const binary = Uint8Array.from(atob(cleaned), (c) => c.charCodeAt(0));
  return crypto.subtle.importKey(
    "pkcs8",
    binary.buffer,
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"],
  );
}

function base64UrlEncode(text: string): string {
  return base64UrlEncodeBytes(new TextEncoder().encode(text));
}

function base64UrlEncodeBytes(bytes: Uint8Array): string {
  const bin = Array.from(bytes, (b) => String.fromCharCode(b)).join("");
  return btoa(bin).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}
