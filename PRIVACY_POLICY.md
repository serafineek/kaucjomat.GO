# Polityka prywatności aplikacji Kaucjomat.GO

**Data obowiązywania:** 10 grudnia 2026 r.

## 1. Administrator danych i kontakt
Administratorem aplikacji mobilnej **Kaucjomat.GO** jest twórca projektu Kaucjomat.GO.  
W sprawach ochrony danych osobowych, moderacji treści lub usunięcia konta prosimy o kontakt na adres e-mail dewelopera wskazany na karcie aplikacji w Google Play (lub poprzez zgłoszenie w repozytorium projektu).

## 2. Jakie dane przetwarzamy i w jakim celu
- **Lokalizacja urządzenia (GPS — przybliżona i dokładna):** wykorzystywana wyłącznie na pierwszym planie (gdy aplikacja jest otwarta) w celu wycentrowania mapy, wskazania najbliższych kaucjomatów oraz wyznaczenia trasy dojścia lub dojazdu. Nie prowadzimy śledzenia w tle i nie sprzedajemy danych lokalizacyjnych.
- **Dane konta (Supabase Auth / logowanie Google):** adres e-mail, nazwa wyświetlana oraz przypisana rola (`uzytkownik`, `sklep`, `admin`) — wyłącznie w przypadku dobrowolnej rejestracji lub logowania. Z mapy można korzystać także jako gość bez zakładania konta.
- **Treści i aktywność użytkownika (UGC):** zgłoszenia stanu automatu (przepełnienie/awaria), szacowane zwroty opakowań, opinie i oceny, wnioski sklepów (nazwa firmy, NIP), propozycje nowych kaucjomatów, zgłoszenia moderacyjne oraz zdjęcia przesłane ręcznie przez użytkownika.
- **Tokeny powiadomień PUSH (Firebase Cloud Messaging):** opcjonalnie dla kont sklepów w celu dostarczania alertów o przepełnieniu przypisanego automatu (z możliwością wyłączenia w Panelu Sklepu; token jest odpinany przy wylogowaniu).

## 3. Usługi podmiotów trzecich
Aplikacja korzysta z:
- **Supabase** (baza danych PostgreSQL/PostGIS, autoryzacja i pamięć zdjęć przesyłanych po szyfrowanym połączeniu HTTPS/TLS),
- **OpenFreeMap / OpenStreetMap** (kafelki mapy) oraz **OSRM** (wyznaczanie tras),
- **Google Sign-In / Firebase Cloud Messaging** (opcjonalne logowanie i powiadomienia PUSH) oraz serwerowego proxy dla zdjęć lokalizacji z Google Places.

## 4. Moderacja treści użytkowników (UGC)
Użytkownicy zobowiązują się nie publikować treści obraźliwych, wulgarnych, spamu ani danych osobowych osób trzecich (np. wizerunków twarzy na zdjęciach). Każda opinia oraz zdjęcie w aplikacji posiada przycisk zgłaszania do moderacji (ikona flagi), a administrator rozpatruje zgłoszenia i usuwa treści naruszające zasady.

## 5. Trwałe usunięcie konta i prawa użytkownika (RODO / Google Play)
Każdy zalogowany użytkownik może w dowolnym momencie trwale usunąć swoje konto bezpośrednio w aplikacji:
1. Otwórz zakładkę **Profil**.
2. Wybierz **Usuń konto trwale** i potwierdź operację.

Operacja natychmiast usuwa konto w `auth.users`, profil użytkownika, tokeny powiadomień FCM, wnioski sklepowe oraz oczekujące zgłoszenia, a wcześniej opublikowane opinie zostają trwale zanonimizowane (nazwa autora zmieniana jest na *„Usunięty użytkownik”*).  
Jeśli aplikacja została już odinstalowana, prośbę o usunięcie konta można złożyć poprzez stronę internetową usuwania konta powiązaną z kartą aplikacji w Google Play.
