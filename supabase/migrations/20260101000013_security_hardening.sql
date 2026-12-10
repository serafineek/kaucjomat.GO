-- Kaucjomat.GO: kompleksowe utwardzenie bezpieczeństwa (RLS, RPC, Storage, RODO, anty-spam)
-- Migracja idempotentna — przeznaczona do wdrożenia produkcyjnego przed publikacją w Google Play.

-- ============================================================================
-- 1. OCHRONA PROFILES PRZED ESKALACJĄ UPRAWNIEŃ (K1)
-- ============================================================================
revoke update on public.profiles from authenticated, anon;
grant update (display_name) on public.profiles to authenticated;

drop policy if exists "Użytkownik aktualizuje własny profil" on public.profiles;
create policy "Użytkownik aktualizuje własny profil"
on public.profiles for update
using (id = auth.uid())
with check (
    id = auth.uid()
    and length(trim(coalesce(display_name, ''))) between 1 and 100
);

create or replace function public.guard_profile_sensitive_columns()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $$
begin
    -- Zezwól na modyfikację kolumn wrażliwych wyłącznie z poziomu service_role / postgres (np. RPC admina)
    if current_user not in ('postgres', 'supabase_admin', 'service_role')
       and auth.role() is distinct from 'service_role' then
        if new.role is distinct from old.role then
            raise exception 'Nie można samodzielnie zmienić roli konta.';
        end if;
        if new.returned_count is distinct from old.returned_count then
            raise exception 'Nie można samodzielnie zmienić licznika zwrotów.';
        end if;
        if new.created_at is distinct from old.created_at then
            raise exception 'Nie można zmienić daty utworzenia konta.';
        end if;
    end if;

    new.display_name := left(trim(coalesce(new.display_name, old.display_name)), 100);
    return new;
end;
$$;

drop trigger if exists trg_guard_profile_sensitive_columns on public.profiles;
create trigger trg_guard_profile_sensitive_columns
before update on public.profiles
for each row execute function public.guard_profile_sensitive_columns();

-- Upewnij się, że handle_new_user przycina nazwę wyświetlaną
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    resolved_name text;
begin
    resolved_name := left(
        trim(
            coalesce(
                nullif(trim(new.raw_user_meta_data ->> 'display_name'), ''),
                nullif(trim(new.raw_user_meta_data ->> 'full_name'), ''),
                nullif(trim(new.raw_user_meta_data ->> 'name'), ''),
                nullif(split_part(coalesce(new.email, ''), '@', 1), ''),
                'Użytkownik'
            )
        ),
        100
    );

    insert into public.profiles (id, display_name, role)
    values (new.id, resolved_name, 'user'::public.user_role)
    on conflict (id) do nothing;

    return new;
end;
$$;

-- ============================================================================
-- 2. ZABLOKOWANIE WYCIEKU TOKENÓW FCM (K4) + BEZPIECZNA REJESTRACJA TOKENÓW (W6)
-- ============================================================================
revoke all on function public.get_machine_push_targets(bigint) from public, anon, authenticated;
grant execute on function public.get_machine_push_targets(bigint) to service_role;

alter table public.device_tokens
    add column if not exists platform text not null default 'android';

create or replace function public.register_device_token(
    p_fcm_token text,
    p_push_enabled boolean default null
)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_clean_token text := trim(coalesce(p_fcm_token, ''));
begin
    if v_uid is null then
        raise exception 'Brak aktywnej sesji użytkownika.';
    end if;

    if length(v_clean_token) < 20 or length(v_clean_token) > 512 then
        raise exception 'Nieprawidłowy token FCM.';
    end if;

    -- Atomowo przejmuje token na aktualne konto (obsługa współdzielonego urządzenia bez konfliktu RLS)
    insert into public.device_tokens (user_id, fcm_token, platform, push_enabled, updated_at)
    values (v_uid, v_clean_token, 'android', coalesce(p_push_enabled, true), now())
    on conflict (fcm_token) do update
    set
        user_id = v_uid,
        platform = 'android',
        push_enabled = case
            when p_push_enabled is not null then p_push_enabled
            when device_tokens.user_id = v_uid then device_tokens.push_enabled
            else true
        end,
        updated_at = now();
end;
$$;

create or replace function public.unregister_device_token(
    p_fcm_token text
)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_clean_token text := trim(coalesce(p_fcm_token, ''));
begin
    if v_uid is null or length(v_clean_token) = 0 then
        return;
    end if;

    delete from public.device_tokens
    where user_id = v_uid
      and fcm_token = v_clean_token;
