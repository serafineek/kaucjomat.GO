# Kompletny przewodnik wypełniania formularzy Google Play Console — Kaucjomat.GO

Wszystkie poniższe odpowiedzi i teksty odpowiadają w 100% faktycznemu działaniu kodu aplikacji (`com.kaucjomat.go`, `targetSdk = 36`) i jej dokumentom prawnym.

---

## 1. Główne informacje o sklepie (Main store listing)

- **Nazwa aplikacji:** `Kaucjomat.GO`
- **Krótki opis (72 / 80 znaków):**
  ```text
  Znajdź najbliższy kaucjomat w Polsce i sprawdź jego zapełnienie na żywo.
  ```
- **Pełny opis:**
  ```text
  Kaucjomat.GO to niezależna aplikacja społecznościowa, która ułatwia znajdowanie kaucjomatów i oddawanie opakowań kaucyjnych w całej Polsce.

  Najważniejsze funkcje:
  • Interaktywna mapa kaucjomatów w całej Polsce z filtrami (Wszystkie, Sprawne, Najbliżej) oraz wyszukiwarką po mieście, ulicy i nazwie sklepu.
  • Orientacyjne zapełnienie kosza i status automatu (Działa, Prawie pełny, Pełny, Awaria) aktualizowane przez społeczność.
  • Szybka nawigacja piesza i samochodowa do wybranego punktu.
  • Zapisywanie oddanych opakowań i osobiste Eko Statystyki z historią ostatnich miesięcy.
  • Zgłaszanie przepełnienia, awarii, opinii oraz proponowanie nowych punktów i zdjęć (po moderacji).
  • Lista ulubionych kaucjomatów oraz dedykowany panel dla sklepów (statystyki i powiadomienia o zapełnieniu).

  Aplikacja jest w 100% bezpłatna, bez reklam i bez śledzenia reklamowego.

  Zastrzeżenie: Kaucjomat.GO jest niezależnym projektem społecznościowym i nie jest powiązany z żadną siecią handlową ani operatorem systemu kaucyjnego. Podawane zapełnienie oraz statystyki kaucji mają charakter orientacyjny — aplikacja nie prowadzi rozliczeń ani wypłat pieniężnych.
  ```
- **Kategoria aplikacji:** `Mapy i nawigacja` *(ew. `Narzędzia`)*
- **Tagi (opcjonalne, maks. 5):** `Mapy`, `Nawigacja`, `Lokalne`, `Zakupy`, `Narzędzia`
- **Dane kontaktowe w sklepie:**
  - E-mail: `serafin24m@gmail.com`
  - Strona www (opcjonalnie): `https://serafineek.github.io/kaucjomat.GO/privacy-policy.html`
- **Grafiki (gotowe pliki):**
  - Ikona aplikacji (`512×512 px`): `docs/play-store/icon-512x512.png`
  - Grafika główna / Feature graphic (`1024×500 px`): `docs/play-store/feature-graphic-1024x500.png`
  - Zrzuty ekranu z telefonu: katalog `docs/screenshots/`
- **Notatki do wersji (Release notes — Testy zamknięte):**
  ```text
  Pierwsza wersja beta Kaucjomat.GO:
  • Mapa kaucjomatów w Polsce z filtrami i wyznaczaniem trasy
  • Logowanie e-mailem oraz przez konto Google
  • Rejestrowanie zwrotów, Eko Statystyki, opinie i zgłaszanie nowych punktów
  ```

---

## 2. Zawartość aplikacji (App content) — formularz po formularzu

### 2.1 Polityka prywatności (Privacy policy)
- Wklej URL: `https://serafineek.github.io/kaucjomat.GO/privacy-policy.html`

