<div align="center">

<img src="docs/play-store/feature-graphic-1024x500.png" alt="Kaucjomat.GO — banner aplikacji" width="100%" />

# ♻️ Kaucjomat.GO

**Społecznościowa aplikacja Android do znajdowania kaucjomatów w całej Polsce, sprawdzania ich szacowanego zapełnienia na żywo i nawigowania pieszo lub autem.**

![Platform](https://img.shields.io/badge/Android-API%2026--36-3DDC84?style=flat-square&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)
![MapLibre](https://img.shields.io/badge/MapLibre-11.13.5-396CB2?style=flat-square&logo=openstreetmap&logoColor=white)
![Supabase](https://img.shields.io/badge/Supabase-PostgreSQL%20%2B%20PostGIS-3ECF8E?style=flat-square&logo=supabase&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-FCM%20Push-FFCA28?style=flat-square&logo=firebase&logoColor=black)

[🔒 Polityka prywatności](https://serafineek.github.io/kaucjomat.GO/privacy-policy.html) • [📜 Regulamin](https://serafineek.github.io/kaucjomat.GO/terms.html) • [🗑️ Usuwanie konta](https://serafineek.github.io/kaucjomat.GO/account-deletion.html)

</div>

---

## ✨ Główne funkcje

### 🗺️ Dla użytkowników
- **Interaktywna mapa całej Polski (MapLibre + OpenFreeMap)** — inteligentne klastrowanie punktów wg dostępności, pinezki ze zdjęciem/statusem (`Działa`, `Prawie pełny`, `Pełny`, `Awaria`), centrowanie GPS oraz przycisk *„Szukaj w tym obszarze”*.
- **Wyszukiwarka i przewijalna lista najbliższych** — szybkie wyszukiwanie sklepów/adresów w całej Polsce, przewijalna lista **30 najbliższych kaucjomatów**, filtry (`Wszystkie`, `Sprawne`, `Niepełne`, `Najbliżej`) oraz przycisk **„Najbliższy wolny”**.
- **Wbudowana nawigacja Pieszo i Auto** — osobne trasy i realne czasy dojścia pieszo (`routed-foot`) oraz dojazdu samochodem (`routed-car`) z przełączaniem trybu na żywo i bezpośrednim przekazaniem trasy do Google Maps.
- **Płynna nawigacja i zachowanie stanu** — szybkie przesuwanie zakładek (`Mapa` ↔ `Ulubione` ↔ `Profil`) z gestem swipe, historia zakładek pod przyciskiem *Cofnij*, ochrona przed przypadkowym wyjściem (podwójne *Cofnij*) oraz zachowanie pozycji mapy i wyszukiwania po powrocie ze szczegółów.
- **Oddawanie opakowań i społeczność** — rejestracja oddanych opakowań (*„Oddałem opakowania”*) z dynamicznym szacowaniem zapełnienia kosza, zgłaszanie przepełnienia/awarii, opinie z oceną gwiazdkową, dodawanie własnych zdjęć oraz zgłaszanie nowych kaucjomatów.
- **Logowanie i personalizacja** — logowanie przez **Google** (Credential Manager) lub e-mail (z podglądem hasła, walidacją powtórzenia i potwierdzeniem e-mail), tryb gościa, **Ulubione**, tryb jasny/ciemny (*Eko Szmaragd*) oraz wbudowane aktualizacje **Google Play In-App Updates**.

### 🏪 Dla sklepów
- **Wniosek o weryfikację sklepu** — przypisanie kaucjomatu po nazwie podmiotu i NIP-ie do weryfikacji przez administratora.
- **Panel sklepu (Dashboard)** — statystyki zwrotów (`Dzisiaj`, `Miesiąc`, `Śr. opróżnianie`), wykres godzin szczytu, historia alertów, przełącznik powiadomień **PUSH (FCM)** przy przepełnieniu oraz akcja **„Oznacz automat jako opróżniony (0%)”**.

### 🛡️ Dla administratora
- **Moderacja i wnioski** — akceptacja/odrzucanie wniosków sklepów, zgłoszonych nowych kaucjomatów, zdjęć społeczności oraz zgłoszeń treści (DSA).
- **Zarządzanie mapą (CRUD)** — dodawanie, edycja i usuwanie punktów wraz z zarządzaniem zdjęciami w Supabase Storage.

---

## 🛠️ Stos technologiczny

| Warstwa | Technologie i biblioteki |
| :--- | :--- |
| 📱 **Platforma i język** | **Kotlin** `2.0.21`, **Android SDK** `minSdk 26` / `targetSdk 36` (Android 16), **AGP** `8.10.1`, **Gradle** `8.11.1` (JVM 17 / JBR 21), wsparcie stron natywnych 16 KB |
| 🎨 **Interfejs (UI)** | **Jetpack Compose** (`BOM 2024.12.01`), **Material Design 3**, **Navigation Compose** `2.8.5`, `HorizontalPager`, **Material Icons Extended**, **AndroidX SplashScreen** `1.0.1`, **Coil Compose** `2.7.0` |
| 🗺️ **Mapy, GPS i routing** | **MapLibre Android SDK** `11.13.5` (`TextureView`), **OpenFreeMap**, **Google Play Services Location** `21.3.0`, **OSM FOSSGIS / OSRM** (`routed-foot` + `routed-car`), **Mapillary API** (podgląd okolicy przez Edge Function) |
| ☁️ **Backend i baza danych** | **Supabase Kotlin SDK** `3.1.0` (`postgrest-kt`, `auth-kt`, `storage-kt`, `realtime-kt`), **PostgreSQL + PostGIS** (RLS, funkcje RPC, 18 migracji SQL), **Supabase Edge Functions** (Deno / TypeScript), **Ktor OkHttp** `3.0.3`, **Kotlinx Serialization** `1.7.3` |
| 🔐 **Auth, Push i Play** | **AndroidX Credential Manager** `1.3.0`, **Google Identity** `1.1.1`, **Firebase Cloud Messaging** (`BOM 33.7.0`), **Google Play In-App Updates** `2.1.0` (tryb elastyczny) |
| ✅ **Testy, bezpieczeństwo i CI/CD** | **JUnit 4** (`63` testy jednostkowe w `22` zestawach), **Android Lint** (`lintVitalRelease`), **R8 / ProGuard**, **GitHub Actions**, **GitHub Pages** (`docs/`) |

---

## 📸 Podgląd aplikacji

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/01_powitanie.png" alt="Ekran powitalny" width="180" /><br /><sub><b>Powitanie</b></sub></td>
    <td align="center"><img src="docs/screenshots/02_mapa.png" alt="Mapa kaucjomatów" width="180" /><br /><sub><b>Mapa i klastry</b></sub></td>
    <td align="center"><img src="docs/screenshots/03_podglad_kaucjomatu.png" alt="Podgląd kaucjomatu" width="180" /><br /><sub><b>Podgląd punktu</b></sub></td>
    <td align="center"><img src="docs/screenshots/04_szczegoly_kaucjomatu.png" alt="Szczegóły kaucjomatu" width="180" /><br /><sub><b>Szczegóły i zwrot</b></sub></td>
    <td align="center"><img src="docs/screenshots/05_profil.png" alt="Profil użytkownika" width="180" /><br /><sub><b>Profil i role</b></sub></td>
  </tr>
</table>

---

## 🏗️ Struktura projektu

```text
kaucjomat.GO/
├── app/src/main/java/com/kaucjomat/go/
│   ├── domain/          # Modele domenowe, kontrakty repozytoriów, przypadki użycia (FillEstimator, FilterMachinesUseCase)
│   ├── data/            # Repozytoria Supabase, routing OSRM, Google Sign-In, cache lokalny i dane trybu demo
│   ├── location/        # Obsługa GPS i zapisywanie ostatniej lokalizacji
│   ├── notifications/   # Serwis Firebase Cloud Messaging (alerty dla sklepów)
│   └── ui/              # Motyw Material 3, nawigacja (HorizontalPager + historia Cofnij), komponenty i ekrany
├── app/src/test/        # 22 zestawy testów jednostkowych (63 testy JUnit)
├── supabase/
│   ├── migrations/      # 18 migracji SQL (schemat PostGIS, RPC, RLS, moderacja, audyt bezpieczeństwa)
│   └── functions/       # Edge Functions: notify-store-overflow, resolve-place-photo
└── docs/                # GitHub Pages (Polityka prywatności, Regulamin, Usuwanie konta, potwierdzenie e-mail) i materiały Play Store
```

---

## 🚀 Uruchomienie lokalne i konfiguracja

### Wymagania
- **Android Studio** (zalecany **JDK 17 lub 21**, np. JetBrains Runtime 21; Gradle `8.11.1`)
- Opcjonalnie własny projekt **Supabase** oraz **Firebase** (bez kluczy aplikacja w trybie `debug` uruchamia się w trybie demo/offline).

### 1. Budowa i testy z terminala
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

### 2. Konfiguracja środowiska (`local.properties`)
Utwórz lub uzupełnij plik `local.properties` w katalogu głównym (plik jest ignorowany przez Git):

```properties
SUPABASE_URL=https://twoj-projekt.supabase.co
SUPABASE_ANON_KEY=twoj_klucz_anon
GOOGLE_WEB_CLIENT_ID=twoj_web_client_id.apps.googleusercontent.com
```

### 3. Baza danych i Edge Functions
- Wykonaj migracje z [`supabase/migrations/`](supabase/migrations/) w swoim projekcie Supabase.
- Wdróż funkcje z [`supabase/functions/`](supabase/functions/) (`notify-store-overflow`, `resolve-place-photo`).
- Szczegółowy opis konfiguracji Supabase + Firebase znajdziesz w [`docs/SUPABASE_FIREBASE_SETUP.md`](docs/SUPABASE_FIREBASE_SETUP.md).

---

## 📄 Dokumenty prawne i licencje otwarte

- 🔒 [Polityka prywatności (RODO)](https://serafineek.github.io/kaucjomat.GO/privacy-policy.html)
- 📜 [Regulamin aplikacji (DSA)](https://serafineek.github.io/kaucjomat.GO/terms.html)
- 🗑️ [Instrukcja usunięcia konta](https://serafineek.github.io/kaucjomat.GO/account-deletion.html)

Dane mapowe i trasy korzystają z otwartych źródeł: **© OpenStreetMap contributors** (ODbL), **OpenFreeMap**, **MapLibre** (BSD-2-Clause), **OSRM** (BSD-2-Clause) oraz **Mapillary** (CC BY-SA 4.0).