end;
$$;

-- ============================================================================
-- 3. STORAGE (machine-photos) + WALIDACJA save_learned_machine_photo (W2)
-- ============================================================================
update storage.buckets
set
    file_size_limit = 2097152, -- 2 MB
    allowed_mime_types = array['image/jpeg', 'image/png', 'image/webp']
where id = 'machine-photos';

-- Usuń możliwość nadpisywania cudzych nauczonych zdjęć przez zwykłych użytkowników
drop policy if exists "Zalogowany aktualizuje nauczone zdjęcia kaucjomatów" on storage.objects;

-- Zezwól zalogowanemu na wgranie zdjęcia zgłoszenia nowego kaucjomatu (folder proposals/)
drop policy if exists "Zalogowany wgrywa zdjęcie propozycji kaucjomatu" on storage.objects;
create policy "Zalogowany wgrywa zdjęcie propozycji kaucjomatu"
on storage.objects for insert
with check (
    bucket_id = 'machine-photos'
    and auth.uid() is not null
    and (storage.foldername(name))[1] = 'proposals'
    and owner = auth.uid()
);

-- Zacieśnij zapis nauczonych zdjęć do właściciela obiektu
drop policy if exists "Zalogowany zapisuje nauczone zdjęcia kaucjomatów" on storage.objects;
create policy "Zalogowany zapisuje nauczone zdjęcia kaucjomatów"
on storage.objects for insert
with check (
    bucket_id = 'machine-photos'
    and auth.uid() is not null
    and (storage.foldername(name))[1] = 'learned'
    and owner = auth.uid()
);

-- Ogranicz zapis sklepu wyłącznie do własnych przypisanych kaucjomatów (machines/<id>/...)
drop policy if exists "Sklep i admin mogą dodawać zdjęcia kaucjomatów" on storage.objects;
drop policy if exists "Sklep i admin wgrywają zdjęcia" on storage.objects;
create policy "Sklep i admin wgrywają zdjęcia"
on storage.objects for insert
with check (
    bucket_id = 'machine-photos'
    and (
        public.current_user_role() = 'admin'
        or (
            public.current_user_role() = 'sklep'
            and (storage.foldername(name))[1] = 'machines'
            and (storage.foldername(name))[2] ~ '^[0-9]+$'
            and exists (
                select 1
                from public.machines m
                where m.id = ((storage.foldername(name))[2])::bigint
                  and m.store_owner_id = auth.uid()
            )
        )
    )
);

-- Admin może aktualizować/usuwać zdjęcia w buckecie
drop policy if exists "Admin zarządza zdjęciami kaucjomatów" on storage.objects;
create policy "Admin zarządza zdjęciami kaucjomatów"
on storage.objects for update
using (bucket_id = 'machine-photos' and public.current_user_role() = 'admin')
with check (bucket_id = 'machine-photos' and public.current_user_role() = 'admin');

-- save_learned_machine_photo: weryfikacja, że plik istnieje w naszym buckecie Storage i należy do wywołującego
create or replace function public.save_learned_machine_photo(
    p_machine_id bigint,
    p_photo_url text
)
returns boolean
language plpgsql
security definer
set search_path = public, storage, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_marker text := '/storage/v1/object/public/machine-photos/';
    v_object_path text;
begin
    if v_uid is null then
        return false;
    end if;

    if p_photo_url is null
       or p_photo_url !~ '^https://[a-zA-Z0-9.-]+/storage/v1/object/public/machine-photos/learned/[0-9A-Za-z._-]+$' then
        return false;
    end if;

    v_object_path := split_part(p_photo_url, v_marker, 2);
    if v_object_path is null or v_object_path !~ '^learned/machine_[0-9]+\.(jpg|jpeg|png|webp)$' then
        return false;
    end if;

    -- Weryfikacja, że obiekt faktycznie istnieje w storage.objects w tym projekcie
    if not exists (
        select 1
        from storage.objects o
        where o.bucket_id = 'machine-photos'
          and o.name = v_object_path
          and (o.owner = v_uid or public.current_user_role() = 'admin')
    ) then
        return false;
    end if;

    update public.machines
    set photo_url = p_photo_url
    where id = p_machine_id
      and (photo_url is null or length(trim(photo_url)) = 0);

    return found;