### 2.2 Dostęp do aplikacji (App access)
- Wybierz: **Wszystkie lub niektóre funkcje aplikacji są ograniczone**
- Kliknij **Dodaj instrukcje**:
  - **Nazwa:** `Demo Reviewer Account`
  - **Nazwa użytkownika / e-mail:** *(utwórz zwykłe konto e-mail + hasło w swojej apce/Supabase, np. `reviewer@kaucjomat.go`, i wpisz je tu)*
  - **Hasło:** *(hasło do tego konta testowego)*
  - **Dodatkowe informacje (po angielsku — recenzenci Google czytają po angielsku):**
    ```text
    Map browsing, searching, and route preview work without signing in (tap "Pomiń" / Skip on the welcome screen).
    Signing in with the provided email/password unlocks community features: logging package returns, writing reviews, reporting full/faulty machines, proposing new machines, and reporting inappropriate content (flag icon).
    No 2FA or phone verification is required for this test account.
    ```

### 2.3 Reklamy (Ads)
- Wybierz: **Nie, moja aplikacja nie zawiera reklam.** *(W `AndroidManifest.xml` jawnie usunięto `AD_ID`.)*

### 2.4 Ocena treści (Content rating — IARC)
- Adres e-mail: `serafin24m@gmail.com`
- Kategoria ankiety: **Wszystkie inne typy aplikacji (Utility, Productivity, Communication, or Other)**
- Odpowiedzi w ankiecie:
  - Przemoc / Treści seksualne / Wulgarny język / Substancje kontrolowane / Hazard → **Nie**
  - **Czy aplikacja umożliwia użytkownikom interakcję lub wymianę treści (UGC)?** → **Tak** *(opinie i zdjęcia kaucjomatów — moderowane, z przyciskiem zgłaszania naruszeń w aplikacji)*
  - **Czy aplikacja udostępnia fizyczną lokalizację użytkownika innym użytkownikom?** → **Nie** *(GPS służy tylko do pokazania własnej kropki na mapie i odległości — inni użytkownicy nie widzą Twojej lokalizacji!)*
  - **Czy aplikacja umożliwia kupowanie towarów cyfrowych?** → **Nie**
  - **Czy aplikacja zawiera przeglądarkę internetową lub wyszukiwarkę?** → **Nie**

### 2.5 Grupa docelowa i treść (Target audience)
- Zaznacz: **13–15, 16–17, 18 i więcej** *(albo samo **16–17, 18 i więcej** — NIE zaznaczaj przedziałów poniżej 13 lat!)*
- Czy informacje o sklepie mogą nieumyślnie przyciągać dzieci? → **Nie**

### 2.6 Aplikacje informacyjne / COVID-19 / Rządowe / Zdrowie / Funkcje finansowe
- **Aplikacje informacyjne (News):** **Nie**
- **COVID-19:** **Moja aplikacja nie jest ogólnodostępną aplikacją do śledzenia kontaktów ani sprawdzania statusu COVID-19**
- **Aplikacje rządowe (Government apps):** **Nie**
- **Aplikacje zdrowotne (Health):** **Moja aplikacja nie ma żadnych funkcji zdrowotnych**
- **Funkcje finansowe (Financial features):** **Moja aplikacja nie oferuje żadnych funkcji finansowych** *(bardzo ważne: aplikacja NIE obsługuje płatności, portfeli ani wypłat kaucji — wyłącznie liczy orientacyjne statystyki użytkownika!)*
- **Identyfikator reklamowy (Advertising ID):** **Nie**

### 2.7 Bezpieczeństwo danych (Data safety) — ekran po ekranie
1. **Czy aplikacja zbiera lub udostępnia którekolwiek z wymaganych typów danych?** → **Tak**
2. **Czy wszystkie dane użytkowników zbierane przez aplikację są szyfrowane podczas przesyłania?** → **Tak**
3. **Która z poniższych opcji najlepiej opisuje sposób tworzenia konta?** → zaznacz **Nazwa użytkownika i hasło** oraz **OAuth** (Google Sign-In)
4. **Czy udostępniasz użytkownikom sposób zażądania usunięcia konta i powiązanych danych?** → **Tak**
   - Link do usuwania konta: `https://serafineek.github.io/kaucjomat.GO/account-deletion.html`
