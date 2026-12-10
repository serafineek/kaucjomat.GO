-- Kaucjomat.GO: funkcja RPC oznaczająca kaucjomat jako opróżniony (reset do 0% i status working)

create or replace function public.mark_machine_emptied(
    p_machine_id bigint
)
returns public.machines
language plpgsql
security definer
set search_path = public
as $$
declare
    v_role public.user_role;
    v_updated public.machines;
begin
    v_role := public.current_user_role();

    select *
    into v_updated
    from public.machines
    where id = p_machine_id
    for update;

    if not found then
        raise exception 'Nie znaleziono kaucjomatu o id %', p_machine_id;
    end if;

    if v_role is distinct from 'admin'::public.user_role
       and not (v_role = 'sklep'::public.user_role and v_updated.store_owner_id = auth.uid()) then
        raise exception 'Brak uprawnień sklepu do opróżniania wybranego kaucjomatu';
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
