-- Kaucjomat.GO: skalowalność dla wielu użytkowników (Free Tier), anty-spam oraz usuwanie konta (Google Play)

create extension if not exists pg_trgm;

create index if not exists idx_machines_lat_lng
    on public.machines (latitude, longitude);

create index if not exists idx_machines_name_trgm
    on public.machines using gin (name gin_trgm_ops);

create index if not exists idx_machines_store_name_trgm
    on public.machines using gin (store_name gin_trgm_ops);

create index if not exists idx_machines_address_trgm
    on public.machines using gin (address gin_trgm_ops);

create index if not exists idx_machines_code_trgm
    on public.machines using gin (code gin_trgm_ops);

create index if not exists idx_reports_user_machine_type_created
    on public.reports (user_id, machine_id, type, created_at desc);

create index if not exists idx_reviews_user_machine_created
    on public.reviews (user_id, machine_id, created_at desc);

-- Szybkie pobieranie kaucjomatów w pobliżu (oszczędza transfer Supabase Free Tier)
create or replace function public.get_machines_nearby_fast(
    user_lat double precision,
    user_lng double precision,
    max_distance_meters integer default 80000,
    max_results integer default 900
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
as $$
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
    from public.machines m
    where ST_DWithin(
        m.location,
        ST_SetSRID(ST_MakePoint(user_lng, user_lat), 4326)::geography,
        greatest(1000, least(max_distance_meters, 250000))
    )
    order by m.location <-> ST_SetSRID(ST_MakePoint(user_lng, user_lat), 4326)::geography
    limit greatest(1, least(max_results, 1500));
$$;

-- Ogólnopolskie wyszukiwanie tekstowe po stronie bazy (tylko pasujące rekordy)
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
as $$
    with needle as (
        select '%' || trim(coalesce(p_query, '')) || '%' as pattern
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
    from public.machines m, needle n
    where length(trim(coalesce(p_query, ''))) >= 2
      and (
          m.address ilike n.pattern
          or m.store_name ilike n.pattern
          or m.name ilike n.pattern
          or m.code ilike n.pattern
      )
    order by distance_meters asc
    limit greatest(1, least(max_results, 150));
$$;

-- Anty-spam na zgłoszeniach awarii/przepełnień (maks. 1 zgłoszenie danego typu na automat co 15 min)
create or replace function public.submit_machine_report(
    p_machine_id bigint,
    p_type public.report_type,
    p_note text default null
)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
begin
    if v_uid is null then
        raise exception 'Zaloguj się, aby wysłać zgłoszenie.';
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

-- Anty-spam na opiniach (maks. 1 opinia na ten sam automat co 10 min)
create or replace function public.prevent_review_spam()
returns trigger
language plpgsql
as $$
begin
    if new.user_id is not null and exists (
        select 1
        from public.reviews r
        where r.machine_id = new.machine_id
          and r.user_id = new.user_id
          and r.created_at > now() - interval '10 minutes'
    ) then
        raise exception 'Możesz dodać kolejną opinię dla tego automatu za 10 minut.';
    end if;
    return new;
end;
$$;

drop trigger if exists trg_prevent_review_spam on public.reviews;
create trigger trg_prevent_review_spam
before insert on public.reviews
for each row execute function public.prevent_review_spam();

-- Samodzielne, trwałe usunięcie konta wymagane przez politykę Google Play
create or replace function public.delete_own_account()
returns void
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    v_uid uuid := auth.uid();
begin
    if v_uid is null then
        raise exception 'Brak aktywnej sesji użytkownika.';
    end if;

    delete from public.device_tokens where user_id = v_uid;
    delete from public.store_applications where user_id = v_uid;
    delete from public.profiles where id = v_uid;
    delete from auth.users where id = v_uid;
end;
$$;
