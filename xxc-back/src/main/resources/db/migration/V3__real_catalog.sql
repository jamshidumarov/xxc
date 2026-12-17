-- Katalogni ustalarning haqiqiy ishlariga moslash.
-- Manba: Xasanboy Umarovning "Moziydan sado" ko'rgazmasi katalogi (Namangan, 2024) va ustaxona suratlari.
--
-- Uch xil bazada ham bir marta va xavfsiz ishlaydi:
--   1) bo'sh baza            → to'liq katalog qo'shiladi;
--   2) picsum'li eski demo   → demo yozuvlar yashiriladi (is_active=false, o'chirilmaydi), katalog qo'shiladi;
--   3) /resources'li seed    → yozuvlar joyida tuzatiladi: id, narx, mavjudlik va admin yuklagan rasmlar saqlanadi.
-- Admin qo'shgan yozuvlarga tegilmaydi.

-- ─── 1. Tasodifiy rasmlar va soxta sertifikatlar ────────────────────────────

CREATE TEMP TABLE seed_mode ON COMMIT DROP AS
SELECT (NOT EXISTS (SELECT 1 FROM products)
        OR EXISTS (SELECT 1 FROM product_images WHERE url LIKE 'https://picsum.photos/%'))  AS full_products,
       (NOT EXISTS (SELECT 1 FROM portfolio_items)
        OR EXISTS (SELECT 1 FROM portfolio_images WHERE url LIKE 'https://picsum.photos/%')) AS full_portfolio;

UPDATE products p SET is_active = FALSE
 WHERE EXISTS     (SELECT 1 FROM product_images i WHERE i.product_id = p.id AND i.url LIKE 'https://picsum.photos/%')
   AND NOT EXISTS (SELECT 1 FROM product_images i WHERE i.product_id = p.id AND i.url NOT LIKE 'https://picsum.photos/%');
UPDATE portfolio_items p SET is_active = FALSE
 WHERE EXISTS     (SELECT 1 FROM portfolio_images i WHERE i.portfolio_id = p.id AND i.url LIKE 'https://picsum.photos/%')
   AND NOT EXISTS (SELECT 1 FROM portfolio_images i WHERE i.portfolio_id = p.id AND i.url NOT LIKE 'https://picsum.photos/%');

-- Admin haqiqiy rasm qo'shgan yozuvlardan faqat tasodifiy rasmning o'zi olib tashlanadi
DELETE FROM product_images i   USING products p        WHERE p.id = i.product_id   AND p.is_active AND i.url LIKE 'https://picsum.photos/%';
DELETE FROM portfolio_images i USING portfolio_items p WHERE p.id = i.portfolio_id AND p.is_active AND i.url LIKE 'https://picsum.photos/%';

UPDATE certificates SET is_active = FALSE
 WHERE image_url LIKE 'https://picsum.photos/%'
    OR title_uz IN ('Hunarmandchilik sohasida 10 yillik faoliyat',
                    '500 dan ortiq bajarilgan buyurtmalar',
                    'Xalqaro ko''rgazmada ishtirok');

-- ─── 2. Mahsulotlar ─────────────────────────────────────────────────────────

CREATE TEMP TABLE new_products (
    ord INT, legacy TEXT, category TEXT, price INT, availability TEXT, custom BOOLEAN,
    dimensions TEXT, weight TEXT, material TEXT, images TEXT[],
    name_uz TEXT, name_ru TEXT, name_en TEXT, desc_uz TEXT, desc_ru TEXT, desc_en TEXT
) ON COMMIT DROP;

INSERT INTO new_products VALUES
(1, 'Geometrik naqshli keramika panel', 'KERAMIKA', 450000, 'AVAILABLE', FALSE, '40×60 sm', NULL, 'Shamot loy, rangli sir',
 '{tile-geometric}',
 'Geometrik koshin panno', 'Панно из геометрических изразцов', 'Geometric tile panel',
 $$Temuriylar davri obidalaridagi girih naqshi asosida. Bo'rtma usulda ishlangan, lojuvard, feruza va yashil sir bilan qoplangan.$$,
 $$По мотивам гириха памятников эпохи Темуридов. Рельефная работа, лазурная, бирюзовая и зелёная глазурь.$$,
 $$After the girih patterns of Timurid monuments. Worked in relief and finished in lapis, turquoise and green glaze.$$),
