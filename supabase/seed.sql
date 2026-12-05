-- Dane startowe kaucjomatów w województwie podkarpackim (50 punktów, 23 miasta)

insert into public.machines (id, code, name, store_name, address, latitude, longitude, status, fill_pct, rating_avg, rating_count, opening_hours, photo_url)
values
    (4,  '#04', 'Kaucjomat #04 • Biedronka',             'Biedronka, ul. Rejtana 25',         'ul. Rejtana 25, Rzeszów',                          50.03080, 22.01650, 'working', 32,  4.80, 2, '06:00-22:00', null),
    (11, '#11', 'Kaucjomat #11 • Lidl',                  'Lidl, al. Piłsudskiego 12',         'al. Piłsudskiego 12, Rzeszów',                     50.04420, 22.00180, 'almost',  86,  4.30, 1, '06:00-22:00', null),
    (7,  '#07', 'Kaucjomat #07 • Galeria',               'Galeria Rzeszów, al. Cieplińskiego','al. Cieplińskiego 14, Rzeszów',                    50.04190, 21.99510, 'fault',   100, 3.60, 1, '09:00-21:00', null),
    (19, '#19', 'Kaucjomat #19 • Kaufland',              'Kaufland, ul. Okulickiego 8',       'ul. Okulickiego 8, Rzeszów',                       50.05210, 21.97890, 'working', 18,  4.90, 1, '06:00-23:00', null),
    (21, '#21', 'Kaucjomat #21 • Kaufland',              'Kaufland, al. Rejtana 40',          'al. Tadeusza Rejtana 40, Rzeszów',                 50.02010, 22.01580, 'working', 24,  4.70, 3, '06:00-22:00', null),
    (22, '#22', 'Kaucjomat #22 • Kaufland',              'Kaufland, al. Okulickiego 14A',     'al. Gen. L. Okulickiego 14A, Rzeszów',             50.04980, 21.98920, 'working', 41,  4.60, 2, '06:00-22:00', null),
    (23, '#23', 'Kaucjomat #23 • Auchan',                'Auchan, al. Okulickiego 20',        'al. Gen. L. Okulickiego 20, Rzeszów',              50.05495, 21.99115, 'working', 29,  4.80, 4, '07:00-22:00', null),
    (24, '#24', 'Kaucjomat #24 • Auchan',                'Auchan, ul. Paderewskiego 35',      'ul. Ignacego Paderewskiego 35, Rzeszów',           50.02763, 22.03506, 'almost',  82,  4.50, 2, '07:00-22:00', null),
    (25, '#25', 'Kaucjomat #25 • Lidl',                  'Lidl, ul. Lubelska 15',             'ul. Lubelska 15, Rzeszów',                         50.05540, 22.00560, 'working', 15,  4.90, 2, '06:00-22:00', null),
    (26, '#26', 'Kaucjomat #26 • Lidl',                  'Lidl, al. Armii Krajowej 98',       'al. Armii Krajowej 98, Rzeszów',                   50.03230, 22.03240, 'working', 47,  4.60, 1, '06:00-22:00', null),
    (27, '#27', 'Kaucjomat #27 • Biedronka',             'Biedronka, ul. Przemysłowa 3',      'ul. Przemysłowa 3, Rzeszów',                       50.02438, 21.97294, 'working', 36,  4.40, 1, '06:00-22:00', null),
    (28, '#28', 'Kaucjomat #28 • Biedronka',             'Biedronka, ul. Ofiar Katynia 15',   'ul. Ofiar Katynia 15, Rzeszów',                    50.05311, 21.97778, 'working', 52,  4.50, 2, '06:00-22:00', null),
    (29, '#29', 'Kaucjomat #29 • Biedronka',             'Biedronka, ul. Strażacka 10',       'ul. Strażacka 10, Rzeszów',                        50.00156, 22.01772, 'working', 21,  4.70, 1, '06:00-22:00', null),
    (30, '#30', 'Kaucjomat #30 • Biedronka',             'Biedronka, ul. Witolda 8',          'ul. Witolda 8, Rzeszów',                           50.02980, 22.03710, 'almost',  81,  4.20, 1, '06:00-22:00', null),
    (31, '#31', 'Kaucjomat #31 • Lidl Tarnobrzeg',       'Lidl, ul. Sikorskiego 6a',          'ul. Gen. W. Sikorskiego 6a, Tarnobrzeg',           50.57142, 21.67965, 'working', 26,  4.80, 2, '06:00-22:00', null),
    (32, '#32', 'Kaucjomat #32 • Biedronka Tarnobrzeg',  'Biedronka, ul. Sikorskiego 2b',     'ul. Gen. W. Sikorskiego 2b, Tarnobrzeg',           50.56625, 21.67397, 'working', 39,  4.60, 1, '06:00-22:00', null),
    (33, '#33', 'Kaucjomat #33 • Kaufland Tarnobrzeg',   'Kaufland, ul. Sienkiewicza 48',     'ul. Henryka Sienkiewicza 48, Tarnobrzeg',          50.57057, 21.68649, 'working', 14,  4.90, 3, '06:00-22:00', null),
    (34, '#34', 'Kaucjomat #34 • Kaufland Stalowa Wola', 'Kaufland, ul. KEN 47',              'ul. Komisji Edukacji Narodowej 47, Stalowa Wola',  50.56391, 22.05263, 'working', 22,  4.80, 2, '06:00-22:00', null),
    (35, '#35', 'Kaucjomat #35 • Lidl Stalowa Wola',     'Lidl, ul. Poniatowskiego 26B',      'ul. gen. J. Poniatowskiego 26B, Stalowa Wola',     50.57072, 22.07185, 'working', 35,  4.70, 1, '06:00-22:00', null),
    (36, '#36', 'Kaucjomat #36 • Biedronka Stalowa Wola','Biedronka, al. Jana Pawła II 13',   'Al. Jana Pawła II 13, Stalowa Wola',               50.57015, 22.06543, 'working', 48,  4.50, 1, '06:00-22:00', null),
    (37, '#37', 'Kaucjomat #37 • Biedronka Stalowa Wola','Biedronka, ul. Okulickiego 2',      'ul. Okulickiego 2, Stalowa Wola',                  50.56870, 22.05903, 'working', 19,  4.60, 1, '06:00-22:00', null),
    (38, '#38', 'Kaucjomat #38 • Lidl Mielec',           'Lidl, ul. Moniuszki 14',            'ul. Stanisława Moniuszki 14, Mielec',              50.28421, 21.43852, 'working', 28,  4.80, 2, '06:00-22:00', null),
    (39, '#39', 'Kaucjomat #39 • Biedronka Mielec',      'Biedronka, ul. Jagiellończyka 29',  'ul. Kazimierza Jagiellończyka 29, Mielec',         50.29950, 21.42976, 'working', 44,  4.60, 1, '06:00-22:00', null),
    (40, '#40', 'Kaucjomat #40 • Aldi Mielec',           'Aldi, ul. Drzewieckiego 42',        'ul. Stefana Drzewieckiego 42, Mielec',             50.29720, 21.42769, 'working', 16,  4.70, 1, '06:00-22:00', null),
    (41, '#41', 'Kaucjomat #41 • Biedronka Mielec',      'Biedronka, al. Niepodległości 13',  'al. Niepodległości 13, Mielec',                    50.29299, 21.43430, 'almost',  83,  4.30, 1, '06:00-22:00', null),
    (42, '#42', 'Kaucjomat #42 • Kaufland Dębica',       'Kaufland, ul. Rzeszowska 115',      'ul. Rzeszowska 115, Dębica',                       50.05318, 21.41909, 'working', 31,  4.80, 2, '06:00-22:00', null),
    (43, '#43', 'Kaucjomat #43 • Lidl Dębica',           'Lidl, ul. Głowackiego 19A',         'ul. Głowackiego 19A, Dębica',                      50.05244, 21.41165, 'working', 25,  4.70, 1, '06:00-22:00', null),
    (44, '#44', 'Kaucjomat #44 • Kaufland Krosno',       'Kaufland, ul. Niepodległości 6A',   'ul. Niepodległości 6A, Krosno',                    49.68758, 21.76767, 'working', 33,  4.90, 2, '06:00-22:00', null),
    (45, '#45', 'Kaucjomat #45 • Lidl Krosno',           'Lidl, ul. Lwowska 49',              'ul. Lwowska 49, Krosno',                           49.68048, 21.77342, 'working', 42,  4.60, 1, '06:00-22:00', null),
    (46, '#46', 'Kaucjomat #46 • Lidl Krosno',           'Lidl, ul. Lniarska 4',              'ul. Lniarska 4, Krosno',                           49.68048, 21.77342, 'working', 17,  4.70, 1, '06:00-22:00', null),
    (47, '#47', 'Kaucjomat #47 • Carrefour Krosno',      'Carrefour, ul. Lewakowskiego 5',    'ul. Lewakowskiego 5, Krosno',                      49.69613, 21.75361, 'working', 20,  4.50, 1, '07:00-21:00', null),
    (48, '#48', 'Kaucjomat #48 • Kaufland Przemyśl',     'Kaufland, ul. Brudzewskiego 1',     'ul. Wojciecha Brudzewskiego 1, Przemyśl',          49.79042, 22.78296, 'working', 29,  4.80, 2, '06:00-22:00', null),
    (49, '#49', 'Kaucjomat #49 • Lidl Przemyśl',         'Lidl, ul. 29 Listopada 10',         'ul. 29 Listopada 10, Przemyśl',                    49.79362, 22.77333, 'working', 37,  4.60, 1, '06:00-22:00', null),
    (50, '#50', 'Kaucjomat #50 • Lidl Przemyśl',         'Lidl, ul. Mickiewicza 46',          'ul. Adama Mickiewicza 46, Przemyśl',               49.78191, 22.79204, 'working', 15,  4.70, 1, '06:00-22:00', null),
    (51, '#51', 'Kaucjomat #51 • Kaufland Jarosław',     'Kaufland, ul. Przemysłowa 5',       'ul. Przemysłowa 5, Jarosław',                      50.00946, 22.67642, 'working', 23,  4.80, 2, '06:00-22:00', null),
    (52, '#52', 'Kaucjomat #52 • Lidl Jarosław',         'Lidl, ul. Pruchnicka 8',            'ul. Pruchnicka 8, Jarosław',                       50.00980, 22.67710, 'working', 34,  4.60, 1, '06:00-22:00', null),
    (53, '#53', 'Kaucjomat #53 • Kaufland Sanok',        'Kaufland, ul. Królowej Bony 10',    'ul. Królowej Bony 10, Sanok',                      49.56695, 22.20670, 'working', 18,  4.90, 2, '06:00-22:00', null),
    (54, '#54', 'Kaucjomat #54 • Lidl Sanok',            'Lidl, ul. Kochanowskiego 1',        'ul. Ignacego Kochanowskiego 1, Sanok',             49.55662, 22.20556, 'working', 41,  4.60, 1, '06:00-22:00', null),
    (55, '#55', 'Kaucjomat #55 • Kaufland Jasło',        'Kaufland, ul. Lwowska 24H',         'ul. Lwowska 24H, Jasło',                           49.74980, 21.49270, 'working', 27,  4.70, 1, '06:00-22:00', null),
    (56, '#56', 'Kaucjomat #56 • Lidl Jasło',            'Lidl, al. Jana Pawła II 37',        'ul. Jana Pawła II 37, Jasło',                      49.74618, 21.48241, 'working', 38,  4.50, 1, '06:00-22:00', null),
    (57, '#57', 'Kaucjomat #57 • Lidl Łańcut',           'Lidl, ul. Armii Krajowej 13',       'ul. Armii Krajowej 13, Łańcut',                    50.06520, 22.23510, 'working', 22,  4.80, 1, '06:00-22:00', null),
    (58, '#58', 'Kaucjomat #58 • Lidl Leżajsk',          'Lidl, ul. Skłodowskiej-Curie 11',   'ul. Marii Skłodowskiej-Curie 11, Leżajsk',         50.26280, 22.41850, 'working', 19,  4.70, 1, '06:00-22:00', null),
    (59, '#59', 'Kaucjomat #59 • Biedronka Przeworsk',   'Biedronka, ul. Łańcucka 7',         'ul. Łańcucka 7, Przeworsk',                        50.06032, 22.48026, 'working', 35,  4.50, 1, '06:00-22:00', null),
    (60, '#60', 'Kaucjomat #60 • Biedronka Nisko',       'Biedronka, ul. Sandomierska 13',    'ul. Sandomierska 13, Nisko',                       50.52040, 22.13786, 'working', 28,  4.60, 1, '06:00-22:00', null),
    (61, '#61', 'Kaucjomat #61 • Lidl Nisko',            'Lidl, ul. Mireckiej-Loryś 1',       'ul. Marii Mireckiej-Loryś 1, Nisko',               50.51820, 22.13950, 'working', 14,  4.80, 1, '06:00-22:00', null),
    (62, '#62', 'Kaucjomat #62 • Lidl Kolbuszowa',       'Lidl, ul. Rzeszowska 11',           'ul. Rzeszowska 11, Kolbuszowa',                    50.24057, 21.78074, 'working', 24,  4.70, 1, '06:00-22:00', null),
    (63, '#63', 'Kaucjomat #63 • Lidl Ropczyce',         'Lidl, ul. Wyszyńskiego 7',          'ul. Wyszyńskiego 7, Ropczyce',                     50.05506, 21.61071, 'working', 31,  4.60, 1, '06:00-22:00', null),
    (64, '#64', 'Kaucjomat #64 • Lidl Lubaczów',         'Lidl, ul. Unii Lubelskiej 77',      'ul. Unii Lubelskiej 77, Lubaczów',                 50.15745, 23.12259, 'working', 20,  4.70, 1, '06:00-22:00', null),
    (65, '#65', 'Kaucjomat #65 • Lidl Strzyżów',         'Lidl, ul. Łukasiewicza 35',         'ul. Łukasiewicza 35, Strzyżów',                    49.86650, 21.78210, 'working', 18,  4.80, 1, '06:00-22:00', null),
    (66, '#66', 'Kaucjomat #66 • Lidl Brzozów',          'Lidl, ul. Traugutta 26',            'ul. Romualda Traugutta 26, Brzozów',               49.69307, 22.02884, 'working', 27,  4.60, 1, '06:00-22:00', null),
    (67, '#67', 'Kaucjomat #67 • Lidl Lesko',            'Lidl, ul. Fredry 2',                'ul. Aleksandra Fredry 2, Lesko',                   49.47794, 22.32390, 'working', 12,  4.90, 1, '06:00-22:00', null),
    (68, '#68', 'Kaucjomat #68 • Lidl Ustrzyki Dolne',   'Lidl, ul. 29 Listopada 37',         'ul. 29 Listopada 37, Ustrzyki Dolne',              49.43175, 22.60060, 'working', 16,  4.70, 1, '06:00-22:00', null),
    (69, '#69', 'Kaucjomat #69 • Lidl Nowa Dęba',        'Lidl, ul. Bieszczadzka 2E',         'ul. Bieszczadzka 2E, Nowa Dęba',                   50.37567, 21.74662, 'working', 30,  4.60, 1, '06:00-22:00', null),
    (70, '#70', 'Kaucjomat #70 • Lidl Sędziszów Młp.',   'Lidl, ul. Wesoła 10',               'ul. Wesoła 10, Sędziszów Małopolski',              50.06320, 21.70510, 'working', 25,  4.70, 1, '06:00-22:00', null)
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
