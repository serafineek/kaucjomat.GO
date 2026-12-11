-- Kaucjomat.GO: funkcje RPC dla Panelu Administratora do moderacji zgłoszeń treści (UGC)
-- Zwraca pełny podgląd zgłoszonej opinii / zdjęcia oraz pozwala usunąć treść lub odrzucić zgłoszenie.

create or replace function public.get_admin_content_reports(
    p_status text default null
)
returns table (
    id bigint,
    target_type text,
    machine_id bigint,
    machine_name text,
    machine_address text,
    machine_photo_url text,
    review_id bigint,
    review_author text,
    review_rating integer,
    review_comment text,
    reporter_name text,
    reason text,
    details text,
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
        cr.id,
        cr.target_type,
        cr.machine_id,
        coalesce(m.name, 'Kaucjomat #' || cr.machine_id::text) as machine_name,
        coalesce(m.address, '') as machine_address,
        m.photo_url as machine_photo_url,
        cr.review_id,
        r.author_name as review_author,
        r.rating as review_rating,
        r.comment as review_comment,
        coalesce(p.display_name, 'Użytkownik') as reporter_name,
        cr.reason,
        cr.details,
        cr.status,
        cr.created_at
    from public.content_reports cr
    left join public.machines m on m.id = cr.machine_id
    left join public.reviews r on r.id = cr.review_id
    left join public.profiles p on p.id = cr.reporter_user_id
    where v_filter is null or cr.status = v_filter
    order by
        case when cr.status = 'pending' then 0 else 1 end asc,
        cr.created_at desc
    limit 200;
end;
$$;

create or replace function public.resolve_ugc_content_report(
    p_report_id bigint,
    p_action text
)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_role public.user_role;
    v_action text := lower(trim(coalesce(p_action, '')));
    v_report public.content_reports;
begin
    v_role := public.current_user_role();
    if v_role is distinct from 'admin'::public.user_role then
        raise exception 'Brak uprawnień administratora.';
    end if;

    if v_action not in ('remove_content', 'dismiss') then
        raise exception 'Nieprawidłowa akcja moderacyjna.';
    end if;

    select *
    into v_report
    from public.content_reports
    where id = p_report_id
    for update;

    if not found then
        raise exception 'Nie znaleziono zgłoszenia o id %.', p_report_id;
    end if;

    if v_action = 'remove_content' then
        if v_report.target_type = 'review' and v_report.review_id is not null then
            -- Najpierw zaktualizuj wszystkie oczekujące zgłoszenia tej opinii (zanim FK ON DELETE SET NULL wyzeruje review_id)
            update public.content_reports
            set status = 'reviewed'
            where id = p_report_id
               or (target_type = 'review' and review_id = v_report.review_id and status = 'pending');

            delete from public.reviews
            where id = v_report.review_id;
        elsif v_report.target_type = 'photo' then
            update public.machines
            set photo_url = null
            where id = v_report.machine_id;

            update public.content_reports
            set status = 'reviewed'
            where (id = p_report_id or (target_type = 'photo' and machine_id = v_report.machine_id and status = 'pending'));
        else
            update public.content_reports
            set status = 'reviewed'
            where id = p_report_id;
        end if;
    else
        update public.content_reports
        set status = 'dismissed'
        where id = p_report_id;
    end if;
end;
$$;

revoke all on function public.get_admin_content_reports(text) from public, anon;
grant execute on function public.get_admin_content_reports(text) to authenticated;

revoke all on function public.resolve_ugc_content_report(bigint, text) from public, anon;
grant execute on function public.resolve_ugc_content_report(bigint, text) to authenticated;
