# Polityka prywatności aplikacji kaucjomat.GO

**Data obowiązywania:** 7 grudnia 2026 r.

## 1. Administrator danych
Administratorem aplikacji mobilnej **kaucjomat.GO** jest zespół projektu kaucjomat.GO (kontakt: adres podany w karcie aplikacji w Google Play).

## 2. Jakie dane przetwarzamy
- **Lokalizacja urządzenia (GPS — przybliżona i dokładna)**: wykorzystywana wyłącznie podczas korzystania z aplikacji (na pierwszym planie) w celu wycentrowania mapy, wskazania najbliższych kaucjomatów oraz wyznaczenia trasy dojścia/dojazdu. Nie prowadzimy śledzenia w tle ani nie sprzedajemy danych lokalizacyjnych.
- **Dane konta (Supabase Auth / logowanie Google)**: adres e-mail, nazwa wyświetlana oraz przypisana rola (`user`, `sklep`, `admin`) w przypadku dobrowolnej rejestracji lub logowania. Aplikacja umożliwia też przeglądanie mapy bez zakładania konta.
- **Aktywność w aplikacji**: zgłoszenia stanu kaucjomatu (przepełnienie/awaria), szacowane zwroty opakowań, opinie i oceny, wnioski sklepów (nazwa firmy, NIP) oraz zdjęcia przesłane ręcznie przez użytkownika.
- **Tokeny powiadomień PUSH (FCM)**: opcjonalnie w celu dostarczania powiadomień kierownikom sklepów o przepełnieniu automatu (z możliwością wyłączenia w Panelu Sklepu).

## 3. Usługi podmiotów trzecich
Aplikacja korzysta z darmowej i otwartej infrastruktury mapowej (**OpenFreeMap** / **OpenStreetMap**, **OSRM** do wyznaczania tras), chmury **Supabase** (baza danych, autoryzacja i pamięć zdjęć po TLS) oraz opcjonalnie usług Google (logowanie przez Google Sign-In oraz pobieranie zdjęć lokalizacji wyłącznie po wyborze punktu przez użytkownika).

## 4. Samodzielne usuwanie konta i prawa użytkownika (Google Play / RODO)
Każdy zalogowany użytkownik może w dowolnym momencie trwale usunąć swoje konto bezpośrednio w aplikacji: **Profil → Usuń konto trwale**. Operacja usuwa konto w `auth.users`, profil użytkownika, tokeny powiadomień FCM oraz wnioski sklepowe. Uprawnienia lokalizacji i powiadomień można dodatkowo wycofać w ustawieniach systemu Android.
