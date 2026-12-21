-- Kaucjomat.GO: publiczne, w 100% anonimowe statystyki godzinowe aktywności punktu (zero danych osobowych i zero śledzenia GPS)

create index if not exists idx_reports_machine_created
    on public.reports (machine_id, created_at desc);

create or replace function public.get_machine_public_traffic(
    p_machine_id bigint
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_window_start timestamptz := now() - interval '30 days';
    v_hour_start timestamptz := now() - interval '60 minutes';
    v_returns_samples integer := 0;
    v_reports_samples integer := 0;
    v_last_hour_packages integer := 0;
    v_last_hour_reports integer := 0;
    v_hourly jsonb := '{}'::jsonb;
begin
    if p_machine_id is null or p_machine_id <= 0 then
        return jsonb_build_object(
            'total_samples', 0,
            'last_hour_packages', 0,
            'last_hour_reports', 0,
            'hourly_activity', '{}'::jsonb
        );
    end if;

    select
        count(*)::integer,
        coalesce(sum(case when r.created_at >= v_hour_start then r.items_count else 0 end), 0)::integer
    into v_returns_samples, v_last_hour_packages
    from public.returns_log r
    where r.machine_id = p_machine_id
      and r.created_at >= v_window_start;

    select
        count(*)::integer,
        coalesce(sum(case when rep.created_at >= v_hour_start then 1 else 0 end), 0)::integer
    into v_reports_samples, v_last_hour_reports
    from public.reports rep
    where rep.machine_id = p_machine_id
      and rep.created_at >= v_window_start;

    with combined as (
        select
            extract(hour from (r.created_at at time zone 'Europe/Warsaw'))::integer as h,
            2::integer as weight
        from public.returns_log r
        where r.machine_id = p_machine_id
          and r.created_at >= v_window_start
        union all
        select
            extract(hour from (rep.created_at at time zone 'Europe/Warsaw'))::integer as h,
            3::integer as weight
        from public.reports rep
        where rep.machine_id = p_machine_id
          and rep.created_at >= v_window_start
    ),
    grouped as (
        select h, sum(weight)::integer as score
        from combined
        where h between 7 and 21
        group by h
    )
    select coalesce(jsonb_object_agg(h::text, score), '{}'::jsonb)
    into v_hourly
    from grouped;

    return jsonb_build_object(
        'total_samples', v_returns_samples + v_reports_samples,
        'last_hour_packages', v_last_hour_packages,
        'last_hour_reports', v_last_hour_reports,
        'hourly_activity', v_hourly
    );
end;
$$;

revoke all on function public.get_machine_public_traffic(bigint) from public;
grant execute on function public.get_machine_public_traffic(bigint) to anon, authenticated;
