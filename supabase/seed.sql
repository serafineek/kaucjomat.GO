-- Dane startowe kaucjomatów (Rzeszów i Tarnobrzeg)

insert into public.machines (id, code, name, store_name, address, latitude, longitude, status, fill_pct, rating_avg, rating_count, opening_hours, photo_url)
values
    (4,  '#04', 'Kaucjomat #04 • Biedronka',            'Biedronka, ul. Rejtana 25',        'ul. Rejtana 25, Rzeszów',                50.03080, 22.01650, 'working', 32,  4.80, 2, '06:00-22:00', 'android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_biedronka'),
    (11, '#11', 'Kaucjomat #11 • Lidl',                 'Lidl, al. Piłsudskiego 12',        'al. Piłsudskiego 12, Rzeszów',           50.04420, 22.00180, 'almost',  86,  4.30, 1, '06:00-22:00', 'android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_lidl'),
    (7,  '#07', 'Kaucjomat #07 • Galeria',              'Galeria Rzeszów, al. Cieplińskiego','al. Cieplińskiego 14, Rzeszów',         50.04190, 21.99510, 'fault',   100, 3.60, 1, '09:00-21:00', 'android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_galeria'),
    (19, '#19', 'Kaucjomat #19 • Kaufland',             'Kaufland, ul. Okulickiego 8',      'ul. Okulickiego 8, Rzeszów',             50.05210, 21.97890, 'working', 18,  4.90, 1, '06:00-23:00', 'android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_kaufland'),
    (21, '#21', 'Kaucjomat #21 • Kaufland',             'Kaufland, al. Rejtana 40',         'al. Tadeusza Rejtana 40, Rzeszów',       50.02010, 22.01580, 'working', 24,  4.70, 3, '06:00-22:00', 'android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_kaufland'),
    (22, '#22', 'Kaucjomat #22 • Kaufland',             'Kaufland, al. Okulickiego 14A',    'al. Gen. L. Okulickiego 14A, Rzeszów',   50.04980, 21.98920, 'working', 41,  4.60, 2, '06:00-22:00', 'android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_kaufland'),
    (23, '#23', 'Kaucjomat #23 • Auchan',               'Auchan, al. Okulickiego 20',       'al. Gen. L. Okulickiego 20, Rzeszów',    50.05495, 21.99115, 'working', 29,  4.80, 4, '07:00-22:00', 'android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_auchan'),
    (24, '#24', 'Kaucjomat #24 • Auchan',               'Auchan, ul. Paderewskiego 35',     'ul. Ignacego Paderewskiego 35, Rzeszów', 50.02763, 22.03506, 'almost',  82,  4.50, 2, '07:00-22:00', 'android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_auchan'),
    (25, '#25', 'Kaucjomat #25 • Lidl',                 'Lidl, ul. Lubelska 15',            'ul. Lubelska 15, Rzeszów',               50.05540, 22.00560, 'working', 15,  4.90, 2, '06:00-22:00', 'android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_lidl'),
    (26, '#26', 'Kaucjomat #26 • Lidl',                 'Lidl, al. Armii Krajowej 98',      'al. Armii Krajowej 98, Rzeszów',         50.03230, 22.03240, 'working', 47,  4.60, 1, '06:00-22:00', 'android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_lidl'),
    (27, '#27', 'Kaucjomat #27 • Biedronka',            'Biedronka, ul. Przemysłowa 3',     'ul. Przemysłowa 3, Rzeszów',             50.02438, 21.97294, 'working', 36,  4.40, 1, '06:00-22:00', 'android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_biedronka'),
    (28, '#28', 'Kaucjomat #28 • Biedronka',            'Biedronka, ul. Ofiar Katynia 15',  'ul. Ofiar Katynia 15, Rzeszów',          50.05311, 21.97778, 'working', 52,  4.50, 2, '06:00-22:00', 'android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_biedronka'),
    (29, '#29', 'Kaucjomat #29 • Biedronka',            'Biedronka, ul. Strażacka 10',      'ul. Strażacka 10, Rzeszów',              50.00156, 22.01772, 'working', 21,  4.70, 1, '06:00-22:00', 'android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_biedronka'),
    (30, '#30', 'Kaucjomat #30 • Biedronka',            'Biedronka, ul. Witolda 8',         'ul. Witolda 8, Rzeszów',                 50.02980, 22.03710, 'almost',  81,  4.20, 1, '06:00-22:00', 'android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_biedronka'),
    (31, '#31', 'Kaucjomat #31 • Lidl Tarnobrzeg',      'Lidl, ul. Sikorskiego 6a',         'ul. Gen. W. Sikorskiego 6a, Tarnobrzeg', 50.57142, 21.67965, 'working', 26,  4.80, 2, '06:00-22:00', 'android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_lidl'),
    (32, '#32', 'Kaucjomat #32 • Biedronka Tarnobrzeg', 'Biedronka, ul. Sikorskiego 2b',    'ul. Gen. W. Sikorskiego 2b, Tarnobrzeg', 50.56625, 21.67397, 'working', 39,  4.60, 1, '06:00-22:00', 'android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_biedronka'),
    (33, '#33', 'Kaucjomat #33 • Kaufland Tarnobrzeg',  'Kaufland, ul. Sienkiewicza 48',    'ul. Henryka Sienkiewicza 48, Tarnobrzeg',50.57057, 21.68649, 'working', 14,  4.90, 3, '06:00-22:00', 'android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_kaufland')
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
