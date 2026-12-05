// Supabase Edge Function: wysyłka powiadomienia PUSH (FCM HTTP v1) do sklepu po przepełnieniu automatu

import { createClient } from "https://esm.sh/@supabase/supabase-js@2.49.1";

interface OverflowPayload {
  machine_id?: number;
  title?: string;
  message?: string;
  record?: {
    id?: number;
    machine_id?: number;
    title?: string;
    message?: string;
    is_resolved?: boolean;
  };
}

interface ServiceAccount {
  project_id: string;
  client_email: string;
  private_key: string;
}

const CORS_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: CORS_HEADERS });
  }

  try {
    const payload: OverflowPayload = await req.json();
    const record = payload.record;
    if (record?.is_resolved) {
      return jsonResponse({ skipped: true, reason: "Alert już rozwiązany." });
    }

    const machineId = Number(record?.machine_id ?? payload.machine_id);
    if (!Number.isFinite(machineId) || machineId <= 0) {
      return jsonResponse({ error: "Brak poprawnego machine_id." }, 400);
    }

    const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
    const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
    const supabase = createClient(supabaseUrl, serviceRoleKey);

    const { data: machine, error: machineError } = await supabase
      .from("machines")
      .select("id, name, store_name, address, store_owner_id")
      .eq("id", machineId)
      .single();

    if (machineError || !machine?.store_owner_id) {
      return jsonResponse({ skipped: true, reason: "Automat nie ma przypisanego konta sklepu." });
    }

    const { data: tokens } = await supabase
      .from("device_tokens")
      .select("fcm_token")
      .eq("user_id", machine.store_owner_id)
      .eq("push_enabled", true);

    if (!tokens || tokens.length === 0) {
      return jsonResponse({ skipped: true, reason: "Brak aktywnych tokenów FCM sklepu." });
    }

    const serviceAccountRaw = Deno.env.get("FIREBASE_SERVICE_ACCOUNT_JSON");
    if (!serviceAccountRaw) {
      return jsonResponse({ error: "Brak sekretu FIREBASE_SERVICE_ACCOUNT_JSON." }, 500);
    }

    const serviceAccount = JSON.parse(serviceAccountRaw) as ServiceAccount;
    const accessToken = await createGoogleAccessToken(serviceAccount);

    const title = record?.title ?? payload.title ?? "Kaucjomat pełny – wymagana obsługa";
    const body =
      record?.message ??
      payload.message ??
      `Automat przy ${machine.store_name} (${machine.address}) wymaga opróżnienia.`;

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
    await supabase.from("push_dispatch_log").insert({
      alert_id: record?.id ?? null,
      machine_id: machine.id,
      recipient_user_id: machine.store_owner_id,
      status: deliveredCount > 0 ? "sent" : "failed",
      error_message: deliveredCount > 0 ? null : JSON.stringify(results),
    });

    return jsonResponse({ delivered: deliveredCount, total: tokens.length });
  } catch (err) {
    return jsonResponse({ error: String(err) }, 500);
  }
});

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...CORS_HEADERS, "Content-Type": "application/json" },
  });
}

async function createGoogleAccessToken(sa: ServiceAccount): Promise<string> {
  const now = Math.floor(Date.now() / 1000);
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
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion: jwt,
    }),
  });
  const tokenJson = await tokenRes.json();
  if (!tokenJson.access_token) {
    throw new Error(`Nie udało się pobrać tokena Google OAuth2: ${JSON.stringify(tokenJson)}`);
  }
  return tokenJson.access_token as string;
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