(2, 'Masjid kupoli naqshli likopcha', 'KULOLCHILIK', 145000, 'AVAILABLE', FALSE, '40×8 sm', NULL, 'Shamot loy, feruza sir',
 '{plate-mosque-blue}',
 '“Mulla Bozor Oxund” relyefli lagan', 'Рельефный ляган «Мулла Бозор Охунд»', '“Mulla Bozor Okhund” relief platter',
 $$Namangandagi Mulla Bozor Oxund maqbarasi tasvirlangan devor lagani. Tasvir bo'rtma usulda, hoshiyasi feruza sirda.$$,
 $$Настенный ляган с мавзолеем Мулла Бозор Охунд в Намангане. Рельефное изображение, бирюзовый борт.$$,
 $$A wall platter showing the Mulla Bozor Okhund mausoleum in Namangan, in relief with a turquoise rim.$$),
(3, 'Tarixiy bino naqshli likopcha', 'KULOLCHILIK', 135000, 'AVAILABLE', FALSE, NULL, NULL, 'Shamot loy, feruza sir',
 '{plate-building}',
 '“Ota Valixon To''ra masjidi” relyefli lagan', 'Рельефный ляган «Мечеть Ота Валихон Тура»', '“Ota Valikhon Tura mosque” relief platter',
 $$Namangandagi Ota Valixon To'ra (Gumbaz) masjidi tasvirlangan devor lagani, bo'rtma usulda.$$,
 $$Настенный ляган с мечетью Ота Валихон Тура (Гумбаз) в Намангане, рельеф.$$,
 $$A wall platter showing the Ota Valikhon Tura (Gumbaz) mosque in Namangan, in relief.$$),
(4, 'Tovus figurasi (ko''k-yashil)', 'SUVENIR', 125000, 'AVAILABLE', FALSE, '20×15 sm', '500 g', 'Sopol, rangli sir',
 '{peacock-2,peacock-1}',
 'Tovus haykalchasi', 'Фигурка «Павлин»', 'Peacock figurine',
 $$Bo'yni lojuvard, qanoti zarg'aldoq, dumi yashil sir bilan qoplangan sopol haykalcha.$$,
 $$Керамическая фигурка: лазурная шея, золотисто-охристое крыло и зелёный хвост под глазурью.$$,
 $$A glazed ceramic figurine with a lapis neck, ochre wing and green tail.$$),
(5, '«Allah» kaligrafia panel', 'KERAMIKA', 550000, 'AVAILABLE', FALSE, '50×50 sm', NULL, 'Sopol koshin, rangli sir',
 '{tile-allah,allah-tile}',
 '“Alloh” xattotlik pannosi', 'Каллиграфическое панно «Аллах»', '“Allah” calligraphy panel',
 $$Lojuvard fonda oq xat, atrofida gulli islimiy naqsh. Kvadrat koshinlardan yig'iladi.$$,
 $$Белая каллиграфия на лазурном фоне в обрамлении растительного орнамента. Собирается из квадратных изразцов.$$,
 $$White calligraphy on a lapis ground, framed by floral ornament. Assembled from square tiles.$$),
(6, 'Dekorativ likopcha (hayvon naqshli)', 'KULOLCHILIK', 85000, 'AVAILABLE', FALSE, '42×6 sm', NULL, 'Qizil loy, rangli sir',
 '{plate-animals}',
 '“Moziydan sado” lagani', 'Ляган «Отзвук прошлого»', '“A Sound from the Past” platter',
 $$Yetti doirada hayvon, qush va o'simlik naqshlari. 2024-yilgi shaxsiy ko'rgazma shu ish nomi bilan atalgan.$$,
 $$Животные, птицы и растительные узоры в семи кругах. По этой работе названа персональная выставка 2024 года.$$,
 $$Animals, birds and plants in seven medallions. The 2024 solo exhibition took its name from this piece.$$),
(7, 'Abstrakt keramika haykal', 'SUVENIR', 280000, 'AVAILABLE', FALSE, '40×10 sm', NULL, 'Qizil loy, rangli sir',
 '{sculpture-abstract}',
 '“Sayyoralar tutashuvi” kompozitsiyasi', 'Композиция «Соединение планет»', '“Connection of the Planets” composition',
 $$Yarim oy shaklidagi uch bo'lak bir-biriga tutashgan. Yashil, ko'k va to'q sariq sir.$$,
 $$Три сомкнутых полумесяца. Зелёная, синяя и оранжевая глазурь.$$,
 $$Three interlocking crescents in green, blue and orange glaze.$$),
