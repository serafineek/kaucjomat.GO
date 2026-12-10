-- Nauka i zapisywanie raz pobranych zdjęć lokalizacji w Supabase Storage + tabeli machines

drop policy if exists "Zalogowany zapisuje nauczone zdjęcia kaucjomatów" on storage.objects;
create policy "Zalogowany zapisuje nauczone zdjęcia kaucjomatów"
on storage.objects for insert
with check (
    bucket_id = 'machine-photos'
    and auth.uid() is not null
    and (storage.foldername(name))[1] = 'learned'
);

drop policy if exists "Zalogowany aktualizuje nauczone zdjęcia kaucjomatów" on storage.objects;
create policy "Zalogowany aktualizuje nauczone zdjęcia kaucjomatów"
on storage.objects for update
using (
    bucket_id = 'machine-photos'
    and auth.uid() is not null
    and (storage.foldername(name))[1] = 'learned'
)
with check (
    bucket_id = 'machine-photos'
    and auth.uid() is not null
    and (storage.foldername(name))[1] = 'learned'
);

create or replace function public.save_learned_machine_photo(
    p_machine_id bigint,
    p_photo_url text
)
returns boolean
language plpgsql
security definer
set search_path = public
as $$
begin
    if auth.uid() is null then
        return false;
    end if;

    if p_photo_url is null or p_photo_url !~ '^https://' then
        return false;
    end if;

    update public.machines
    set photo_url = p_photo_url
    where id = p_machine_id
      and (photo_url is null or length(trim(photo_url)) = 0);

    return found;
end;
$$;
