# Polityka prywatności aplikacji kaucjomat.GO

**Data obowiązywania:** 5 grudnia 2026 r.

## 1. Administrator danych
Administratorem aplikacji mobilnej **kaucjomat.GO** jest zespół projektu kaucjomat.GO (kontakt: adres podany w karcie aplikacji w Google Play).

## 2. Jakie dane przetwarzamy
- **Lokalizacja urządzenia (GPS — przybliżona i dokładna)**: wykorzystywana wyłącznie na żądanie użytkownika w celu wyświetlenia jego pozycji na mapie oraz obliczenia odległości do najbliższych kaucjomatów. Lokalizacja nie jest trwale zapisywana w profilach użytkowników ani sprzedawana podmiotom trzecim.
- **Dane konta (Supabase Auth)**: adres e-mail, nazwa wyświetlana oraz przypisana rola (`user`, `sklep`, `admin`) w przypadku rejestracji lub logowania.
- **Aktywność w aplikacji**: zgłoszenia stanu kaucjomatu (przepełnienie/awaria), szacowane zwroty opakowań, opinie i oceny, wnioski sklepów (nazwa firmy, NIP) oraz przesłane zdjęcia kaucjomatów.
- **Tokeny powiadomień PUSH (FCM)**: opcjonalnie w celu dostarczania powiadomień kierownikom sklepów o przepełnieniu automatu (z możliwością wyłączenia w Panelu Sklepu).

## 3. Przechowywanie i bezpieczeństwo
Dane chmurowe są przechowywane w infrastrukturze **Supabase** (PostgreSQL z mechanizmem Row Level Security) oraz w lokalnym magazynie urządzenia (ulubione punkty). Komunikacja odbywa się wyłącznie po szyfrowanym połączeniu HTTPS/TLS.

## 4. Prawa użytkownika
Każdy użytkownik ma prawo do wglądu w swoje dane, ich poprawiania, wycofania zgód (np. lokalizacji lub powiadomień w ustawieniach Androida) oraz żądania usunięcia konta wraz z powiązanymi danymi.