(8, 'Choy servizi (shaxmat naqshi)', 'KULOLCHILIK', 380000, 'AVAILABLE', FALSE, NULL, NULL, 'Sopol',
 '{tea-set}',
 'Choy servizi, shaxmat naqshli', 'Чайный сервиз с шахматным мотивом', 'Tea set with chess motif',
 $$Choynak, piyolalar va qandon. Qopqoq va sirtida shaxmat donalari tasviri.$$,
 $$Чайник, чашки и сахарница. На крышках и стенках — шахматные фигуры.$$,
 $$Teapot, cups and sugar bowl, with chess pieces on the lids and sides.$$),
(9, 'Shift medal''oni', 'LEPKA', 680000, 'AVAILABLE', FALSE, NULL, NULL, 'Gips',
 '{ceiling-medallion,ceiling-install}',
 'Shift rozetkasi', 'Потолочная розетка', 'Ceiling rosette',
 $$Qandil atrofi uchun gips lepka: ichma-ich uch halqa va chetida islimiy naqsh. Boshqa diametrda ham yasaladi.$$,
 $$Гипсовая лепнина вокруг люстры: три вложенных кольца и растительный узор по краю. Делаем и в других диаметрах.$$,
 $$Plaster stucco for around a chandelier: three nested rings with a floral edge. Other diameters made to order.$$),
(10, 'Masjid shaklidagi haykal', 'SUVENIR', 195000, 'AVAILABLE', FALSE, '40×35 sm', NULL, 'Qizil loy, terrakota',
 '{mosque-sculpture}',
 '“Tojmahal” kompozitsiyasi', 'Композиция «Тадж-Махал»', '“Taj Mahal” composition',
 $$Qizil loydan terrakota usulida ishlangan, sirlanmagan me'moriy kompozitsiya.$$,
 $$Архитектурная композиция из красной глины, терракота без глазури.$$,
 $$An architectural composition in unglazed red-clay terracotta.$$),
(11, 'Qush naqshli likopcha', 'KULOLCHILIK', 75000, 'AVAILABLE', FALSE, NULL, NULL, 'Sopol, rangli sir',
 '{plate-bird}',
 'Qush tasvirli lagan', 'Ляган с птицей', 'Bird platter',
 $$Och fonda yashil va qizil bo'yoqda qo'lda chizilgan qush.$$,
 $$Птица, написанная от руки зелёным и красным по светлому фону.$$,
 $$A bird painted by hand in green and red on a pale ground.$$),
(12, 'Pingvin ko''rinishdagi kolba', 'SUVENIR', 85000, 'AVAILABLE', FALSE, '18 sm', '350 g', 'Sopol, rangli sir',
 '{penguin-flask}',
 'Pingvin shaklidagi ko''zacha', 'Сосуд «Пингвин»', 'Penguin flask',
 $$Bolasini bag'riga olgan pingvin shaklidagi sirlangan idish.$$,
 $$Глазурованный сосуд в виде пингвина с птенцом.$$,
 $$A glazed flask shaped like a penguin with its chick.$$),
(13, 'Buyurtma kaligrafia panel', 'BUYURTMA', NULL, 'ORDER', TRUE, NULL, NULL, 'Koshin, rangli sir',
 '{calligraphy-panel}',
 'Xattotlik pannosi, buyurtmaga', 'Каллиграфическое панно на заказ', 'Calligraphy panel, made to order',
 $$Siz tanlagan matn va o'lchamda. Eshik, mehrob yoki devor uchun hoshiyasi bilan ishlanadi.$$,
 $$С вашим текстом и в нужном размере. Для двери, михраба или стены, вместе с каймой.$$,
 $$With your text, in the size you need. For a door, mihrab or wall, complete with its border.$$),
(14, 'Buyurtma asosida idish', 'BUYURTMA', NULL, 'ORDER', TRUE, NULL, NULL, 'Sopol, rangli sir',
 '{plate-tarixga-nazar}',
 'Idish va laganlar, buyurtmaga', 'Посуда и ляганы на заказ', 'Dishes and platters, made to order',
 $$Siz tanlagan rang va naqshda lagan, kosa yoki to'liq to'plam.$$,
 $$Ляган, коса или полный набор в выбранных вами цветах и узоре.$$,
 $$A platter, a bowl or a full set in the colours and pattern you choose.$$);

