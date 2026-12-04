# Konfiguracja backendu Supabase (Free Tier)

1. Utwórz darmowy projekt na [supabase.com](https://supabase.com).
2. W zakładce **SQL Editor** uruchom kolejno pliki:
   - `supabase/migrations/0001_initial_schema.sql`
   - `supabase/migrations/0002_rls_realtime_storage.sql`
   - `supabase/seed.sql` (opcjonalnie dane startowe 4 kaucjomatów w Rzeszowie)
3. W pliku `local.properties` w katalogu głównym projektu dopisz swoje klucze z **Project Settings → API**:

```properties
SUPABASE_URL=https://TWOJ_PROJEKT.supabase.co
SUPABASE_ANON_KEY=TWOJ_KLUCZ_ANON
```

> Bez wpisania powyższych kluczy aplikacja nadal się kompiluje i działa lokalnie na danych startowych.
