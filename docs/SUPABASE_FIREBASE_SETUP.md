# Konfiguracja ręczna usług zewnętrznych (Supabase, Firebase, Google Play)

Wszystkiemu, czego nie da się wyklikać z poziomu kodu aplikacji, poświęcona jest poniższa checklista końcowa.

## 1. Supabase (baza danych, Auth, Storage, Edge Function)
1. **Wykonaj migracje SQL** w Supabase Dashboard -> *SQL Editor* kolejno:
   - `supabase/migrations/0001_initial_schema.sql`
   - `supabase/migrations/0002_rls_realtime_storage.sql`
   - `supabase/migrations/0003_returns_and_capacity.sql`
   - `supabase/migrations/0004_admin_review_application_rpc.sql`
   - `supabase/migrations/0005_store_stats_rpc.sql`
   - `supabase/migrations/0006_empty_machine_rpc.sql`
   - `supabase/migrations/0007_push_notification_trigger.sql`
   - `supabase/migrations/0008_machine_proposals.sql`
   - `supabase/migrations/0009_proposal_photo_url.sql`
   - `supabase/migrations/0010_machine_photo_learning_rpc.sql`
   - `supabase/migrations/0011_google_auth_profile_trigger.sql`
   - Opcjonalnie: `supabase/seed.sql` (startowe kaucjomaty na terenie całego Podkarpacia).
2. **Uzupełnij `local.properties`** w katalogu głównym repozytorium:
   ```properties
   SUPABASE_URL=https://twoj-projekt.supabase.co
   SUPABASE_ANON_KEY=twoj_klucz_anon
   GOOGLE_PLACES_API_KEY=opcjonalny_klucz_google_places_api
   GOOGLE_WEB_CLIENT_ID=id_klienta_web_oauth.apps.googleusercontent.com
   ```
   *(Po dodaniu `GOOGLE_PLACES_API_KEY` aplikacja automatycznie pobiera prawdziwe zdjęcia lokalizacji z Google Maps zamiast zapasowych ikon sieci.)*
   *(Po dodaniu `GOOGLE_WEB_CLIENT_ID` oraz włączeniu providera Google w **Authentication -> Providers -> Google** w Supabase aplikacja obsługuje natywne logowanie przez Google Credential Manager.)*
3. **Wdróż Edge Function `notify-store-overflow`**:
   ```powershell
   supabase functions deploy notify-store-overflow
   supabase secrets set FIREBASE_SERVICE_ACCOUNT_JSON='{"project_id":...}'
   ```
4. **Database Webhook (zalecane)**: w Supabase Dashboard -> *Database -> Webhooks* utwórz webhook wywołujący Edge Function `notify-store-overflow` przy zdarzeniu `INSERT` na tabeli `public.alerts` (zadziała zarówno dla zgłoszeń pełnego kosza, jak i osiągnięcia 100% przez `record_package_return`).

## 2. Firebase Cloud Messaging (FCM)
1. W Firebase Console utwórz projekt i dodaj aplikację Android o package name `com.kaucjomat.go`.
2. Pobierz `google-services.json` i wrzuć go do katalogu `app/google-services.json` (plugin `com.google.gms.google-services` aktywuje się automatycznie przy kolejnym buildzie Gradle).
3. W *Project Settings -> Service accounts* wygeneruj nowy klucz prywatny JSON i zapisz jego treść w sekrecie Supabase `FIREBASE_SERVICE_ACCOUNT_JSON`.

## 3. Google Play Release
- Pełna instrukcja podpisu (`release-keystore.jks` / `keystore.properties`) i publikacji `.aab` znajduje się w [`docs/PLAY_STORE_CHECKLIST.md`](PLAY_STORE_CHECKLIST.md).
