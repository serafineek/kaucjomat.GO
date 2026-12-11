-- Kaucjomat.GO: system propozycji zdjęć kaucjomatów do akceptacji administratora
-- oraz poprawa polityk Storage (kompatybilność z Supabase Storage v2 owner/owner_id).

-- 1. Polityki Storage dla bucketa machine-photos
drop policy if exists "Zalogowany wgrywa zdjęcie propozycji kaucjomatu" on storage.objects;
create policy "Zalogowany wgrywa zdjęcie propozycji kaucjomatu"
on storage.objects for insert
with check (
    bucket_id = 'machine-photos'
    and auth.uid() is not null
    and (storage.foldername(name))[1] = 'proposals'
    and (owner is null or owner = auth.uid())
);

drop policy if exists "Zalogowany wgrywa propozycję zdjęcia automatu" on storage.objects;
create policy "Zalogowany wgrywa propozycję zdjęcia automatu"
on storage.objects for insert
with check (
    bucket_id = 'machine-photos'
    and auth.uid() is not null
    and (storage.foldername(name))[1] = 'photo-proposals'
    and (owner is null or owner = auth.uid())
);

drop policy if exists "Zalogowany zapisuje nauczone zdjęcia kaucjomatów" on storage.objects;
create policy "Zalogowany zapisuje nauczone zdjęcia kaucjomatów"
on storage.objects for insert
with check (
    bucket_id = 'machine-photos'
    and auth.uid() is not null
    and (storage.foldername(name))[1] = 'learned'
    and (owner is null or owner = auth.uid())
);

drop policy if exists "Admin usuwa zdjęcia kaucjomatów" on storage.objects;
create policy "Admin usuwa zdjęcia kaucjomatów"
on storage.objects for delete
using (
    bucket_id = 'machine-photos'
    and public.current_user_role() = 'admin'
);

-- 2. Tabela propozycji zdjęć istniejących kaucjomatów (moderacja przed publikacją)
create table if not exists public.machine_photo_proposals (
    id bigint generated always as identity primary key,
    machine_id bigint not null references public.machines(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    photo_url text not null,
    status text not null default 'pending' check (status in ('pending', 'approved', 'rejected')),
    created_at timestamptz not null default now(),
    reviewed_by uuid references public.profiles(id) on delete set null,
    reviewed_at timestamptz
);

create index if not exists idx_machine_photo_proposals_status_created
    on public.machine_photo_proposals (status, created_at desc);

create index if not exists idx_machine_photo_proposals_machine_id
    on public.machine_photo_proposals (machine_id);

create index if not exists idx_machine_photo_proposals_user_status
    on public.machine_photo_proposals (user_id, status);

alter table public.machine_photo_proposals enable row level security;

drop policy if exists "Użytkownik widzi własne propozycje zdjęć" on public.machine_photo_proposals;
create policy "Użytkownik widzi własne propozycje zdjęć"
on public.machine_photo_proposals for select
using (
    user_id = auth.uid()
    or public.current_user_role() = 'admin'
);

-- 3. RPC: zgłoszenie propozycji zdjęcia przez zalogowanego użytkownika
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
    v_proposal_id bigint;
begin
    if v_uid is null then
        raise exception 'Zaloguj się, aby zaproponować zdjęcie kaucjomatu.';
    end if;

    if not exists (select 1 from public.machines where id = p_machine_id) then
        raise exception 'Nie znaleziono wskazanego kaucjomatu.';
    end if;

    if p_photo_url is null
       or p_photo_url !~ '^https://[a-zA-Z0-9.-]+/storage/v1/object/public/machine-photos/photo-proposals/[0-9A-Za-z._-]+$' then
        raise exception 'Nieprawidłowy adres zdjęcia propozycji.';
    end if;

    v_object_path := split_part(p_photo_url, v_marker, 2);
    if v_object_path is null or not exists (
        select 1
        from storage.objects o
        where o.bucket_id = 'machine-photos'
          and o.name = v_object_path
    ) then
        raise exception 'Przesłany plik zdjęcia nie został znaleziony w pamięci chmurowej.';
    end if;

    select count(*)
    into v_pending_count
    from public.machine_photo_proposals
    where user_id = v_uid
      and status = 'pending';

    if v_pending_count >= 10 then
        raise exception 'Masz już 10 zdjęć oczekujących na akceptację. Poczekaj na weryfikację administratora.';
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

-- 4. RPC: lista propozycji zdjęć dla Panelu Administratora
create or replace function public.get_admin_photo_proposals(
    p_status text default null
)
returns table (
    id bigint,
    machine_id bigint,
    machine_name text,
    machine_address text,
    current_photo_url text,
    proposed_photo_url text,
    submitter_name text,
    status text,
    created_at timestamptz
)
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_role public.user_role;
    v_filter text := nullif(lower(trim(coalesce(p_status, ''))), '');
begin
    v_role := public.current_user_role();
    if v_role is distinct from 'admin'::public.user_role then
        raise exception 'Brak uprawnień administratora.';
    end if;

    return query
    select
        pp.id,
        pp.machine_id,
        coalesce(m.name, 'Kaucjomat #' || pp.machine_id::text) as machine_name,
        coalesce(m.address, '') as machine_address,
        m.photo_url as current_photo_url,
        pp.photo_url as proposed_photo_url,
        coalesce(p.display_name, 'Użytkownik') as submitter_name,
        pp.status,
        pp.created_at
    from public.machine_photo_proposals pp
    left join public.machines m on m.id = pp.machine_id
    left join public.profiles p on p.id = pp.user_id
    where v_filter is null or pp.status = v_filter
    order by
        case when pp.status = 'pending' then 0 else 1 end asc,
        pp.created_at desc
    limit 200;
end;
$$;

-- 5. RPC: zatwierdzenie lub odrzucenie propozycji zdjęcia przez administratora
create or replace function public.review_machine_photo_proposal(
    p_proposal_id bigint,
    p_approved boolean
)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_role public.user_role;
    v_proposal public.machine_photo_proposals;
begin
    v_role := public.current_user_role();
    if v_role is distinct from 'admin'::public.user_role then
        raise exception 'Brak uprawnień administratora.';
    end if;

    select *
    into v_proposal
    from public.machine_photo_proposals
    where id = p_proposal_id
    for update;

    if not found then
        raise exception 'Nie znaleziono propozycji zdjęcia o id %.', p_proposal_id;
    end if;

    if p_approved then
        update public.machines
        set
            photo_url = v_proposal.photo_url,
            updated_at = now()
        where id = v_proposal.machine_id;

        update public.machine_photo_proposals
        set
            status = 'approved',
            reviewed_by = v_uid,
            reviewed_at = now()
        where id = p_proposal_id;
    else
        update public.machine_photo_proposals
        set
            status = 'rejected',
            reviewed_by = v_uid,
            reviewed_at = now()
        where id = p_proposal_id;
    end if;
end;
$$;

revoke all on function public.submit_machine_photo_proposal(bigint, text) from public, anon;
grant execute on function public.submit_machine_photo_proposal(bigint, text) to authenticated;

revoke all on function public.get_admin_photo_proposals(text) from public, anon;
grant execute on function public.get_admin_photo_proposals(text) to authenticated;

revoke all on function public.review_machine_photo_proposal(bigint, boolean) from public, anon;
grant execute on function public.review_machine_photo_proposal(bigint, boolean) to authenticated;
