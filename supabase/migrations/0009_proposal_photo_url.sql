-- Dodanie opcjonalnego zdjęcia (z Google Maps, aparatu lub galerii) do zgłoszenia nowego kaucjomatu

alter table public.machine_proposals
    add column if not exists photo_url text;

create or replace function public.review_machine_proposal(
    p_proposal_id bigint,
    p_approved boolean
)
returns public.machine_proposals
language plpgsql
security definer
set search_path = public
as $$
declare
    v_role public.user_role;
    v_proposal public.machine_proposals;
    v_next_id bigint;
    v_code text;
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
    returning * into v_proposal;

    if not found then
        raise exception 'Nie znaleziono zgłoszenia kaucjomatu o id %', p_proposal_id;
    end if;

    if p_approved then
        select coalesce(max(id), 70) + 1 into v_next_id from public.machines;
        v_code := '#' || v_next_id::text;

        insert into public.machines (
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
            v_code,
            'Kaucjomat ' || v_code || ' • ' || split_part(v_proposal.store_name, ',', 1),
            v_proposal.store_name,
            v_proposal.address,
            v_proposal.latitude,
            v_proposal.longitude,
            'working'::public.machine_status,
            0,
            coalesce(nullif(trim(v_proposal.opening_hours), ''), '06:00-22:00'),
            v_proposal.photo_url
        );
    end if;

    return v_proposal;
end;
$$;
