-- Kaucjomat.GO: końcowy audyt bezpieczeństwa przed publikacją w Google Play
-- 1) Zablokowanie wycieku historii wizyt użytkowników (user_id + timestamp) z returns_log i reports
-- 2) Przypięcie hosta Storage w RPC zdjęć wyłącznie do projektu Supabase + weryfikacja właściciela + anty-spam
-- 3) Limit anty-spamowy na zgłaszanie nowych punktów (machine_proposals)
-- 4) Ustawienie stałego search_path na funkcjach (eliminacja ostrzeżeń Security Advisor)

-- ============================================================================
-- 1. OCHRONA PRYWATNOŚCI: returns_log i reports (brak publicznego dumpu user_id)
-- ============================================================================
revoke select on public.reports, public.returns_log from anon;

drop policy if exists "Publiczny odczyt zgłoszeń" on public.reports;
drop policy if exists "Użytkownik widzi własne zgłoszenia lub admin" on public.reports;
create policy "Użytkownik widzi własne zgłoszenia lub admin"
on public.reports for select
using (
    user_id = auth.uid()
    or public.current_user_role() = 'admin'
);

drop policy if exists "Publiczny odczyt logu zwrotów do statystyk" on public.returns_log;
drop policy if exists "Użytkownik widzi własne zwroty lub admin" on public.returns_log;
create policy "Użytkownik widzi własne zwroty lub admin"
on public.returns_log for select
using (
    user_id = auth.uid()
    or public.current_user_role() = 'admin'
);

-- ============================================================================
-- 2. PINOWANIE HOSTA STORAGE + WŁASNOŚĆ PLIKU W RPC ZDJĘĆ (blokada spoofingu URL)
-- ============================================================================
create or replace function public.submit_machine_photo_proposal(
    p_machine_id bigint,
    p_photo_url text
)
returns bigint
language plpgsql
security definer
set search_path = public, storage, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_marker text := '/storage/v1/object/public/machine-photos/';
    v_object_path text;
    v_pending_count integer;
    v_hourly_count integer;
    v_proposal_id bigint;
begin
    if v_uid is null then
        raise exception 'Zaloguj się, aby zaproponować zdjęcie kaucjomatu.';
    end if;

    perform pg_advisory_xact_lock(hashtext('photo_proposal:' || v_uid::text));

    if not exists (select 1 from public.machines where id = p_machine_id) then
        raise exception 'Nie znaleziono wskazanego kaucjomatu.';
    end if;

    -- Akceptujemy wyłącznie adres URL z naszego projektu Supabase Storage (folder photo-proposals/)
    if p_photo_url is null
       or p_photo_url !~ '^https://mptyousivhkzcaydnyxb\.supabase\.co/storage/v1/object/public/machine-photos/photo-proposals/[0-9A-Za-z._-]+$' then
        raise exception 'Nieprawidłowy adres zdjęcia propozycji.';
    end if;

    v_object_path := split_part(p_photo_url, v_marker, 2);
    if v_object_path is null or not exists (
        select 1
        from storage.objects o
        where o.bucket_id = 'machine-photos'
          and o.name = v_object_path
          and (
              o.owner = v_uid
              or o.owner_id = v_uid::text
              or public.current_user_role() = 'admin'
          )
    ) then
        raise exception 'Przesłany plik zdjęcia nie został znaleziony lub nie należy do Twojego konta.';
    end if;

    select count(*)::integer
    into v_pending_count
    from public.machine_photo_proposals
    where user_id = v_uid
      and status = 'pending';

    if v_pending_count >= 10 then
        raise exception 'Masz już 10 zdjęć oczekujących na akceptację. Poczekaj na weryfikację administratora.';
    end if;

    select count(*)::integer
    into v_hourly_count
    from public.machine_photo_proposals
    where user_id = v_uid
      and created_at > now() - interval '1 hour';

    if v_hourly_count >= 15 then
        raise exception 'Osiągnięto godzinowy limit propozycji zdjęć. Spróbuj ponownie później.';
    end if;

    insert into public.machine_photo_proposals (
        machine_id,
        user_id,
        photo_url,
        status
    )
    values (
        p_machine_id,
        v_uid,
        p_photo_url,
        'pending'
    )
    returning id into v_proposal_id;

    return v_proposal_id;