-- Bitta tovusning ikkinchi nusxasi: rasmlari 4-mahsulotga birlashtirildi
UPDATE products SET is_active = FALSE WHERE name_uz = 'Tovus figurasi (toza fon)';

UPDATE products p
   SET name_uz = n.name_uz, name_ru = n.name_ru, name_en = n.name_en,
       description_uz = n.desc_uz, description_ru = n.desc_ru, description_en = n.desc_en,
       category = n.category, dimensions = n.dimensions, weight = n.weight, material = n.material,
       created_at = now() - n.ord * INTERVAL '1 minute', updated_at = now()
  FROM new_products n WHERE p.name_uz = n.legacy;

INSERT INTO products (id, name_uz, name_ru, name_en, description_uz, description_ru, description_en, category, price, currency,
                      availability, is_custom_order, dimensions, weight, material, is_active, created_at, updated_at)
SELECT gen_random_uuid(), n.name_uz, n.name_ru, n.name_en, n.desc_uz, n.desc_ru, n.desc_en, n.category, n.price, 'UZS',
       n.availability, n.custom, n.dimensions, n.weight, n.material, TRUE, now() - n.ord * INTERVAL '1 minute', now()
  FROM new_products n, seed_mode m
 WHERE m.full_products AND NOT EXISTS (SELECT 1 FROM products p WHERE p.name_uz = n.name_uz);

DELETE FROM product_images i USING products p, new_products n
 WHERE i.product_id = p.id AND p.name_uz = n.name_uz AND i.url LIKE '/resources/%';

INSERT INTO product_images (id, product_id, url, is_primary, sort_order, created_at)
SELECT gen_random_uuid(), p.id, '/resources/' || img.name || '.jpg',
       img.pos = 1 AND NOT EXISTS (SELECT 1 FROM product_images x WHERE x.product_id = p.id AND x.is_primary),
       COALESCE((SELECT max(x.sort_order) + 1 FROM product_images x WHERE x.product_id = p.id), 0) + img.pos - 1, now()
  FROM new_products n JOIN products p ON p.name_uz = n.name_uz
 CROSS JOIN LATERAL unnest(n.images) WITH ORDINALITY AS img(name, pos);

-- ─── 3. Portfolio ───────────────────────────────────────────────────────────

CREATE TEMP TABLE new_works (
    ord INT, legacy TEXT, category TEXT, year INT, featured BOOLEAN, images TEXT[],
    title_uz TEXT, title_ru TEXT, title_en TEXT, desc_uz TEXT, desc_ru TEXT, desc_en TEXT
) ON COMMIT DROP;

INSERT INTO new_works VALUES
(1, 'Masjid ichki interyeri bezatish', 'KERAMIKA', 2016, TRUE, '{mosque-corridor-1,mosque-interior-1,mosque-arch,mosque-corridor-2}',
 'Dombirobod masjidi ichki bezagi, Toshkent', 'Внутреннее убранство мечети Домбиробод, Ташкент', 'Interior of the Dombirobod mosque, Tashkent',
 $$Eshik va deraza ravoqlari, devor izoralari uchun koshin. Shamot loydan bo'rtma usulda, rangli sir bilan ishlangan.$$,
 $$Изразцы для дверных и оконных арок и нижнего пояса стен. Шамот, рельеф, цветная глазурь.$$,
 $$Tiles for the door and window arches and the wall dado. Relief fireclay with coloured glazes.$$),
(2, 'Zamin mozaika medal''oni', 'KERAMIKA', NULL, TRUE, '{ceiling-tile-dome,floor-medallion}',
 'Shift uchun bezakli kompozitsiya', 'Декоративная композиция для потолка', 'Ornamental ceiling composition',
 $$Diametri 200 sm. Avval yerda to'liq yig'ilib, keyin shiftga o'rnatilgan. Shamot loy, bo'rtma usul, rangli sir.$$,
 $$Диаметр 200 см. Сначала полностью собрана на полу, затем смонтирована на потолке. Шамот, рельеф, цветная глазурь.$$,
 $$200 cm across. Laid out in full on the floor, then installed on the ceiling. Relief fireclay with coloured glazes.$$),
