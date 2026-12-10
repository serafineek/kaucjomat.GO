-- Kaucjomat.GO: statystyki sklepu (KPI z returns_log i alerts + wykres godzin szczytu)

alter table public.alerts
    add column if not exists resolved_at timestamptz;

create or replace function public.get_store_machine_stats(
    p_machine_id bigint default null
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_role public.user_role;
    v_machine_id bigint;
    v_today_count integer;
    v_month_count integer;
    v_avg_emptying_min integer;
    v_buckets jsonb;
begin
    v_role := public.current_user_role();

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
        raise exception 'Brak przypisanego kaucjomatu dla zalogowanego konta sklepu';
    end if;

    select coalesce(sum(r.items_count), 0)::integer
    into v_today_count
    from public.returns_log r
    where r.machine_id = v_machine_id
      and r.created_at >= date_trunc('day', now());

    select coalesce(sum(r.items_count), 0)::integer
    into v_month_count
    from public.returns_log r
    where r.machine_id = v_machine_id
      and r.created_at >= date_trunc('month', now());

    select coalesce(
        round(avg(extract(epoch from (a.resolved_at - a.created_at)) / 60.0))::integer,
        14
    )
    into v_avg_emptying_min
    from public.alerts a
    where a.machine_id = v_machine_id
      and a.is_resolved = true
      and a.resolved_at is not null
      and a.resolved_at >= a.created_at;

    with slot_defs(slot_order, hour_label, start_hour, end_hour) as (
        values
            (1, '08:00', 6, 9),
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
            and extract(hour from r.created_at)::integer between s.start_hour and s.end_hour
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
        'avg_emptying_minutes', greatest(1, v_avg_emptying_min),
        'hourly_buckets', v_buckets
    );
end;
$$;