end;
$$;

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
       or p_photo_url !~ '^https://mptyousivhkzcaydnyxb\.supabase\.co/storage/v1/object/public/machine-photos/learned/[0-9A-Za-z._-]+$' then
        return false;
    end if;

    v_object_path := split_part(p_photo_url, v_marker, 2);
    if v_object_path is null or v_object_path !~ '^learned/machine_[0-9]+\.(jpg|jpeg|png|webp)$' then
        return false;
    end if;

    if not exists (
        select 1
        from storage.objects o
        where o.bucket_id = 'machine-photos'
          and o.name = v_object_path
          and (
              o.owner = v_uid
              or o.owner_id = v_uid::text
              or public.current_user_role() = 'admin'
          )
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
-- 3. ANTY-SPAM I WALIDACJA URL NA PROPOZYCJACH NOWYCH PUNKTÓW (machine_proposals)
-- ============================================================================
create index if not exists idx_machine_proposals_user_created
    on public.machine_proposals (user_id, created_at desc);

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
    and (
        photo_url is null
        or photo_url ~ '^https://mptyousivhkzcaydnyxb\.supabase\.co/storage/v1/object/public/machine-photos/proposals/[0-9A-Za-z._-]+$'
        or photo_url ~ '^https://[a-zA-Z0-9.-]+\.fbcdn\.net/'
    )
);

create or replace function public.prevent_machine_proposal_spam()
returns trigger
language plpgsql
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_hourly_count integer;
    v_pending_count integer;
begin
    if v_uid is null then
        raise exception 'Zaloguj się, aby zgłosić brakujący kaucjomat.';
    end if;

    new.user_id := v_uid;
    new.store_name := left(trim(coalesce(new.store_name, '')), 120);
    new.address := left(trim(coalesce(new.address, '')), 200);
    new.opening_hours := left(trim(coalesce(nullif(new.opening_hours, ''), '06:00-22:00')), 60);
    if new.note is not null then
        new.note := nullif(left(trim(new.note), 500), '');
    end if;

    perform pg_advisory_xact_lock(hashtext('machine_proposal:' || v_uid::text));

    select count(*)::integer
    into v_hourly_count
    from public.machine_proposals mp
    where mp.user_id = v_uid
      and mp.created_at > now() - interval '1 hour';

    if v_hourly_count >= 10 then
        raise exception 'Osiągnięto godzinowy limit zgłoszeń nowych kaucjomatów. Spróbuj ponownie później.';
    end if;

    select count(*)::integer
    into v_pending_count
    from public.machine_proposals mp
    where mp.user_id = v_uid
      and mp.status = 'pending'::public.application_status;

    if v_pending_count >= 15 then
        raise exception 'Masz już 15 zgłoszeń oczekujących na weryfikację administratora.';
    end if;

    return new;
end;
$$;

drop trigger if exists trg_prevent_machine_proposal_spam on public.machine_proposals;
create trigger trg_prevent_machine_proposal_spam
before insert on public.machine_proposals
for each row execute function public.prevent_machine_proposal_spam();

-- ============================================================================
-- 4. KOMPLETNOŚĆ RODO W delete_own_account() (Storage v2 owner_id + propozycje zdjęć)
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

    update public.reviews
    set author_name = 'Usunięty użytkownik',
        user_id = null
    where user_id = v_uid;

    delete from public.machine_proposals
    where user_id = v_uid
      and status = 'pending'::public.application_status;

    delete from public.machine_photo_proposals
    where user_id = v_uid
      and status = 'pending';

    update public.machines
    set store_owner_id = null
    where store_owner_id = v_uid;

    update storage.objects
    set owner = null,
        owner_id = null
    where (owner = v_uid or owner_id = v_uid::text)
      and bucket_id = 'machine-photos';

    delete from public.device_tokens where user_id = v_uid;
    delete from public.store_applications where user_id = v_uid;
    delete from public.profiles where id = v_uid;
    delete from auth.users where id = v_uid;
end;
$$;

-- ============================================================================
-- 5. STAŁY search_path DLA FUNKCJI (czystość Security Advisor)
-- ============================================================================
create or replace function public.sync_machine_location()
returns trigger
language plpgsql
set search_path = public, extensions, pg_temp
as $$
begin
    new.location := ST_SetSRID(ST_MakePoint(new.longitude, new.latitude), 4326)::geography;
    new.updated_at := now();
    return new;
end;
$$;

alter function public.get_machines_nearby_fast(double precision, double precision, integer, integer)
    set search_path = public, extensions, pg_temp;

revoke all on function public.submit_machine_photo_proposal(bigint, text) from public, anon;
grant execute on function public.submit_machine_photo_proposal(bigint, text) to authenticated;

revoke all on function public.save_learned_machine_photo(bigint, text) from public, anon;
grant execute on function public.save_learned_machine_photo(bigint, text) to authenticated;

revoke all on function public.delete_own_account() from public, anon;
grant execute on function public.delete_own_account() to authenticated;
