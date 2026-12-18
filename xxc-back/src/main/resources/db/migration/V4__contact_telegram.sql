-- Bot orqali kelgan murojaat: admin mijozga Telegram'da to'g'ridan-to'g'ri yoza olishi uchun.
-- Ustunlar ixtiyoriy, shuning uchun oldingi versiya ham shu baza bilan ishlaydi (rollback).
ALTER TABLE contacts ADD COLUMN IF NOT EXISTS telegram_chat_id BIGINT;
ALTER TABLE contacts ADD COLUMN IF NOT EXISTS telegram_username VARCHAR(64);
