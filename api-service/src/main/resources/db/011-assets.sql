--liquibase formatted sql
--changeset Niranjan:assets-2 context:postgres
CREATE INDEX IF NOT EXISTS assets_product_id_gin_index ON ASSETS
    USING gin (lower(regexp_replace(PRODUCT_ID, '[^a-z|^A-Z|^0-9|^\s]', '', 'g')) public.gin_trgm_ops);
--changeset Niranjan:assets-3 context:postgres
CREATE INDEX IF NOT EXISTS assets_serial_nbr_gin_index ON ASSETS
    USING gin (lower(regexp_replace(SERIAL_NBR, '[^a-z|^A-Z|^0-9|^\s]', '', 'g')) public.gin_trgm_ops);
--changeset Niranjan:assets-4 context:postgres
CREATE INDEX IF NOT EXISTS assets_item_instance_gin_index ON ASSETS
    USING gin (lower(regexp_replace(ITEM_INSTANCE, '[^a-z|^A-Z|^0-9|^\s]', '', 'g')) public.gin_trgm_ops);
