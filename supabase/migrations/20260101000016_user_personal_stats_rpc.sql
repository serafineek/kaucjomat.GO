-- Kaucjomat.GO: osobiste statystyki zwrotów użytkownika (ostatnie 6 miesięcy + najczęstszy kaucjomat)
-- Dane wyłącznie statystyczne/orientacyjne (aplikacja nie prowadzi portfela ani wypłat).

create or replace function public.get_my_return_stats()
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_now_local timestamp := now() at time zone 'Europe/Warsaw';
    v_current_month_start timestamp := date_trunc('month', v_now_local);
    v_total_log integer;
    v_profile_count integer;
    v_total_items integer;
    v_current_month_items integer;
    v_monthly jsonb;
    v_top_machine jsonb;
begin
    if v_uid is null then
        raise exception 'Zaloguj się, aby zobaczyć swoje statystyki.';
    end if;

    select coalesce(sum(rl.items_count), 0)::integer
    into v_total_log
    from public.returns_log rl
    where rl.user_id = v_uid;

    select coalesce(p.returned_count, 0)::integer
    into v_profile_count
    from public.profiles p
    where p.id = v_uid;

    v_total_items := greatest(coalesce(v_total_log, 0), coalesce(v_profile_count, 0));

    select coalesce(sum(rl.items_count), 0)::integer
    into v_current_month_items
    from public.returns_log rl
    where rl.user_id = v_uid
      and (rl.created_at at time zone 'Europe/Warsaw') >= v_current_month_start;

    with months as (
        select
            (v_current_month_start - make_interval(months => offset_m)) as month_start
        from generate_series(5, 0, -1) as offset_m
    ),
    monthly_totals as (
        select
            m.month_start,
            to_char(m.month_start, 'YYYY-MM') as month_key,
            extract(month from m.month_start)::integer as month_number,
            coalesce(sum(rl.items_count), 0)::integer as items_count
        from months m
        left join public.returns_log rl
            on rl.user_id = v_uid
            and (rl.created_at at time zone 'Europe/Warsaw') >= m.month_start
            and (rl.created_at at time zone 'Europe/Warsaw') < (m.month_start + interval '1 month')
        group by m.month_start
        order by m.month_start asc
    )
    select coalesce(
        jsonb_agg(
            jsonb_build_object(
                'month_key', mt.month_key,
                'month_number', mt.month_number,
                'items_count', mt.items_count
            )
            order by mt.month_start asc
        ),
        '[]'::jsonb
    )
    into v_monthly
    from monthly_totals mt;

    select jsonb_build_object(
        'machine_id', sub.machine_id,
        'machine_name', sub.machine_name,
        'store_name', sub.store_name,
        'address', sub.address,
        'visits_count', sub.visits_count,
        'items_count', sub.items_count
    )
    into v_top_machine
    from (
        select
            rl.machine_id,
            coalesce(m.name, 'Kaucjomat #' || rl.machine_id::text) as machine_name,
            coalesce(m.store_name, 'Kaucjomat') as store_name,
            coalesce(m.address, '') as address,
            count(*)::integer as visits_count,
            coalesce(sum(rl.items_count), 0)::integer as items_count
        from public.returns_log rl
        left join public.machines m on m.id = rl.machine_id
        where rl.user_id = v_uid
        group by rl.machine_id, m.name, m.store_name, m.address
        order by count(*) desc, sum(rl.items_count) desc
        limit 1
    ) sub;

    return jsonb_build_object(
        'total_items', v_total_items,
        'current_month_items', v_current_month_items,
        'monthly_history', v_monthly,
        'top_machine', v_top_machine
    );
end;
$$;

revoke all on function public.get_my_return_stats() from public, anon;
grant execute on function public.get_my_return_stats() to authenticated;
