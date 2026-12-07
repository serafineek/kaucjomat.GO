# Konfiguracja backendu Supabase (Free Tier)

1. Utwórz darmowy projekt na [supabase.com](https://supabase.com).
2. W zakładce **SQL Editor** uruchom kolejno wszystkie migracje z katalogu `supabase/migrations/` (`0001`–`0011`).
3. Następnie wgraj ogólnopolską bazę punktów (bez zdjęć — zdjęcia uzupełniają się leniwie po wyszukaniu) z pliku `supabase/seed.sql` (np. przez `psql "$SUPABASE_DB_URL" -f supabase/seed.sql` lub Supabase CLI).
4. W pliku `local.properties` w katalogu głównym projektu dopisz swoje klucze z **Project Settings → API**:

```properties
SUPABASE_URL=https://TWOJ_PROJEKT.supabase.co
SUPABASE_ANON_KEY=TWOJ_KLUCZ_ANON
```

> Bez wpisania powyższych kluczy aplikacja nadal się kompiluje i działa lokalnie na ogólnopolskich danych z `poland_machines.json`.
