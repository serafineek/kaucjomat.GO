// Supabase Edge Function: legalny, darmowy podgląd okolicy punktu z Mapillary (CC BY-SA 4.0)
// używany WYŁĄCZNIE jako fallback, gdy kaucjomat nie ma jeszcze zatwierdzonego zdjęcia społeczności.
// Token MAPILLARY_CLIENT_TOKEN pozostaje wyłącznie po stronie serwera.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2.49.1";

interface ResolvePhotoPayload {
  machine_id?: number;
  store_name?: string;
  address?: string;
  latitude?: number;
  longitude?: number;
}

interface MapillaryImage {
  id: string;
  thumb_1024_url?: string;
  thumb_256_url?: string;
  compass_angle?: number;
  is_pano?: boolean;
  computed_geometry?: {
    type?: string;
    coordinates?: [number, number]; // [lng, lat]
  };
}

const MAPILLARY_ATTRIBUTION = "Widok okolicy • Mapillary (CC BY-SA)";
const validatedApiKeys = new Set<string>();

async function isValidProjectApiKey(
  providedApiKey: string,
  expectedAnonKey: string,
  supabaseUrl: string,
): Promise<boolean> {
  if (!providedApiKey) return false;
  if (expectedAnonKey && providedApiKey === expectedAnonKey) return true;
  if (validatedApiKeys.has(providedApiKey)) return true;
  if (!supabaseUrl) return false;

  // Weryfikacja przeciwko bramce projektu (działa jednocześnie dla klucza legacy `anon` eyJ... oraz `sb_publishable_...`)
  try {
    const checkRes = await fetch(`${supabaseUrl.replace(/\/+$/, "")}/auth/v1/settings`, {
      method: "GET",
      headers: { apikey: providedApiKey },
    });
    if (checkRes.ok) {
      if (validatedApiKeys.size < 8) {
        validatedApiKeys.add(providedApiKey);
      }
      return true;
    }
  } catch (err) {
    console.error("API key verification error:", err);
  }
  return false;
}

Deno.serve(async (req: Request) => {
  if (req.method !== "POST") {
    return jsonResponse({ error: "Method not allowed." }, 405);
  }

  try {
    const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
    const anonKey = (Deno.env.get("SUPABASE_ANON_KEY") ?? "").trim();
    const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
    const mapillaryToken = (Deno.env.get("MAPILLARY_CLIENT_TOKEN") ?? "").trim();

    // Wymagaj poprawnego nagłówka apikey projektu Supabase (ochrona przed losowymi botami)
    const providedApiKey = (req.headers.get("apikey") ?? "").trim();
    const apiKeyValid = await isValidProjectApiKey(providedApiKey, anonKey, supabaseUrl);
    if (!apiKeyValid) {
      return jsonResponse({ error: "Unauthorized." }, 401);
    }

    const payload: ResolvePhotoPayload = await req.json();
    const machineId = payload.machine_id != null ? Number(payload.machine_id) : null;
    const latitude = Number(payload.latitude);
    const longitude = Number(payload.longitude);

    if (
      !Number.isFinite(latitude) ||
      !Number.isFinite(longitude) ||
      latitude < 48.5 ||
      latitude > 55.2 ||
      longitude < 13.8 ||
      longitude > 24.6
    ) {
      return jsonResponse({ error: "Invalid request parameters." }, 400);
    }

    // 1. Priorytet 1: jeśli kaucjomat ma już zatwierdzone zdjęcie społeczności/admina w bazie, zwróć je
    if (
      supabaseUrl &&
      serviceRoleKey &&
      machineId != null &&
      Number.isInteger(machineId) &&
      machineId > 0
    ) {
      const adminClient = createClient(supabaseUrl, serviceRoleKey);
      const { data: existing } = await adminClient
        .from("machines")
        .select("id, photo_url")
        .eq("id", machineId)
        .maybeSingle();

      const existingUrl = existing?.photo_url ? String(existing.photo_url).trim() : "";
      if (existingUrl.startsWith("https://") && !existingUrl.includes("key=")) {
        return jsonResponse({
          status: "found",
          photo_url: existingUrl,
          source: "community",
          attribution: null,
        });
      }
    }

    // 2. Priorytet 2: legalny podgląd ulicy z Mapillary (CC BY-SA 4.0) - bez kopiowania na serwer
    if (!mapillaryToken) {
      return jsonResponse({ status: "unavailable", photo_url: null });
    }

    // Najpierw wąski promień ~65 m; jeśli brak zdjęć, rozszerzamy do ~130 m
    let images = await queryMapillaryImages(latitude, longitude, 0.0006, 0.0010, mapillaryToken);
    if (images === "rate_limited") {
      return jsonResponse({ status: "quota_blocked", photo_url: null });
    }
    if (images === "error") {
      return jsonResponse({ status: "transient_error", photo_url: null });
    }

    if (images.length === 0) {
      const wider = await queryMapillaryImages(latitude, longitude, 0.0012, 0.0020, mapillaryToken);
      if (wider === "rate_limited") {
        return jsonResponse({ status: "quota_blocked", photo_url: null });
      }
      if (wider === "error") {
        return jsonResponse({ status: "transient_error", photo_url: null });
      }
      images = wider;
    }

    const best = pickBestMapillaryImage(images, latitude, longitude);
    if (!best) {
      return jsonResponse({ status: "not_found", photo_url: null });
    }

    const bestUrl = (best.thumb_1024_url || best.thumb_256_url || "").trim();
    if (!bestUrl.startsWith("https://")) {
      return jsonResponse({ status: "not_found", photo_url: null });
    }

    return jsonResponse({
      status: "found",
      photo_url: bestUrl,
      source: "mapillary",
      attribution: MAPILLARY_ATTRIBUTION,
    });
  } catch (err) {
    console.error("resolve-place-photo (mapillary) error:", err);
    return jsonResponse({ status: "transient_error", photo_url: null }, 500);
  }
});