(3, 'Bayram likopchalar kolleksiyasi', 'KULOLCHILIK', NULL, TRUE, '{plate-mosque-blue,plate-building,plate-mosque-dome}',
 'Namangan obidalari, relyefli laganlar', 'Памятники Намангана, рельефные ляганы', 'Monuments of Namangan, relief platters',
 $$Mulla Bozor Oxund maqbarasi va Ota Valixon To'ra masjidi tasvirlangan devor laganlari. Shamot loy, bo'rtma tasvir, feruza hoshiya.$$,
 $$Настенные ляганы с мавзолеем Мулла Бозор Охунд и мечетью Ота Валихон Тура. Шамот, рельеф, бирюзовый борт.$$,
 $$Wall platters showing the Mulla Bozor Okhund mausoleum and the Ota Valikhon Tura mosque. Fireclay relief with a turquoise rim.$$),
(4, 'Faruq masjidi bezatish loyihasi', 'KERAMIKA', NULL, TRUE, '{mosque-exterior}',
 '“Foruq” jome masjidi, Namangan', 'Соборная мечеть «Форук», Наманган', '“Foruq” Friday mosque, Namangan',
 $$Peshtoq, deraza tepasi va minoralardagi koshin bezaklar.$$,
 $$Изразцовый декор портала, оконных проёмов и минаретов.$$,
 $$Tile ornament on the portal, above the windows and on the minarets.$$),
(5, 'Geometrik naqshli panjara plitkalari', 'KERAMIKA', NULL, TRUE, '{tile-geometric,panel-geometric}',
 'Geometrik koshinlar', 'Геометрические изразцы', 'Geometric tiles',
 $$Temuriylar davri obidalaridagi girih asosida ishlangan murakkab kompozitsiyalar. Yirik pannoning o'lchami 300×120 sm.$$,
 $$Сложные композиции по мотивам гириха памятников эпохи Темуридов. Размер большого панно 300×120 см.$$,
 $$Complex compositions after the girih of Timurid monuments. The large panel measures 300×120 cm.$$),
(6, NULL, 'KERAMIKA', NULL, TRUE, '{panel-islimi,tile-floral}',
 'Islimiy naqshli pannolar', 'Панно с растительным орнаментом', 'Floral panels',
 $$Ravoq ichida o'sib chiqqan novda va gullar. Qumli loy va rangli sir, 300×120 sm.$$,
 $$Побеги и цветы, вырастающие внутри арки. Песчаная глина и цветная глазурь, 300×120 см.$$,
 $$Stems and blossoms growing inside an arch. Sandy clay and coloured glaze, 300×120 cm.$$),
(7, 'Kaligrafia plitka panellar seriyasi', 'KERAMIKA', NULL, TRUE, '{allah-tile,calligraphy-panel,allah-tile-wip}',
 'Xattotlik pannolari', 'Каллиграфические панно', 'Calligraphy panels',
 $$Lojuvard fonda oq xat, atrofida hoshiya. Suratlarda tayyor panno va ustaxonadagi yig'ish jarayoni.$$,
 $$Белая каллиграфия на лазурном фоне с каймой. На фото готовое панно и сборка в мастерской.$$,
 $$White calligraphy on lapis with a border. The photos show a finished panel and one being assembled in the workshop.$$),
(8, 'Shift medal''oni o''rnatish loyihasi', 'LEPKA', 2020, TRUE, '{ceiling-medallion,ceiling-install}',
 'Shift rozetkasi va yoritilgan halqa', 'Потолочная розетка и кольцо с подсветкой', 'Ceiling rosette and lit ring',
 $$Gipsdan quyilgan rozetka va uni joyiga o'rnatish jarayoni.$$,
 $$Розетка, отлитая из гипса, и её монтаж на месте.$$,
 $$A rosette cast in plaster, and its installation on site.$$),
