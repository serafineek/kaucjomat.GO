# Checklista wydania Google Play — kaucjomat.GO

## Co jest już skonfigurowane w kodzie
- Adaptacyjne ikony wektorowe aplikacji (`ic_launcher`, `ic_launcher_round`).
- Splash Screen API (`androidx.core:core-splashscreen` + `Theme.KaucjomatGo.Splash`).
- Konfiguracja `release` z włączonym R8 (`isMinifyEnabled = true`, `isShrinkResources = true`) oraz regułami w `app/proguard-rules.pro`.
- Obsługa podpisu produkcyjnego przez plik `keystore.properties` (wzór: `keystore.properties.example`).
- Szkic dokumentu `PRIVACY_POLICY.md` do opublikowania pod publicznym adresem URL.

## Kroki do wykonania ręcznie przed wrzuceniem paczki `.aab`
1. **Wygeneruj prywatny klucz podpisujący (`release-keystore.jks`)**:
   ```powershell
   keytool -genkey -v -keystore release-keystore.jks -keyalg RSA -keysize 2048 -validity 10000 -alias kaucjomat-release
   ```
   (albo w Android Studio: *Build -> Generate Signed Bundle / APK -> Create new...*).
2. **Skonfiguruj `keystore.properties`**: skopiuj `keystore.properties.example` jako `keystore.properties` i uzupełnij hasła oraz ścieżkę do pliku `.jks`.
3. **Zbuduj paczkę `.aab` do Sklepu Play**:
   ```powershell
   .\gradlew.bat bundleRelease
   ```
   Wynikowy plik znajdziesz w `app/build/outputs/bundle/release/app-release.aab`.
4. **Google Play Console**:
   - Utwórz aplikację, wgraj `app-release.aab` na ścieżkę testów wewnętrznych (*Internal testing*).
   - Opublikuj `PRIVACY_POLICY.md` (np. przez GitHub Pages) i wklej URL w sekcji *App content -> Privacy policy*.
   - Wypełnij formularz *Data safety* (lokalizacja przybliżona/dokładna, e-mail konta, zdjęcia automatów, token powiadomień).
   - Dodaj zrzuty ekranu (min. 2 formaty telefonu) z `docs/screenshots/`.