end;
$$;

-- ============================================================================
-- 4. ANTY-SPAM I AUTORYZACJA: record_package_return, submit_machine_report, reviews (W1, W3, P2)
-- ============================================================================
-- Usuń bezpośrednie polityki INSERT na reports i returns_log (zapis wyłącznie przez RPC)
drop policy if exists "Zalogowany użytkownik wysyła zgłoszenie" on public.reports;
drop policy if exists "Zalogowany użytkownik zapisuje zwrot" on public.returns_log;

create index if not exists idx_returns_log_user_created
    on public.returns_log (user_id, created_at desc);

create index if not exists idx_reports_user_created
    on public.reports (user_id, created_at desc);

create or replace function public.record_package_return(
    p_machine_id bigint,
    p_items_count integer
)
returns integer
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_capacity integer;
    v_current_fill integer;
    v_current_status public.machine_status;
    v_delta integer;
    v_next_fill integer;
    v_next_status public.machine_status;
    v_recent_returns integer;
begin
    if v_uid is null then
        raise exception 'Zaloguj się, aby zarejestrować oddane opakowania.';
    end if;

    if p_items_count is null or p_items_count <= 0 or p_items_count > 100 then
        raise exception 'Liczba opakowań w jednym zgłoszeniu musi mieścić się w zakresie 1..100.';
    end if;

    -- Blokada anty-wyścigowa per użytkownik
    perform pg_advisory_xact_lock(hashtext('return:' || v_uid::text));

    -- Cooldown na ten sam automat (3 minuty)
    if exists (
        select 1
        from public.returns_log rl
        where rl.user_id = v_uid
          and rl.machine_id = p_machine_id
          and rl.created_at > now() - interval '3 minutes'
    ) then
        raise exception 'Zwrot dla tego automatu został już niedawno zapisany. Odczekaj 3 minuty.';
    end if;

    -- Globalny limit godzinowy na użytkownika (maks. 20 zwrotów na godzinę)
    select count(*)::integer
    into v_recent_returns
    from public.returns_log rl
    where rl.user_id = v_uid
      and rl.created_at > now() - interval '1 hour';

    if v_recent_returns >= 20 then
        raise exception 'Przekroczono godzinowy limit zgłoszeń zwrotów. Spróbuj ponownie później.';
    end if;

    select capacity, fill_pct, status
    into v_capacity, v_current_fill, v_current_status
    from public.machines
    where id = p_machine_id
    for update;

    if not found then
        raise exception 'Nie znaleziono kaucjomatu o id %.', p_machine_id;
    end if;

    insert into public.returns_log (machine_id, user_id, items_count)
    values (p_machine_id, v_uid, p_items_count);

    update public.profiles
    set returned_count = returned_count + p_items_count
    where id = v_uid;

    v_delta := greatest(1, round((p_items_count::numeric / greatest(v_capacity, 1)::numeric) * 100)::integer);
    v_next_fill := least(100, v_current_fill + v_delta);

    v_next_status := case
        when v_current_status = 'fault' then 'fault'::public.machine_status
        when v_next_fill >= 100 then 'full'::public.machine_status
        when v_next_fill >= 80 then 'almost'::public.machine_status
        else 'working'::public.machine_status
    end;

    update public.machines
    set
        fill_pct = v_next_fill,
        status = v_next_status,
        last_estimated_at = now()
    where id = p_machine_id;

    if v_current_fill < 100 and v_next_fill >= 100 and v_next_status = 'full' then
        insert into public.alerts (machine_id, title, message)
        values (
            p_machine_id,
            'Kaucjomat osiągnął szacowane 100%',
            'Szacowanie na podstawie oddanych opakowań wskazuje pełny kosz.'
        );
    end if;

    return v_next_fill;
end;
$$;

