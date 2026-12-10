-- Kaucjomat.GO: funkcja RPC do rozpatrywania wniosków sklepów przez administratora

create or replace function public.review_store_application(
    p_application_id bigint,
    p_approved boolean
)
returns public.store_applications
language plpgsql
security definer
set search_path = public
as $$
declare
    v_role public.user_role;
    v_next_status public.application_status;
    v_updated public.store_applications;
begin
    v_role := public.current_user_role();
    if v_role is distinct from 'admin'::public.user_role then
        raise exception 'Brak uprawnień administratora do rozpatrywania wniosków';
    end if;

    v_next_status := case
        when p_approved then 'approved'::public.application_status
        else 'rejected'::public.application_status
    end;

    update public.store_applications
    set
        status = v_next_status,
        reviewed_at = now(),
        reviewed_by = auth.uid()
    where id = p_application_id
    returning * into v_updated;

    if not found then
        raise exception 'Nie znaleziono wniosku o id %', p_application_id;
    end if;

    if p_approved then
        update public.profiles
        set role = 'sklep'::public.user_role
        where id = v_updated.user_id
          and role = 'user'::public.user_role;

        update public.machines
        set store_owner_id = v_updated.user_id
        where id = v_updated.machine_id;
    end if;

    return v_updated;
end;
$$;