(9, 'Abstrakt keramika haykali ko''rgazmasi', 'SUVENIR', NULL, TRUE, '{mosque-sculpture,sculpture-abstract,sculpture-majnun-2,sculpture-majnun-1}',
 'Mualliflik kompozitsiyalari', 'Авторские композиции', 'Original compositions',
 $$“Tojmahal” (terrakota, 40×35 sm), “Sayyoralar tutashuvi” (rangli sir, 40×10 sm) va “Majnun” (shamot, 155×50 sm).$$,
 $$«Тадж-Махал» (терракота, 40×35 см), «Соединение планет» (цветная глазурь, 40×10 см) и «Маджнун» (шамот, 155×50 см).$$,
 $$“Taj Mahal” (terracotta, 40×35 cm), “Connection of the Planets” (coloured glaze, 40×10 cm) and “Majnun” (fireclay, 155×50 cm).$$),
(10, NULL, 'KULOLCHILIK', NULL, TRUE, '{plate-ninth-century,plate-tarixga-nazar,plate-animals}',
 'Qadimiy laganlar izidan', 'По следам древних ляганов', 'After ancient platters',
 $$IX–X asrga oid lagan O'zbekiston san'at tarixi muzeyidagi bo'lak asosida qayta tiklangan. Qizil loy, rangli angob, 25×25 sm.$$,
 $$Ляган IX–X веков воссоздан по фрагменту из Музея истории искусств Узбекистана. Красная глина, цветной ангоб, 25×25 см.$$,
 $$A 9th–10th-century platter recreated from a fragment in the Museum of Art History of Uzbekistan. Red clay, coloured slip, 25×25 cm.$$);

UPDATE portfolio_items p
   SET title_uz = n.title_uz, title_ru = n.title_ru, title_en = n.title_en,
       description_uz = n.desc_uz, description_ru = n.desc_ru, description_en = n.desc_en,
       category = n.category, year = n.year, is_featured = n.featured,
       created_at = now() - n.ord * INTERVAL '1 minute', updated_at = now()
  FROM new_works n WHERE p.title_uz = n.legacy;

INSERT INTO portfolio_items (id, title_uz, title_ru, title_en, category, description_uz, description_ru, description_en,
                             year, is_featured, is_active, created_at, updated_at)
SELECT gen_random_uuid(), n.title_uz, n.title_ru, n.title_en, n.category, n.desc_uz, n.desc_ru, n.desc_en,
       n.year, n.featured, TRUE, now() - n.ord * INTERVAL '1 minute', now()
  FROM new_works n, seed_mode m
 WHERE (m.full_portfolio
        OR (n.legacy IS NULL AND EXISTS (SELECT 1 FROM portfolio_items p JOIN new_works x ON x.title_uz = p.title_uz)))
   AND NOT EXISTS (SELECT 1 FROM portfolio_items p WHERE p.title_uz = n.title_uz);

DELETE FROM portfolio_images i USING portfolio_items p, new_works n
 WHERE i.portfolio_id = p.id AND p.title_uz = n.title_uz AND i.url LIKE '/resources/%';

INSERT INTO portfolio_images (id, portfolio_id, url, is_primary, sort_order)
SELECT gen_random_uuid(), p.id, '/resources/' || img.name || '.jpg',
       img.pos = 1 AND NOT EXISTS (SELECT 1 FROM portfolio_images x WHERE x.portfolio_id = p.id AND x.is_primary),
       COALESCE((SELECT max(x.sort_order) + 1 FROM portfolio_images x WHERE x.portfolio_id = p.id), 0) + img.pos - 1
  FROM new_works n JOIN portfolio_items p ON p.title_uz = n.title_uz
 CROSS JOIN LATERAL unnest(n.images) WITH ORDINALITY AS img(name, pos);

