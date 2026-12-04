-- Kaucjomat.GO: polityki RLS, funkcje RPC, Realtime oraz bucket Storage

create or replace function public.current_user_role()
returns public.user_role
language sql
stable
security definer
set search_path = public
as $$
    select role from public.profiles where id = auth.uid()
$$;

-- Włączenie RLS na wszystkich tabelach
alter table public.profiles enable row level security;
alter table public.machines enable row level security;
alter table public.reports enable row level security;
alter table public.reviews enable row level security;
alter table public.store_applications enable row level security;
alter table public.alerts enable row level security;
alter table public.device_tokens enable row level security;

-- PROFILES
create policy "Użytkownik czyta własny profil lub admin"
on public.profiles for select
using (id = auth.uid() or public.current_user_role() = 'admin');

create policy "Użytkownik aktualizuje własny profil"
on public.profiles for update
using (id = auth.uid())
with check (id = auth.uid());

-- MACHINES
create policy "Publiczny odczyt kaucjomatów"
on public.machines for select
using (true);

create policy "Admin zarządza kaucjomatami"
on public.machines for all
using (public.current_user_role() = 'admin')
with check (public.current_user_role() = 'admin');

create policy "Sklep aktualizuje swój przypisany kaucjomat"
on public.machines for update
using (store_owner_id = auth.uid() and public.current_user_role() in ('sklep', 'admin'))
with check (store_owner_id = auth.uid() and public.current_user_role() in ('sklep', 'admin'));

-- REPORTS
create policy "Publiczny odczyt zgłoszeń"
on public.reports for select
using (true);

create policy "Zalogowany użytkownik wysyła zgłoszenie"
on public.reports for insert
with check (auth.uid() is not null);

-- REVIEWS
create policy "Publiczny odczyt opinii"
on public.reviews for select
using (true);

create policy "Zalogowany użytkownik dodaje opinię"
on public.reviews for insert
with check (auth.uid() is not null and (user_id is null or user_id = auth.uid()));

-- STORE APPLICATIONS
create policy "Sklep widzi własne wnioski, admin widzi wszystkie"
on public.store_applications for select
using (user_id = auth.uid() or public.current_user_role() = 'admin');

create policy "Użytkownik składa wniosek sklepu"
on public.store_applications for insert
with check (user_id = auth.uid());

create policy "Admin rozpatruje wnioski"
on public.store_applications for update
using (public.current_user_role() = 'admin')
with check (public.current_user_role() = 'admin');

-- ALERTS
create policy "Właściciel sklepu lub admin czyta alerty"
on public.alerts for select
using (
    public.current_user_role() = 'admin'
    or exists (
        select 1 from public.machines m
        where m.id = alerts.machine_id and m.store_owner_id = auth.uid()
    )
);

create policy "Właściciel sklepu lub admin oznacza alerty"
on public.alerts for update
using (
    public.current_user_role() = 'admin'
    or exists (
        select 1 from public.machines m
        where m.id = alerts.machine_id and m.store_owner_id = auth.uid()
    )
);

-- DEVICE TOKENS
create policy "Użytkownik zarządza swoimi tokenami FCM"
on public.device_tokens for all
using (user_id = auth.uid())
with check (user_id = auth.uid());

-- Bezpieczne zgłoszenie przepełnienia/awarii aktualizujące status i alert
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
begin
    insert into public.reports (machine_id, user_id, type, note)
    values (p_machine_id, auth.uid(), p_type, p_note);

    if p_type = 'full' then
        update public.machines
        set status = 'full', fill_pct = 100
        where id = p_machine_id;

        insert into public.alerts (machine_id, title, message)
        values (
            p_machine_id,
            'Kaucjomat pełny – wymagana obsługa',
            coalesce(nullif(trim(p_note), ''), 'Użytkownik zgłosił przepełnienie automatu (100%).')
        );
    else
        update public.machines
        set status = 'fault'
        where id = p_machine_id;

        insert into public.alerts (machine_id, title, message)
        values (
            p_machine_id,
            'Zgłoszono awarię automatu',
            coalesce(nullif(trim(p_note), ''), 'Użytkownik zgłosił usterkę techniczną.')
        );
    end if;
end;
$$;

-- Wyszukiwanie najbliższych kaucjomatów przez PostGIS
create or replace function public.get_nearest_machines(
    user_lat double precision,
    user_lng double precision,
    max_distance_meters integer default 15000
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
    distance_meters double precision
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
        ) as distance_meters
    from public.machines m
    where ST_DWithin(
        m.location,
        ST_SetSRID(ST_MakePoint(user_lng, user_lat), 4326)::geography,
        max_distance_meters
    )
    order by distance_meters asc;
$$;

-- Storage bucket na zdjęcia kaucjomatów
insert into storage.buckets (id, name, public)
values ('machine-photos', 'machine-photos', true)
on conflict (id) do nothing;

create policy "Publiczny odczyt zdjęć kaucjomatów"
on storage.objects for select
using (bucket_id = 'machine-photos');

create policy "Sklep i admin mogą dodawać zdjęcia kaucjomatów"
on storage.objects for insert
with check (
    bucket_id = 'machine-photos'
    and public.current_user_role() in ('sklep', 'admin')
);

-- Publikacja Realtime dla aktualizacji między telefonami
alter publication supabase_realtime add table public.machines;
alter publication supabase_realtime add table public.alerts;
alter publication supabase_realtime add table public.reviews;