async function queryMapillaryImages(
  lat: number,
  lng: number,
  latDelta: number,
  lngDelta: number,
  token: string,
): Promise<MapillaryImage[] | "rate_limited" | "error"> {
  const minLng = (lng - lngDelta).toFixed(6);
  const minLat = (lat - latDelta).toFixed(6);
  const maxLng = (lng + lngDelta).toFixed(6);
  const maxLat = (lat + latDelta).toFixed(6);

  const url =
    `https://graph.mapillary.com/images` +
    `?fields=id,thumb_1024_url,thumb_256_url,computed_geometry,compass_angle,is_pano` +
    `&bbox=${minLng},${minLat},${maxLng},${maxLat}` +
    `&limit=16`;

  const res = await fetch(url, {
    method: "GET",
    headers: {
      Authorization: `OAuth ${token}`,
    },
  });

  if (res.status === 429 || res.status === 401 || res.status === 403) {
    console.error("Mapillary API auth/quota status:", res.status);
    return "rate_limited";
  }
  if (!res.ok) {
    console.error("Mapillary API error status:", res.status);
    return "error";
  }

  const json = await res.json();
  const data = Array.isArray(json?.data) ? (json.data as MapillaryImage[]) : [];
  return data.filter((img) => Boolean(img.thumb_1024_url || img.thumb_256_url));
}

function pickBestMapillaryImage(
  images: MapillaryImage[],
  targetLat: number,
  targetLng: number,
): MapillaryImage | null {
  if (images.length === 0) return null;

  let bestImage: MapillaryImage | null = null;
  let bestScore = Number.POSITIVE_INFINITY;

  for (const img of images) {
    const coords = img.computed_geometry?.coordinates;
    if (!coords || coords.length < 2) {
      if (!bestImage) bestImage = img;
      continue;
    }

    const imgLng = Number(coords[0]);
    const imgLat = Number(coords[1]);
    if (!Number.isFinite(imgLat) || !Number.isFinite(imgLng)) continue;

    const distMeters = approxDistanceMeters(imgLat, imgLng, targetLat, targetLng);

    // Preferuj kadr skierowany w stronę punktu (albo panoramę 360°)
    let anglePenalty = 25;
    if (img.is_pano) {
      anglePenalty = 10;
    } else if (typeof img.compass_angle === "number" && Number.isFinite(img.compass_angle)) {
      const bearingToTarget = bearingDegrees(imgLat, imgLng, targetLat, targetLng);
      const diff = angularDifference(img.compass_angle, bearingToTarget);
      // 0° = kamera patrzy dokładnie na sklep; 180° = kamera patrzy w przeciwną stronę
      anglePenalty = (diff / 180) * 75;
    }

    const score = distMeters + anglePenalty;
    if (score < bestScore) {
      bestScore = score;
      bestImage = img;
    }
  }

  return bestImage;
}

function approxDistanceMeters(lat1: number, lng1: number, lat2: number, lng2: number): number {
  const dLat = (lat2 - lat1) * 111_320;
  const dLng = (lng2 - lng1) * 111_320 * Math.cos(((lat1 + lat2) / 2) * (Math.PI / 180));
  return Math.hypot(dLat, dLng);
}

function bearingDegrees(lat1: number, lng1: number, lat2: number, lng2: number): number {
  const phi1 = (lat1 * Math.PI) / 180;
  const phi2 = (lat2 * Math.PI) / 180;
  const dLambda = ((lng2 - lng1) * Math.PI) / 180;
  const y = Math.sin(dLambda) * Math.cos(phi2);
  const x = Math.cos(phi1) * Math.sin(phi2) - Math.sin(phi1) * Math.cos(phi2) * Math.cos(dLambda);
  return ((Math.atan2(y, x) * 180) / Math.PI + 360) % 360;
}

function angularDifference(a: number, b: number): number {
  const diff = Math.abs(a - b) % 360;
  return diff > 180 ? 360 - diff : diff;
}

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}