-- ─── 4. Yutuqlar (katalogdagi ro'yxat) ──────────────────────────────────────

INSERT INTO certificates (id, title_uz, title_ru, title_en, year, issued_by, type, is_active, sort_order, created_at)
SELECT gen_random_uuid(), v.uz, v.ru, v.en, v.year, v.issued_by, v.type, TRUE, v.ord, now()
  FROM (VALUES
    (1, 2024, 'ACHIEVEMENT', NULL,
     $$“Moziydan sado” shaxsiy ko'rgazmasi, Namangan$$,
     $$Персональная выставка «Moziydan sado», Наманган$$,
     $$Solo exhibition “Moziydan sado”, Namangan$$),
    (2, 2023, 'ACHIEVEMENT', NULL,
     $$Rishtondagi xalqaro kulollar forumi ishtirokchisi$$,
     $$Участник международного форума гончаров в Риштане$$,
     $$Participant, international potters’ forum in Rishton$$),
    (3, 2021, 'AWARD', NULL,
     $$“Vatan taraqqiyotiga mening hissam” tanlovi, Namangan viloyati bosqichi: 1-o'rin$$,
     $$Конкурс «Мой вклад в развитие Родины», Наманганский областной этап: 1-е место$$,
     $$“My Contribution to the Homeland” competition, Namangan regional stage: 1st place$$),
    (4, 2021, 'ACHIEVEMENT', NULL,
     $$“Kulollar sayli” xayriya auksioni ishtirokchisi$$,
     $$Участник благотворительного аукциона «Kulollar sayli»$$,
     $$Participant, “Kulollar sayli” charity pottery auction$$),
    (5, 2020, 'AWARD', NULL,
     $$“Youngcrafters” tanlovi, respublika bosqichi: “Eng mohir kulol” yo'nalishi g'olibi$$,
     $$Конкурс «Youngcrafters», республиканский этап: победитель в номинации «Самый искусный гончар»$$,
     $$“Youngcrafters” competition, national stage: winner, “Most Skilled Potter”$$),
    (6, 2020, 'ACHIEVEMENT', NULL,
     $$O'zbekiston xalq amaliy san'ati ustalarining “Milliy” katalogiga kiritilgan$$,
     $$Включён в каталог мастеров народного прикладного искусства Узбекистана «Milliy»$$,
     $$Listed in “Milliy”, the catalogue of Uzbekistan’s folk applied-art masters$$),
    (7, 2019, 'ACHIEVEMENT', NULL,
     $$Xalqaro hunarmandlar festivali ishtirokchisi, Qo'qon$$,
     $$Участник Международного фестиваля ремесленников, Коканд$$,
     $$Participant, International Festival of Craftspeople, Kokand$$),
    (8, 2018, 'AWARD', NULL,
     $$“Tashabbus” ko'rik-tanlovi g'olibi, Yangiqo'rg'on tumani$$,
     $$Победитель конкурса «Ташаббус», Янгикурганский район$$,
     $$Winner, “Tashabbus” contest, Yangikurgan district$$),
    (9, 2018, 'ACHIEVEMENT', NULL,
     $$Namangan viloyati Hunarmandlar uyushmasi a'zosi$$,
     $$Член Союза ремесленников Наманганской области$$,
     $$Member, Craftsmen’s Association of Namangan region$$),
    (10, 2016, 'ACHIEVEMENT', NULL,
     $$O'zbekiston Badiiy ijodkorlar uyushmasi a'zosi$$,
     $$Член Творческого союза художников Узбекистана$$,
     $$Member, Creative Union of Artists of Uzbekistan$$),
    (11, 2014, 'ACHIEVEMENT', NULL,
     $$“Go'zallik va olam” shaxsiy ko'rgazmasi, Kamoliddin Behzod muzeyi, Toshkent$$,
     $$Персональная выставка «Красота и мир», музей Камолиддина Бехзода, Ташкент$$,
     $$Solo exhibition “Beauty and the World”, Kamoliddin Behzod Museum, Tashkent$$),
    (12, 2013, 'AWARD', NULL,
     $$“Hindiston–O'zbekiston yosh rassomlari nigohida” tanlovi: 1-o'rin$$,
     $$Конкурс «Индия–Узбекистан глазами молодых художников»: 1-е место$$,
     $$“India–Uzbekistan through the Eyes of Young Artists” competition: 1st place$$),
    (13, 2013, 'CERTIFICATE', $$O'zbekiston Badiiy akademiyasi$$,
     $$San'at sohasidagi samarali faoliyati uchun diplom$$,
     $$Диплом за плодотворную деятельность в области искусства$$,
     $$Diploma for productive work in the arts$$),
    (14, 2012, 'CERTIFICATE', $$O'zbekiston Badiiy akademiyasi Ijodkorlar uyushmasi$$,
     $$“Tasviriy san'at +5” san'at haftaligi diplomi$$,
     $$Диплом недели искусства «Tasviriy san'at +5»$$,
     $$Diploma, “Tasviriy san'at +5” art week$$)
  ) AS v(ord, year, type, issued_by, uz, ru, en)
 WHERE NOT EXISTS (SELECT 1 FROM certificates WHERE is_active);
