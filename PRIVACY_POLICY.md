# Polityka prywatności aplikacji Kaucjomat.GO (RODO)

**Data obowiązywania:** 17 grudnia 2026 r.  
**Wersja online (GitHub Pages):** https://serafineek.github.io/kaucjomat.GO/privacy-policy.html

## 1. Administrator danych i kontakt (art. 13 ust. 1 lit. a RODO)
Administratorem danych osobowych przetwarzanych w aplikacji **Kaucjomat.GO** (`com.kaucjomat.go`) jest twórca projektu Kaucjomat.GO (pełne dane dewelopera publikowane są w sekcji *Kontakt z deweloperem* na karcie aplikacji w Google Play). Kontakt w sprawach RODO i prywatności: `serafin24m@gmail.com`.

## 2. Zakres danych, cele i podstawy prawne (art. 6 RODO)
Podanie danych jest dobrowolne — brak rejestracji nie blokuje przeglądania mapy i wyszukiwania kaucjomatów, ogranicza wyłącznie funkcje społecznościowe wymagające konta.
- **Lokalizacja urządzenia (GPS — przybliżona i dokładna, wyłącznie na pierwszym planie):** wycentrowanie mapy, obliczenie odległości i wyznaczenie trasy. **Podstawa prawna:** zgoda użytkownika w systemie Android (art. 6 ust. 1 lit. a RODO). Brak śledzenia w tle.
- **Dane konta (adres e-mail, nazwa wyświetlana, identyfikator UID, rola):** obsługa logowania (e-mail/hasło lub Google Sign-In) i funkcji społecznościowych. **Podstawa prawna:** wykonanie umowy o świadczenie usług drogą elektroniczną zgodnie z Regulaminem (art. 6 ust. 1 lit. b RODO).
- **Treści i aktywność użytkownika (UGC):** opinie, zgłoszenia stanu automatów, zwroty opakowań, propozycje nowych punktów, zdjęcia przesłane przez użytkownika (kompresowane lokalnie z automatycznym usunięciem metadanych EXIF/GPS) oraz wnioski sklepów (nazwa firmy, NIP). **Podstawa prawna:** wykonanie usługi (art. 6 ust. 1 lit. b RODO) oraz prawnie uzasadniony interes administratora polegający na ochronie anty-spamowej i moderacji treści (art. 6 ust. 1 lit. f RODO).
- **Tokeny powiadomień PUSH (Firebase Cloud Messaging):** opcjonalnie dla kont sklepów w celu dostarczania alertów o przepełnieniu. **Podstawa prawna:** zgoda użytkownika (art. 6 ust. 1 lit. a RODO), usuwane przy wylogowaniu.

Aplikacja **nie używa reklam ani identyfikatora reklamowego (`AD_ID`)** oraz nie stosuje zautomatyzowanego podejmowania decyzji ani profilowania w rozumieniu art. 22 RODO.

## 3. Odbiorcy danych i przekazywanie poza EOG
Dane są przesyłane wyłącznie po szyfrowanym połączeniu HTTPS/TLS (`usesCleartextTraffic="false"`) do:
- **Supabase Inc.** — baza danych PostgreSQL z kontrolą dostępu RLS, uwierzytelnianie i przechowywanie zdjęć (region UE),
- **Google LLC / Firebase** — opcjonalne logowanie Google (Credential Manager) i powiadomienia PUSH (FCM); ewentualny transfer poza EOG odbywa się na podstawie *EU-US Data Privacy Framework* oraz Standardowych Klauzul Umownych (SCC),
- **OpenFreeMap / OpenStreetMap, OSRM, Mapillary** — otwarte kafelki mapy, wyznaczanie tras i opcjonalny publiczny podgląd okolicy (do Mapillary przesyłane są wyłącznie współrzędne kaucjomatu).

## 4. Okres przechowywania danych (retencja)
- Dane konta, profil i wnioski sklepowe przechowujemy do momentu usunięcia konta przez użytkownika.
- Zgłoszenia moderacyjne (UGC) oraz logi bezpieczeństwa/anty-spamu przechowujemy maksymalnie 12 miesięcy.
- Po usunięciu konta opublikowane wcześniej opinie, zatwierdzone zdjęcia i zbiorcze statystyki są trwale anonimizowane (`user_id = NULL`). Na prośbę mailową usuwamy również wybrane zdjęcie.

## 5. Prawa użytkownika i usuwanie konta
Każdemu użytkownikowi przysługuje prawo dostępu do danych, ich sprostowania, usunięcia (*prawo do bycia zapomnianym*), ograniczenia przetwarzania, przenoszenia danych, sprzeciwu (art. 6 ust. 1 lit. f RODO), cofnięcia zgody w dowolnym momencie oraz **wniesienia skargi do Prezesa Urzędu Ochrony Danych Osobowych (ul. Stawki 2, 00-193 Warszawa, https://uodo.gov.pl)**.

Konto można trwale usunąć natychmiast w aplikacji (**Profil → Usuń konto trwale**) lub według instrukcji na stronie https://serafineek.github.io/kaucjomat.GO/account-deletion.html.