create or replace function public.submit_machine_report(
    p_machine_id bigint,
    p_type public.report_type,
    p_note text default null
)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_recent_total integer;
begin
    if v_uid is null then
        raise exception 'Zaloguj się, aby wysłać zgłoszenie.';
    end if;

    perform pg_advisory_xact_lock(hashtext('report:' || v_uid::text));

    if not exists (
        select 1 from public.machines where id = p_machine_id for update
    ) then
        raise exception 'Nie znaleziono kaucjomatu o id %.', p_machine_id;
    end if;

    if exists (
        select 1
        from public.reports r
        where r.machine_id = p_machine_id
          and r.user_id = v_uid
          and r.type = p_type
          and r.created_at > now() - interval '15 minutes'
    ) then
        raise exception 'To zgłoszenie zostało już niedawno wysłane. Odczekaj 15 minut.';
    end if;

    select count(*)::integer
    into v_recent_total
    from public.reports r
    where r.user_id = v_uid
      and r.created_at > now() - interval '1 hour';

    if v_recent_total >= 8 then
        raise exception 'Osiągnięto godzinowy limit zgłoszeń. Spróbuj ponownie później.';
    end if;

    insert into public.reports (machine_id, user_id, type, note)
    values (p_machine_id, v_uid, p_type, left(trim(coalesce(p_note, '')), 500));

    if p_type = 'full' then
        update public.machines
        set status = 'full', fill_pct = 100
        where id = p_machine_id;

        insert into public.alerts (machine_id, title, message)
        values (
            p_machine_id,
            'Kaucjomat pełny – wymagana obsługa',
            coalesce(nullif(left(trim(p_note), 300), ''), 'Użytkownik zgłosił przepełnienie automatu (100%).')
        );
    else
        update public.machines
        set status = 'fault'
        where id = p_machine_id;

        insert into public.alerts (machine_id, title, message)
        values (
            p_machine_id,
            'Zgłoszono awarię automatu',
            coalesce(nullif(left(trim(p_note), 300), ''), 'Użytkownik zgłosił usterkę techniczną.')
        );
    end if;
end;
$$;

-- Reviews: wymuś user_id = auth.uid() i napraw obejście anty-spamu przez NULL
drop policy if exists "Zalogowany użytkownik dodaje opinię" on public.reviews;
create policy "Zalogowany użytkownik dodaje opinię"
on public.reviews for insert
with check (
    auth.uid() is not null
    and user_id = auth.uid()
    and length(trim(coalesce(author_name, ''))) between 1 and 80
    and length(trim(coalesce(comment, ''))) <= 1000
);

create or replace function public.prevent_review_spam()
returns trigger
language plpgsql
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_hourly_count integer;
begin
    if v_uid is null then
        raise exception 'Zaloguj się, aby dodać opinię.';
    end if;

    new.user_id := v_uid;
    new.author_name := left(trim(coalesce(new.author_name, 'Użytkownik')), 80);
    new.comment := left(trim(coalesce(new.comment, '')), 1000);

    perform pg_advisory_xact_lock(hashtext('review:' || v_uid::text));

    if exists (
        select 1
        from public.reviews r
        where r.machine_id = new.machine_id
          and r.user_id = v_uid
          and r.created_at > now() - interval '10 minutes'
    ) then
        raise exception 'Możesz dodać kolejną opinię dla tego automatu za 10 minut.';
    end if;

    select count(*)::integer
    into v_hourly_count
    from public.reviews r
    where r.user_id = v_uid
      and r.created_at > now() - interval '1 hour';

    if v_hourly_count >= 10 then
        raise exception 'Osiągnięto godzinowy limit opinii. Spróbuj ponownie później.';
    end if;

    return new;
end;
$$;

-- Utwardzenie refresh_machine_rating (brakujący SET search_path + obsługa zmiany machine_id)
create or replace function public.refresh_machine_rating()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    target_machine_id bigint;
begin
    target_machine_id := coalesce(new.machine_id, old.machine_id);
    update public.machines m
    set
        rating_avg = coalesce((select round(avg(r.rating)::numeric, 2) from public.reviews r where r.machine_id = target_machine_id), 0),
        rating_count = (select count(*) from public.reviews r where r.machine_id = target_machine_id)
    where m.id = target_machine_id;

    if tg_op = 'UPDATE' and old.machine_id is distinct from new.machine_id then
        update public.machines m
        set
            rating_avg = coalesce((select round(avg(r.rating)::numeric, 2) from public.reviews r where r.machine_id = old.machine_id), 0),
            rating_count = (select count(*) from public.reviews r where r.machine_id = old.machine_id)
        where m.id = old.machine_id;
    end if;

    return coalesce(new, old);
end;
$$;

-- ============================================================================
-- 5. ZACIEŚNIENIE POLITYK store_applications, machine_proposals I machines (P2)
-- ============================================================================
drop policy if exists "Użytkownik składa wniosek sklepu" on public.store_applications;
create policy "Użytkownik składa wniosek sklepu"
on public.store_applications for insert
with check (
    auth.uid() is not null
    and user_id = auth.uid()
    and status = 'pending'::public.application_status
    and reviewed_at is null
    and reviewed_by is null
    and length(trim(store_name)) between 2 and 120
    and regexp_replace(nip, '[^0-9]', '', 'g') ~ '^[0-9]{10}$'
);

