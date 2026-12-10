// Supabase Edge Function: bezpieczne pobieranie i zapisywanie zdjęcia lokalizacji z Google Places API.
// Klucz GOOGLE_PLACES_API_KEY pozostaje wyłącznie po stronie serwera (nigdy nie trafia do APK ani do bazy).

import { createClient } from "https://esm.sh/@supabase/supabase-js@2.49.1";

interface ResolvePhotoPayload {
  machine_id?: number;
  store_name?: string;
  address?: string;
  latitude?: number;
  longitude?: number;
}

const PHOTO_RESOURCE_REGEX = /^places\/[A-Za-z0-9_.-]+\/photos\/[A-Za-z0-9_.-]+$/;
const MAX_IMAGE_BYTES = 2 * 1024 * 1024; // 2 MB

Deno.serve(async (req: Request) => {
  if (req.method !== "POST") {
    return jsonResponse({ error: "Method not allowed." }, 405);
  }

  try {
    const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
    const anonKey = Deno.env.get("SUPABASE_ANON_KEY") ?? "";
    const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
    const googleApiKey = (Deno.env.get("GOOGLE_PLACES_API_KEY") ?? "").trim();

    if (!googleApiKey) {
      return jsonResponse({ status: "unavailable", photo_url: null });
    }

    // Wymagaj zalogowanego użytkownika (chroni budżet Google Places przed anonimowym nadużyciem)
    const authHeader = req.headers.get("Authorization") ?? "";
    if (!authHeader.startsWith("Bearer ")) {
      return jsonResponse({ error: "Unauthorized." }, 401);
    }

    const userClient = createClient(supabaseUrl, anonKey, {
      global: { headers: { Authorization: authHeader } },
    });
    const { data: userData, error: userError } = await userClient.auth.getUser();
    if (userError || !userData?.user) {
      return jsonResponse({ error: "Unauthorized." }, 401);
    }

    const payload: ResolvePhotoPayload = await req.json();
    const machineId = payload.machine_id != null ? Number(payload.machine_id) : null;
    const storeName = String(payload.store_name ?? "").trim().slice(0, 120);
    const address = String(payload.address ?? "").trim().slice(0, 200);
    const latitude = Number(payload.latitude);
    const longitude = Number(payload.longitude);

    if (
      !storeName ||
      !Number.isFinite(latitude) ||
      !Number.isFinite(longitude) ||
      latitude < -90 ||
      latitude > 90 ||
      longitude < -180 ||
      longitude > 180
    ) {
      return jsonResponse({ error: "Invalid request parameters." }, 400);
    }

    const adminClient = createClient(supabaseUrl, serviceRoleKey);

    // Jeśli maszyna ma już zapisane zdjęcie w bazie, zwróć je bez ponownego pytania Google
    if (machineId != null && Number.isInteger(machineId) && machineId > 0) {
      const { data: existing } = await adminClient
        .from("machines")
        .select("id, photo_url")
        .eq("id", machineId)
        .maybeSingle();

      if (existing?.photo_url && String(existing.photo_url).startsWith("https://")) {
        return jsonResponse({ status: "found", photo_url: existing.photo_url });
      }
    }

    // 1. Zapytanie do Google Places API (New) — klucz nigdy nie opuszcza serwera
    const textQuery = address ? `${storeName} ${address}` : storeName;
    const searchRes = await fetch("https://places.googleapis.com/v1/places:searchText", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "X-Goog-Api-Key": googleApiKey,
        "X-Goog-FieldMask": "places.photos.name",
      },
      body: JSON.stringify({
        textQuery,
        maxResultCount: 1,
        locationBias: {
          circle: {
            center: { latitude, longitude },
            radius: 350.0,
          },
        },
      }),
    });

    if (searchRes.status === 429 || searchRes.status === 403) {
      return jsonResponse({ status: "quota_blocked", photo_url: null });
    }
    if (!searchRes.ok) {
      return jsonResponse({ status: "transient_error", photo_url: null });
    }

    const searchJson = await searchRes.json();
    const photoResourceName = String(searchJson?.places?.[0]?.photos?.[0]?.name ?? "");
    if (!photoResourceName) {
      return jsonResponse({ status: "not_found", photo_url: null });
    }
    if (!PHOTO_RESOURCE_REGEX.test(photoResourceName)) {
      return jsonResponse({ status: "not_found", photo_url: null });
    }

    // 2. Pobranie samych bajtów obrazu z /media (klucz w nagłówku)
    const mediaRes = await fetch(
      `https://places.googleapis.com/v1/${photoResourceName}/media?maxWidthPx=640`,
      {
        headers: { "X-Goog-Api-Key": googleApiKey },
        redirect: "follow",
      },
    );
    if (!mediaRes.ok) {
      return jsonResponse({ status: "transient_error", photo_url: null });
    }

    const contentType = (mediaRes.headers.get("content-type") ?? "image/jpeg").split(";")[0].trim();
    if (!["image/jpeg", "image/png", "image/webp"].includes(contentType)) {
      return jsonResponse({ status: "not_found", photo_url: null });
    }

    const buffer = new Uint8Array(await mediaRes.arrayBuffer());
    if (buffer.byteLength === 0 || buffer.byteLength > MAX_IMAGE_BYTES) {
      return jsonResponse({ status: "not_found", photo_url: null });
    }

    // 3. Zapis w naszym Supabase Storage — zero klucza API w zwracanym URL
    const ext = contentType === "image/png" ? "png" : contentType === "image/webp" ? "webp" : "jpg";
    const isExistingMachine = machineId != null && Number.isInteger(machineId) && machineId > 0;
    const objectPath = isExistingMachine
      ? `learned/machine_${machineId}.${ext}`
      : `proposals/preview_${userData.user.id}_${Date.now()}.${ext}`;

    const { error: uploadError } = await adminClient.storage
      .from("machine-photos")
      .upload(objectPath, buffer, {
        contentType,
        upsert: isExistingMachine,
      });

    if (uploadError) {
      console.error("resolve-place-photo upload failed:", uploadError.message);
      return jsonResponse({ status: "transient_error", photo_url: null });
    }

    const { data: publicUrlData } = adminClient.storage
      .from("machine-photos")
      .getPublicUrl(objectPath);
    const publicUrl = publicUrlData.publicUrl;

    if (isExistingMachine) {
      await adminClient
        .from("machines")
        .update({ photo_url: publicUrl })
        .eq("id", machineId)
        .or("photo_url.is.null,photo_url.eq.");
    }

    return jsonResponse({ status: "found", photo_url: publicUrl });
  } catch (err) {
    console.error("resolve-place-photo error:", err);
    return jsonResponse({ status: "transient_error", photo_url: null }, 500);
  }
});

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}
