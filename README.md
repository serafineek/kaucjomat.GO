# kaucjomat.GO

Aplikacja Android (**Kotlin + Jetpack Compose + Material Design 3**) ułatwiająca wyszukiwanie najbliższych kaucjomatów, sprawdzanie ich szacowanego zapełnienia w czasie rzeczywistym, zgłaszanie oddanych opakowań oraz obsługę punktów z poziomu sklepu i administratora.

## Główne funkcje

### Dla użytkowników
- **Mapa interaktywna (MapLibre GL + OpenFreeMap)**: piny ze statusem (`Działa`, `Prawie pełny`, `Pełny`, `Awaria`), pozycja GPS użytkownika, wyszukiwarka tekstowa oraz szybkie filtry (`Wszystkie`, `Sprawne`, `Najbliżej`).
- **Podgląd i szczegóły kaucjomatu**: szacowany procent zapełnienia kosza, godziny otwarcia, odległość od użytkownika, nawigacja w zewnętrznej aplikacji mapowej, miniaturka i pełnoekranowy podgląd zdjęcia z możliwością wgrania nowej fotografii.
- **Szacowanie zapełnienia po ruchu użytkowników**: akcja **„Oddałem opakowania”** rejestruje oddane opakowania (`returns_log` / `record_package_return`) i dynamicznie aktualizuje zapełnienie względem pojemności automatu.
- **Zgłoszenia i opinie**: zgłaszanie przepełnienia (100%) lub awarii (`submit_machine_report`), oceny gwiazdkowe oraz komentarze.
- **Ulubione**: zapisywanie często odwiedzanych automatów w lokalnym magazynie.

### Dla sklepów
- **Wniosek o dostęp (`StoreApplicationScreen`)**: zgłoszenie firmy (nazwa sklepu, NIP, wybór automatu) do akceptacji administratora.
- **Panel sklepu (`StoreDashboardScreen`)**: wskaźniki KPI (`Dzisiaj`, `Miesiąc`, `Śr. opróżnianie`), wykres obłożenia w godzinach szczytu (`get_store_machine_stats`), historia alertów (`alerts`), przełącznik powiadomień PUSH oraz przycisk **„Oznacz automat jako opróżniony (0%)”** (`mark_machine_emptied`).

### Dla administratora
- **Weryfikacja wniosków (`AdminRequestsScreen`)**: akceptacja i odrzucanie zgłoszeń sklepów (`review_store_application` z automatyczną promocją roli do `sklep` i przypisaniem `store_owner_id`).
- **Zarządzanie punktami na mapie (`AdminMachinesScreen`)**: dodawanie, edycja (wraz ze zdjęciem z galerii lub URL) i usuwanie kaucjomatów.

### Tryb testowy / demo
- W konfiguracji debug lub bez kluczy Supabase aplikacja działa na lokalnym zestawie startowym (`SampleMachines`, `SampleStoreStats`, `SampleStoreAlerts`, `SampleStoreApplications`) i udostępnia w **Profilu** szybki przełącznik ról (`Użytkownik` / `Sklep` / `Admin`).

## Stos technologiczny

- **UI**: Jetpack Compose (`compose-bom:2024.12.01`), Material Design 3, Navigation Compose `2.8.5`, Coil `2.7.0`
- **Mapy i lokalizacja**: MapLibre Android SDK `11.13.5`, Google Play Services Location `21.3.0`
- **Backend / Chmura**: Supabase Kotlin SDK `3.1.0` (`postgrest-kt`, `auth-kt`, `storage-kt`, `realtime-kt`), Ktor OkHttp `3.0.3`, Kotlinx Serialization `1.7.3`
- **Baza danych**: PostgreSQL + PostGIS (Supabase) z RLS, funkcjami RPC, Realtime oraz Storage (`machine-photos`)

## Struktura projektu

- `app/src/main/java/com/kaucjomat/go/domain/` — modele domenowe (`Machine`, `StoreAlert`, `StoreApplication`, `StoreStats`, `UserRole`) i kontrakty repozytoriów oraz przypadki użycia (`FillEstimator`, `FilterMachinesUseCase`).
- `app/src/main/java/com/kaucjomat/go/data/` — lokalne źródła trybu demo (`local/`), DTO (`remote/dto/`), klient Supabase i implementacje repozytoriów (`repository/`).
- `app/src/main/java/com/kaucjomat/go/ui/` — nawigacja, motyw Material 3 (`Eko Szmaragd`), komponenty współdzielone oraz ekrany (`map`, `favorites`, `details`, `profile`, `store`, `admin`).
- `supabase/migrations/` — migracje SQL od `0001_initial_schema.sql` do `0006_empty_machine_rpc.sql` oraz `supabase/seed.sql`.

## Uruchomienie lokalne i konfiguracja

1. Otwórz repozytorium w **Android Studio** (zalecany JDK 17–21 dla Gradle `8.11.1`) lub zbuduj z terminala:
   ```powershell
   .\gradlew.bat testDebugUnitTest assembleDebug
   ```
2. Aby połączyć aplikację z własnym projektem **Supabase**:
   - Wykonaj w SQL Editor kolejno migracje z katalogu `supabase/migrations/` (`0001`–`0006`) oraz opcjonalnie `supabase/seed.sql`.
   - Dodaj w pliku `local.properties` w katalogu głównym projektu:
     ```properties
     SUPABASE_URL=https://twoj-projekt.supabase.co
     SUPABASE_ANON_KEY=twoj_klucz_anon
     ```
3. Bez wpisanych kluczy w `local.properties` aplikacja uruchamia się w trybie offline/demo na predefiniowanych kaucjomatach z Rzeszowa.

## Zrzuty ekranu

Katalog [`docs/screenshots/`](docs/screenshots/README.md) jest przygotowany na finalne zrzuty ekranu z urządzenia lub emulatora:

| Ekran | Plik docelowy |
| :--- | :--- |
| Mapa z pinami i podglądem | `docs/screenshots/01_mapa_podglad.png` |
| Szczegóły kaucjomatu i oddawanie opakowań | `docs/screenshots/02_szczegoly_zwrot.png` |
| Panel sklepu (KPI, szczyt, alerty) | `docs/screenshots/03_panel_sklepu.png` |
| Panel admina (wnioski i CRUD) | `docs/screenshots/04_panel_admina.png` |