drop policy if exists "Zalogowany użytkownik zgłasza brakujący kaucjomat" on public.machine_proposals;
create policy "Zalogowany użytkownik zgłasza brakujący kaucjomat"
on public.machine_proposals for insert
with check (
    auth.uid() is not null
    and user_id = auth.uid()
    and status = 'pending'::public.application_status
    and reviewed_at is null
    and reviewed_by is null
    and latitude between -90 and 90
    and longitude between -180 and 180
    and length(trim(store_name)) between 2 and 120
    and length(trim(address)) between 3 and 200
    and (photo_url is null or photo_url ~ '^https://')
);

-- Ogranicz kolumny modyfikowane przez rolę 'sklep' w tabeli machines
create or replace function public.guard_machine_store_update()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_role public.user_role;
begin
    if current_user in ('postgres', 'supabase_admin', 'service_role')
       or auth.role() = 'service_role' then
        return new;
    end if;

    v_role := public.current_user_role();
    if v_role = 'admin'::public.user_role then
        return new;
    end if;

    -- Dla roli 'sklep' (lub aktualizacji z RPC) blokuj manipulację ocenami, współrzędnymi i właścicielem
    if v_role = 'sklep'::public.user_role then
        if new.code is distinct from old.code
           or new.latitude is distinct from old.latitude
           or new.longitude is distinct from old.longitude
           or new.rating_avg is distinct from old.rating_avg
           or new.rating_count is distinct from old.rating_count
           or new.capacity is distinct from old.capacity
           or new.store_owner_id is distinct from old.store_owner_id then
            raise exception 'Konto sklepu nie może modyfikować tych pól kaucjomatu.';
        end if;
        if new.photo_url is not null and new.photo_url !~ '^https://' then
            raise exception 'Adres URL zdjęcia musi zaczynać się od https://.';
        end if;
    end if;

    return new;
end;
$$;

drop trigger if exists trg_guard_machine_store_update on public.machines;
create trigger trg_guard_machine_store_update
before update on public.machines
for each row execute function public.guard_machine_store_update();

-- ============================================================================
-- 6. UTWARDZENIE RPC ADMINA I SKLEPU (state-machine, strefa czasowa, kolejność blokad)
-- ============================================================================
create or replace function public.review_store_application(
    p_application_id bigint,
    p_approved boolean
)
returns public.store_applications
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_role public.user_role;
    v_updated public.store_applications;
    v_existing_owner uuid;
begin
    v_role := public.current_user_role();
    if v_role is distinct from 'admin'::public.user_role then
        raise exception 'Brak uprawnień administratora';
    end if;

    update public.store_applications
    set
        status = case when p_approved then 'approved'::public.application_status else 'rejected'::public.application_status end,
        reviewed_at = now(),
        reviewed_by = auth.uid()
    where id = p_application_id
      and status = 'pending'::public.application_status
    returning * into v_updated;

    if not found then
        raise exception 'Wniosek o id % nie istnieje lub został już rozpatrzony.', p_application_id;
    end if;

    if p_approved then
        if v_updated.machine_id is not null then
            select store_owner_id into v_existing_owner
            from public.machines
            where id = v_updated.machine_id
            for update;

            if v_existing_owner is not null and v_existing_owner <> v_updated.user_id then
                raise exception 'Ten kaucjomat jest już przypisany do innego konta sklepu.';
            end if;

            update public.machines
            set store_owner_id = v_updated.user_id
            where id = v_updated.machine_id;
        end if;

        update public.profiles
        set role = 'sklep'::public.user_role
        where id = v_updated.user_id
          and role <> 'admin'::public.user_role;
    end if;

    return v_updated;
end;
$$;

create or replace function public.review_machine_proposal(
    p_proposal_id bigint,
    p_approved boolean
)
returns public.machine_proposals
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_role public.user_role;
    v_proposal public.machine_proposals;
    v_new_id bigint;
    v_code text;
    v_safe_photo text;
