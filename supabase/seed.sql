-- Dane startowe kaucjomatów (Rzeszów, spójne z makietą UI)

insert into public.machines (id, code, name, store_name, address, latitude, longitude, status, fill_pct, rating_avg, rating_count, opening_hours, photo_url)
values
    (4,  '#04', 'Kaucjomat #04 • Biedronka', 'Biedronka, ul. Rejtana 25',        'ul. Rejtana 25',       50.0308, 22.0165, 'working', 32,  4.80, 2, '06:00-22:00', null),
    (11, '#11', 'Kaucjomat #11 • Lidl',      'Lidl, al. Piłsudskiego 12',        'al. Piłsudskiego 12',  50.0442, 22.0018, 'almost',  86,  4.30, 1, '06:00-22:00', null),
    (7,  '#07', 'Kaucjomat #07 • Galeria',   'Galeria Rzeszów, al. Cieplińskiego','al. Cieplińskiego 14', 50.0419, 21.9951, 'fault',   100, 3.60, 1, '09:00-21:00', null),
    (19, '#19', 'Kaucjomat #19 • Kaufland',  'Kaufland, ul. Okulickiego 8',      'ul. Okulickiego 8',    50.0521, 21.9789, 'working', 18,  4.90, 1, '06:00-23:00', null)
on conflict (id) do nothing;

select setval(pg_get_serial_sequence('public.machines', 'id'), greatest((select max(id) from public.machines), 1));

insert into public.reviews (machine_id, author_name, rating, comment)
values
    (4,  'Michał K.',  5, 'Szybko przyjmuje opakowania kaucyjne, brak kolejki i czytelny paragon.'),
    (4,  'Anna Nowak', 5, 'Automat czysty i sprawny, obsługa sklepu szybko opróżnia kosz.'),
    (11, 'Tomasz W.',  4, 'Sprawny, ale wieczorem bywa prawie pełny.'),
    (7,  'Kamil Z.',   4, 'Dobra lokalizacja w galerii, czasem wymaga restartu po zapełnieniu.'),
    (19, 'Karolina M.',5, 'Duży automat, bardzo szybko liczy butelki i puszki.');

insert into public.alerts (machine_id, title, message, is_resolved)
values
    (4, 'Kosz opróżniony przez obsługę (0%)', 'Automat gotowy do przyjmowania opakowań.', true),
    (7, 'Automat wymaga serwisu', 'Zgłoszono zapełnienie 100% i chwilową usterkę.', false);
