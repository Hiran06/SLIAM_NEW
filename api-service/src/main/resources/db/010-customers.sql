--liquibase formatted sql
--changeset Niranjan:customers-2 context:postgres
CREATE EXTENSION IF NOT EXISTS pg_trgm WITH SCHEMA public;
--changeset Niranjan:customers-3 context:postgres
CREATE INDEX IF NOT EXISTS customer_name_gin_index ON CUSTOMERS
    USING gin (lower(regexp_replace(CUSTOMER_NAME, '[^a-z|^A-Z|^0-9|^\s]', '', 'g')) public.gin_trgm_ops);
