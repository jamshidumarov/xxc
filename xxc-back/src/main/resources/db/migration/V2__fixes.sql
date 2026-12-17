-- 1) Seed rasmlari "http://localhost:8080/resources/..." ga ishora qilardi — prod'da singan.
--    Nisbiy yo'lga o'tkazamiz (frontend /resources/ ni o'zi beradi).
UPDATE product_images   SET url = replace(url, 'http://localhost:8080/resources/', '/resources/')
 WHERE url LIKE 'http://localhost:8080/resources/%';
UPDATE portfolio_images SET url = replace(url, 'http://localhost:8080/resources/', '/resources/')
 WHERE url LIKE 'http://localhost:8080/resources/%';

-- 2) Bot yangi murojaatlarni telegram_notified=false bo'yicha yuboradi.
--    Eski murojaatlar uchun xabar yubormaslik uchun ularni "yuborilgan" deb belgilaymiz.
UPDATE contacts SET telegram_notified = TRUE WHERE telegram_notified = FALSE;

-- 3) Bot rasm qo'shganda created_at bo'sh qolmasligi uchun DB darajasida ham default.
ALTER TABLE product_images  ALTER COLUMN created_at SET DEFAULT now();
ALTER TABLE products        ALTER COLUMN created_at SET DEFAULT now();
ALTER TABLE products        ALTER COLUMN updated_at SET DEFAULT now();
ALTER TABLE portfolio_items ALTER COLUMN created_at SET DEFAULT now();
ALTER TABLE portfolio_items ALTER COLUMN updated_at SET DEFAULT now();

-- 4) Tez-tez ishlatiladigan so'rovlar uchun indekslar
CREATE INDEX IF NOT EXISTS idx_product_images_product     ON product_images (product_id);
CREATE INDEX IF NOT EXISTS idx_portfolio_images_portfolio ON portfolio_images (portfolio_id);
CREATE INDEX IF NOT EXISTS idx_contact_attachments_contact ON contact_attachments (contact_id);
CREATE INDEX IF NOT EXISTS idx_contacts_status_created    ON contacts (status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_contacts_not_notified      ON contacts (created_at) WHERE telegram_notified = FALSE;