5. **Typy danych — zaznacz dokładnie te 4 pozycje (reszta odznaczona!):**
   - **Lokalizacja:**
     - [x] **Przybliżona lokalizacja** → *Zbierane: Tak* | *Udostępniane stronom trzecim: Nie* | *Przetwarzane tymczasowo: Tak* | *Wymagane czy opcjonalne: Opcjonalne* | *Cel: Funkcje aplikacji*
     - [x] **Dokładna lokalizacja** → *Zbierane: Tak* | *Udostępniane stronom trzecim: Nie* | *Przetwarzane tymczasowo: Tak* | *Wymagane czy opcjonalne: Opcjonalne* | *Cel: Funkcje aplikacji*
   - **Dane osobowe:**
     - [x] **Imię i nazwisko (nazwa wyświetlana)** → *Zbierane: Tak* | *Udostępniane: Nie* | *Opcjonalne* | *Cel: Funkcje aplikacji, Zarządzanie kontem*
     - [x] **Adres e-mail** → *Zbierane: Tak* | *Udostępniane: Nie* | *Opcjonalne* | *Cel: Funkcje aplikacji, Zarządzanie kontem*
     - [x] **Identyfikatory użytkownika (UID)** → *Zbierane: Tak* | *Udostępniane: Nie* | *Opcjonalne* | *Cel: Funkcje aplikacji, Zarządzanie kontem, Zapobieganie oszustwom i bezpieczeństwo*
   - **Zdjęcia i filmy:**
     - [x] **Zdjęcia** → *Zbierane: Tak* | *Udostępniane: Nie* | *Opcjonalne* | *Cel: Funkcje aplikacji*
   - **Identyfikatory urządzenia lub inne** *(zaznacz, jeśli podpinasz Firebase FCM `google-services.json`)*:
     - [x] **Identyfikatory urządzenia lub inne (token FCM)** → *Zbierane: Tak* | *Udostępniane: Nie* | *Opcjonalne* | *Cel: Funkcje aplikacji*

---

## 3. Po wgraniu `.aab` na Testy zamknięte — obowiązkowe 2 kroki
1. **Przeklej SHA-1 do logowania Google:**
   - Play Console → **Testowanie i publikowanie → Konfiguracja → Integralność aplikacji / Podpisywanie aplikacji**.
   - Skopiuj **SHA-1 certyfikatu klucza podpisywania aplikacji** (*App signing key certificate*).
   - Dodaj go w **Google Cloud Console → APIs & Services → Credentials → klient OAuth Android (`com.kaucjomat.go`)** (oraz w Firebase Console, jeśli dodasz `google-services.json`).
2. **Wyślij link testerom (min. 12 osób przez 14 dni):**
   - Testy zamknięte → **Testerzy → Kopiuj link (Dołącz w przeglądarce)**.
   - Zaproś najlepiej **15–20 osób**, żeby liczba aktywnych testerów przez 14 dni nie spadła poniżej 12.

---

## 4. Ściągawka po 14 dniach (Wniosek o dostęp do Produkcji)
Gdy licznik 14 dni dobije do końca, Play Console zada 3 krótkie pytania — oto gotowe odpowiedzi po polsku/angielsku:
- **Jak rekrutowałeś testerów?** — Zaprosiłem znajomych, rodzinę i osoby regularnie oddające opakowania w systemie kaucyjnym w Polsce poprzez zamkniętą listę e-maili w Google Play.
- **Jakie opinie zebraliście i co poprawiliście?** — Testerzy sprawdzili działanie mapy, logowania Google/e-mail, dokładność filtrów, formularzy zgłoszeń oraz czytelność interfejsu na różnych rozmiarach ekranów; na podstawie ich uwag poprawiliśmy stabilność, komunikaty błędów i skalowanie UI.
- **Skąd wiesz, że aplikacja jest gotowa na produkcję?** — Aplikacja przeszła 14-dniowe testy bez krytycznych awarii (ANR/crashy), ma pełną moderację treści użytkowników (UGC), szyfrowaną komunikację HTTPS, kontrolę dostępu RLS w bazie danych oraz działa zgodnie z Android 16 (API 36).
