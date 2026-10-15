--liquibase formatted sql
--changeset site-search:028-site-search-gin-idx
CREATE INDEX IF NOT EXISTS sites_ncr_site_id_gin_index ON sites
    USING gin (lower(ncr_site_id) public.gin_trgm_ops);
CREATE INDEX IF NOT EXISTS sites_address_line1_gin_index ON sites
    USING gin (lower(address_line1) public.gin_trgm_ops);
CREATE INDEX IF NOT EXISTS sites_address_line2_gin_index ON sites
    USING gin (lower(address_line2) public.gin_trgm_ops);
CREATE INDEX IF NOT EXISTS sites_city_gin_index ON sites
    USING gin (lower(city) public.gin_trgm_ops);
CREATE INDEX IF NOT EXISTS sites_state_gin_index ON sites
    USING gin (lower(state) public.gin_trgm_ops);
CREATE INDEX IF NOT EXISTS sites_postal_code_gin_index ON sites
    USING gin (lower(postal_code) public.gin_trgm_ops);
