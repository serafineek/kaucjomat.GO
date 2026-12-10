# Polityka prywatności aplikacji Kaucjomat.GO (RODO)

**Data obowiązywania:** 10 grudnia 2026 r.

## 1. Administrator danych i kontakt (art. 13 ust. 1 lit. a RODO)
Administratorem danych osobowych przetwarzanych w aplikacji **Kaucjomat.GO** (`com.kaucjomat.go`) jest twórca projektu Kaucjomat.GO *(przed publikacją w Google Play uzupełnij w tym miejscu imię i nazwisko / nazwę podmiotu oraz docelowy adres e-mail kontaktowy)* — aktualny adres e-mail kontaktowy jest zawsze opublikowany w sekcji *Kontakt z deweloperem* na karcie aplikacji w Google Play.

## 2. Zakres danych, cele i podstawy prawne (art. 6 RODO)
Podanie danych jest dobrowolne — z mapy można korzystać także jako gość bez logowania.
- **Lokalizacja urządzenia (GPS — przybliżona i dokładna):** wyłącznie na pierwszym planie (gdy aplikacja jest otwarta) do wycentrowania mapy, obliczenia odległości i wyznaczenia trasy. **Podstawa prawna:** zgoda użytkownika udzielana w systemie Android (art. 6 ust. 1 lit. a RODO). Nie śledzimy lokalizacji w tle i nie sprzedajemy danych.
- **Dane konta (adres e-mail, nazwa wyświetlana, identyfikator UID, rola):** obsługa konta i funkcji społecznościowych. **Podstawa prawna:** wykonanie umowy o świadczenie usług drogą elektroniczną zgodnie z Regulaminem (art. 6 ust. 1 lit. b RODO).
- **Treści i aktywność użytkownika (UGC):** opinie, zgłoszenia stanu automatów, zwroty opakowań, propozycje nowych punktów, zdjęcia przesłane przez użytkownika oraz wnioski sklepów (nazwa firmy, NIP). **Podstawa prawna:** wykonanie usługi (art. 6 ust. 1 lit. b RODO) oraz prawnie uzasadniony interes administratora polegający na ochronie przed spamem, nadużyciami i moderacji treści (art. 6 ust. 1 lit. f RODO).
- **Tokeny powiadomień PUSH (Firebase Cloud Messaging):** opcjonalnie dla kont sklepów w celu dostarczania alertów o przepełnieniu. **Podstawa prawna:** zgoda użytkownika (art. 6 ust. 1 lit. a RODO), możliwa do cofnięcia w Panelu Sklepu lub ustawieniach Androida; token jest usuwany przy wylogowaniu.

## 3. Odbiorcy danych i przekazywanie poza EOG
Dane są przekazywane wyłącznie niezbędnym podmiotom przetwarzającym po szyfrowanym połączeniu HTTPS/TLS:
- **Supabase Inc.** — infrastruktura bazy danych, uwierzytelniania i pamięci zdjęć (region UE),
- **Google LLC (Google Sign-In / Firebase Cloud Messaging / opcjonalne serwerowe proxy Google Places)** — w przypadku korzystania z logowania Google lub powiadomień PUSH; transfer danych do USA odbywa się w oparciu o ramy *EU-US Data Privacy Framework* oraz Standardowe Klauzule Umowne (SCC),
- **OpenFreeMap / OpenStreetMap / OSRM** — pobieranie kafelków mapy i obliczanie tras.

Aplikacja **nie używa reklam ani identyfikatora reklamowego (`AD_ID`)** oraz nie profiluje użytkowników w celach marketingowych.

## 4. Okres przechowywania danych (retencja)
- Dane konta, profil i wnioski sklepowe przechowujemy do momentu usunięcia konta przez użytkownika.
- Zgłoszenia moderacyjne (UGC) oraz logi techniczne bezpieczeństwa/anty-spamu przechowujemy przez okres niezbędny do rozpatrzenia zgłoszeń i ochrony przed nadużyciami (nie dłużej niż 12 miesięcy).
- Po usunięciu konta opublikowane wcześniej opinie są trwale anonimizowane (*„Usunięty użytkownik”*, brak powiązania z kontem).

## 5. Prawa użytkownika i usuwanie konta
Każdemu użytkownikowi przysługuje prawo:
- dostępu do danych, ich sprostowania, usunięcia (*prawo do bycia zapomnianym*), ograniczenia przetwarzania oraz przenoszenia danych,
- wniesienia sprzeciwu wobec przetwarzania opartego na art. 6 ust. 1 lit. f RODO oraz cofnięcia zgody (lokalizacja, PUSH) w dowolnym momencie,
- **wniesienia skargi do organu nadzorczego — Prezesa Urzędu Ochrony Danych Osobowych (UODO, ul. Stawki 2, 00-193 Warszawa, https://uodo.gov.pl)**.

Konto można trwale usunąć natychmiast w aplikacji (**Profil → Usuń konto trwale**) lub według instrukcji na stronie usuwania konta po odinstalowaniu aplikacji.
