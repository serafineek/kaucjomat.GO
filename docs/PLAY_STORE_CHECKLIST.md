# Checklista wydania Google Play — Kaucjomat.GO

## Co jest już gotowe w kodzie i bazie
- **Bezpieczeństwo backendu (Supabase):** migracje `0013_security_hardening.sql` (ochrona roli `admin`, limity anty-spamowe, blokada wycieku tokenów FCM, limity bucketu Storage 2 MB + MIME) i `0014_ugc_content_reports.sql` (moderacja UGC).
- **Edge Functions:** `notify-store-overflow` (wymaga `x-webhook-secret`) i `resolve-place-photo` (klucz Google Places wyłącznie po stronie serwera).
- **Zgodność z polityką UGC Google Play:** zgłaszanie opinii i zdjęć (ikona flagi → `ReportContentDialog` → `report_ugc_content`).
- **Zgodność z Android 16 (API 36) i 16 KB:** `compileSdk = 36`, `targetSdk = 36`, `useLegacyPackaging = false` dla bibliotek natywnych (MapLibre), `usesCleartextTraffic = false` + `network_security_config.xml`, R8/ProGuard i blokada `bundleRelease` bez kluczy Supabase.
- **Ikony, grafiki i teksty do sklepu:** adaptacyjne ikony z warstwą `<monochrome>`, gotowa ikona `512×512` (`docs/play-store/icon-512x512.png`), grafika główna `1024×500` (`docs/play-store/feature-graphic-1024x500.png`) oraz teksty/odpowiedzi do ankiet (`docs/play-store/STORE_LISTING_PL.md`).
- **Polityka prywatności i usuwanie konta:** `docs/privacy-policy.html`, `docs/account-deletion.html` (gotowe pod GitHub Pages) oraz usuwanie konta w aplikacji (`Profil → Usuń konto trwale`).

## Kroki do wykonania przed wrzuceniem `.aab` do Google Play Console
1. **Włącz GitHub Pages dla polityki prywatności i usuwania konta (2 kliknięcia):**
   - Na GitHubie wejdź w **Settings → Pages → Build and deployment → Deploy from a branch → `main` / `/docs`**.
   - Uzyskasz dwa publiczne adresy HTTPS do wklejenia w Google Play Console:
     - Polityka prywatności: `https://serafineek.github.io/kaucjomat.GO/privacy-policy.html`
     - Usuwanie konta (Data Safety): `https://serafineek.github.io/kaucjomat.GO/account-deletion.html`
2. **Wdróż backend Supabase:**
   - Uruchom migracje `0013_security_hardening.sql` oraz `0014_ugc_content_reports.sql`.
   - Ustaw w Supabase Secrets `OVERFLOW_WEBHOOK_SECRET` i `GOOGLE_PLACES_API_KEY`, wdróż `notify-store-overflow` i `resolve-place-photo` oraz podepnij Database Webhook na `INSERT` w `public.alerts` z nagłówkiem `x-webhook-secret`.
3. **Wygeneruj klucz podpisujący (`release-keystore.jks`) i uzupełnij `keystore.properties`:**
   ```powershell
   keytool -genkey -v -keystore release-keystore.jks -keyalg RSA -keysize 2048 -validity 10000 -alias kaucjomat-release
   ```
4. **Zbuduj paczkę `.aab` (z uzupełnionym `SUPABASE_URL`, `SUPABASE_ANON_KEY`, `GOOGLE_WEB_CLIENT_ID` w `local.properties`):**
   ```powershell
   .\gradlew.bat bundleRelease
   ```
   Plik wynikowy: `app/build/outputs/bundle/release/app-release.aab`. Zweryfikuj w *Android Studio → Build → Analyze APK*, że `libmaplibre.so` ma wyrównanie **16 KB**, oraz przetestuj podpisany build `release` na fizycznym telefonie.
5. **Konfiguracja Google Play Console & SHA-1:**
   - Wgraj `.aab` do *Testów wewnętrznych / zamkniętych*.
   - **WAŻNE dla logowania Google:** skopiuj **SHA-1 certyfikatu podpisywania aplikacji przez Google Play** (*Play Console → Konfiguracja → Podpisywanie aplikacji*) i dodaj go w **Google Cloud Console (OAuth Android)** oraz **Firebase Console**.
   - Wypełnij formularze *Data safety* (lokalizacja przybliżona/dokładna, e-mail, zdjęcia, token FCM), *App access* (podaj konto testowe dla recenzenta Google, jeśli sprawdza funkcje po zalogowaniu!) i *Content rating*.