begin
    v_role := public.current_user_role();
    if v_role is distinct from 'admin'::public.user_role then
        raise exception 'Brak uprawnień administratora';
    end if;

    update public.machine_proposals
    set
        status = case when p_approved then 'approved'::public.application_status else 'rejected'::public.application_status end,
        reviewed_at = now(),
        reviewed_by = auth.uid()
    where id = p_proposal_id
      and status = 'pending'::public.application_status
    returning * into v_proposal;

    if not found then
        raise exception 'Zgłoszenie o id % nie istnieje lub zostało już rozpatrzone.', p_proposal_id;
    end if;

    if p_approved then
        v_safe_photo := case
            when v_proposal.photo_url is not null and v_proposal.photo_url ~ '^https://' then v_proposal.photo_url
            else null
        end;

        -- Bezpieczne atomowe pobranie kolejnego ID z sekwencji (brak wyścigów max(id)+1)
        v_new_id := nextval(pg_get_serial_sequence('public.machines', 'id'));
        v_code := '#' || v_new_id::text;

        insert into public.machines (
            id,
            code,
            name,
            store_name,
            address,
            latitude,
            longitude,
            status,
            fill_pct,
            opening_hours,
            photo_url
        )
        values (
            v_new_id,
            v_code,
            'Kaucjomat ' || v_code || ' • ' || split_part(v_proposal.store_name, ',', 1),
            v_proposal.store_name,
            v_proposal.address,
            v_proposal.latitude,
            v_proposal.longitude,
            'working'::public.machine_status,
            0,
            coalesce(nullif(trim(v_proposal.opening_hours), ''), '06:00-22:00'),
            v_safe_photo
        );
    end if;

    return v_proposal;
end;
$$;

create or replace function public.mark_machine_emptied(
    p_machine_id bigint
)
returns public.machines
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_role public.user_role;
    v_owner uuid;
    v_updated public.machines;
begin
    v_role := public.current_user_role();
    if v_role not in ('sklep'::public.user_role, 'admin'::public.user_role) then
        raise exception 'Brak uprawnień sklepu do opróżniania kaucjomatu.';
    end if;

    select store_owner_id into v_owner
    from public.machines
    where id = p_machine_id;

    if not found then
        raise exception 'Nie znaleziono kaucjomatu o id %.', p_machine_id;
    end if;

    if v_role is distinct from 'admin'::public.user_role and v_owner is distinct from auth.uid() then
        raise exception 'Brak uprawnień sklepu do opróżniania wybranego kaucjomatu.';
    end if;

    update public.machines
    set
        fill_pct = 0,
        status = 'working'::public.machine_status,
        last_estimated_at = now()
    where id = p_machine_id
    returning * into v_updated;

    update public.alerts
    set
        is_resolved = true,
        resolved_at = coalesce(resolved_at, now())
    where machine_id = p_machine_id
      and is_resolved = false;

    insert into public.alerts (machine_id, title, message, is_resolved, resolved_at)
    values (
        p_machine_id,
        'Kosz opróżniony przez obsługę (0%)',
        'Obsługa sklepu oznaczyła automat jako opróżniony i przywróciła 0% zapełnienia.',
        true,
        now()
    );

    return v_updated;
end;
$$;

create or replace function public.get_store_machine_stats(
    p_machine_id bigint default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_role public.user_role;
    v_machine_id bigint;
    v_today_count integer;
    v_month_count integer;
    v_avg_emptying_min integer;
    v_buckets jsonb;
    v_day_start timestamptz := (date_trunc('day', now() at time zone 'Europe/Warsaw') at time zone 'Europe/Warsaw');
    v_month_start timestamptz := (date_trunc('month', now() at time zone 'Europe/Warsaw') at time zone 'Europe/Warsaw');
begin
    v_role := public.current_user_role();
    if v_role not in ('sklep'::public.user_role, 'admin'::public.user_role) then
        raise exception 'Brak uprawnień sklepu do przeglądania statystyk.';
    end if;

    if p_machine_id is not null then
        select m.id
        into v_machine_id
        from public.machines m
        where m.id = p_machine_id
          and (v_role = 'admin'::public.user_role or m.store_owner_id = auth.uid());
    else
        select m.id
        into v_machine_id
        from public.machines m
        where (v_role = 'admin'::public.user_role or m.store_owner_id = auth.uid())
        order by (m.store_owner_id = auth.uid()) desc, m.id asc
        limit 1;
    end if;

    if v_machine_id is null then
        raise exception 'Brak przypisanego kaucjomatu dla zalogowanego konta sklepu.';
    end if;

    select coalesce(sum(r.items_count), 0)::integer
    into v_today_count
    from public.returns_log r
    where r.machine_id = v_machine_id
      and r.created_at >= v_day_start;

    select coalesce(sum(r.items_count), 0)::integer
    into v_month_count
    from public.returns_log r
    where r.machine_id = v_machine_id
      and r.created_at >= v_month_start;

    -- Pomijamy syntetyczne wpisy audytowe opróżnienia (resolved_at = created_at)
    select coalesce(
        round(avg(extract(epoch from (a.resolved_at - a.created_at)) / 60.0))::integer,
        0
    )
    into v_avg_emptying_min
    from public.alerts a
    where a.machine_id = v_machine_id
      and a.is_resolved = true
      and a.resolved_at is not null
      and a.resolved_at > a.created_at + interval '1 second';

    with slot_defs(slot_order, hour_label, start_hour, end_hour) as (
        values
            (1, '08:00', 0, 9),
            (2, '11:00', 10, 12),
            (3, '14:00', 13, 15),
            (4, '17:00', 16, 17),
            (5, '19:00', 18, 19),
            (6, '21:00', 20, 23)
    ),
    slot_totals as (
        select
            s.slot_order,
            s.hour_label,
            coalesce(sum(r.items_count), 0)::integer as items_count
        from slot_defs s
        left join public.returns_log r
            on r.machine_id = v_machine_id
            and r.created_at >= now() - interval '30 days'
            and extract(hour from (r.created_at at time zone 'Europe/Warsaw'))::integer between s.start_hour and s.end_hour
        group by s.slot_order, s.hour_label
        order by s.slot_order
    )
    select coalesce(
        jsonb_agg(
            jsonb_build_object(
                'hour_label', st.hour_label,
                'items_count', st.items_count
            )
            order by st.slot_order
        ),
        '[]'::jsonb
    )
    into v_buckets
    from slot_totals st;

    return jsonb_build_object(
        'machine_id', v_machine_id,
        'today_count', v_today_count,
        'month_count', v_month_count,
        'avg_emptying_minutes', greatest(0, v_avg_emptying_min),
        'hourly_buckets', v_buckets
    );
end;
$$;

-- ============================================================================
-- 7. RODO: ANONIMIZACJA OPINII I CZYSZCZENIE W delete_own_account + ESCAPOWANIE SEARCH
-- ============================================================================
create or replace function public.delete_own_account()
returns void
language plpgsql
security definer
set search_path = public, auth, storage, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
begin
    if v_uid is null then
        raise exception 'Brak aktywnej sesji użytkownika.';
    end if;

    -- Anonimizuj dane osobowe w opiniach oraz usuń oczekujące zgłoszenia i tokeny
    update public.reviews
    set author_name = 'Usunięty użytkownik',
        user_id = null
    where user_id = v_uid;

    delete from public.machine_proposals
    where user_id = v_uid
      and status = 'pending'::public.application_status;

    update public.machines
    set store_owner_id = null
    where store_owner_id = v_uid;

    -- Odepnij właściciela z wgranych zdjęć publicznych (uniknięcie błędu FK przy kasowaniu auth.users)
    update storage.objects
    set owner = null
    where owner = v_uid
      and bucket_id = 'machine-photos';

    delete from public.device_tokens where user_id = v_uid;
    delete from public.store_applications where user_id = v_uid;
    delete from public.profiles where id = v_uid;
    delete from auth.users where id = v_uid;
end;
$$;

-- Bezpieczne escapowanie znaków specjalnych ILIKE w search_machines_pl
create or replace function public.search_machines_pl(
    p_query text,
    user_lat double precision default 52.0693,
    user_lng double precision default 19.4803,
    max_results integer default 80
)
returns table (
    id bigint,
    code text,
    name text,
    store_name text,
    address text,
    latitude double precision,
    longitude double precision,
    status public.machine_status,
    fill_pct integer,
    rating_avg numeric,
    rating_count integer,
    opening_hours text,
    photo_url text,
    distance_meters double precision,
    capacity integer,
    last_estimated_at timestamptz
)
language sql
stable
set search_path = public, extensions, pg_temp
as $$
    with cleaned as (
        select trim(coalesce(p_query, '')) as raw_q
    ),
    escaped as (
        select
            raw_q,
            '%' || replace(replace(replace(raw_q, '\', '\\'), '%', '\%'), '_', '\_') || '%' as pattern
        from cleaned
    )
    select
        m.id,
        m.code,
        m.name,
        m.store_name,
        m.address,
        m.latitude,
        m.longitude,
        m.status,
        m.fill_pct,
        m.rating_avg,
        m.rating_count,
        m.opening_hours,
        m.photo_url,
        ST_Distance(
            m.location,
            ST_SetSRID(ST_MakePoint(user_lng, user_lat), 4326)::geography
        ) as distance_meters,
        m.capacity,
        m.last_estimated_at
    from public.machines m, escaped e
    where length(regexp_replace(e.raw_q, '[%_\\]', '', 'g')) >= 2
      and (
          m.address ilike e.pattern escape '\'
          or m.store_name ilike e.pattern escape '\'
          or m.name ilike e.pattern escape '\'
          or m.code ilike e.pattern escape '\'
      )
    order by distance_meters asc
    limit greatest(1, least(max_results, 150));
$$;

-- Ogranicz przestarzałe get_nearest_machines (na wypadek starszych wersji klienta)
drop function if exists public.get_nearest_machines(double precision, double precision, integer);
create or replace function public.get_nearest_machines(
    user_lat double precision,
    user_lng double precision,
    max_distance_meters integer default 20000
)
returns table (
    id bigint,
    code text,
    name text,
    store_name text,
    address text,
    latitude double precision,
    longitude double precision,
    status public.machine_status,
    fill_pct integer,
    rating_avg numeric,
    rating_count integer,
    opening_hours text,
    photo_url text,
    distance_meters double precision,
    capacity integer,
    last_estimated_at timestamptz
)
language sql
stable
set search_path = public, extensions, pg_temp
as $$
    select * from public.get_machines_nearby_fast(
        user_lat,
        user_lng,
        greatest(1000, least(coalesce(max_distance_meters, 20000), 100000)),
        500
    );
$$;

-- ============================================================================
-- 8. JAWNE OGRANICZENIA UPRAWNIEŃ EXECUTE NA WSZYSTKICH UPRZYWILEJOWANYCH RPC
-- ============================================================================
revoke all on function public.record_package_return(bigint, integer) from public, anon;
grant execute on function public.record_package_return(bigint, integer) to authenticated;

revoke all on function public.submit_machine_report(bigint, public.report_type, text) from public, anon;
grant execute on function public.submit_machine_report(bigint, public.report_type, text) to authenticated;

revoke all on function public.review_store_application(bigint, boolean) from public, anon;
grant execute on function public.review_store_application(bigint, boolean) to authenticated;

revoke all on function public.review_machine_proposal(bigint, boolean) from public, anon;
grant execute on function public.review_machine_proposal(bigint, boolean) to authenticated;

revoke all on function public.get_store_machine_stats(bigint) from public, anon;
grant execute on function public.get_store_machine_stats(bigint) to authenticated;

revoke all on function public.mark_machine_emptied(bigint) from public, anon;
grant execute on function public.mark_machine_emptied(bigint) to authenticated;

revoke all on function public.save_learned_machine_photo(bigint, text) from public, anon;
grant execute on function public.save_learned_machine_photo(bigint, text) to authenticated;

revoke all on function public.delete_own_account() from public, anon;
grant execute on function public.delete_own_account() to authenticated;

revoke all on function public.register_device_token(text, boolean) from public, anon;
grant execute on function public.register_device_token(text, boolean) to authenticated;

revoke all on function public.unregister_device_token(text) from public, anon;
grant execute on function public.unregister_device_token(text) to authenticated;

-- ============================================================================
-- 9. JAWNE UPRAWNIENIA DATA API (działa także gdy auto-grant tabel jest wyłączony)
-- ============================================================================
grant usage on schema public to anon, authenticated;

grant select on public.machines, public.reviews, public.reports, public.returns_log to anon, authenticated;
grant select on public.profiles, public.push_dispatch_log to authenticated;
grant select, insert, update, delete on public.machines, public.reviews, public.store_applications, public.alerts, public.device_tokens, public.machine_proposals to authenticated;
grant usage, select on all sequences in schema public to authenticated;

grant execute on function public.get_machines_nearby_fast(double precision, double precision, integer, integer) to anon, authenticated;
grant execute on function public.search_machines_pl(text, double precision, double precision, integer) to anon, authenticated;
grant execute on function public.get_nearest_machines(double precision, double precision, integer) to anon, authenticated;
