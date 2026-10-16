--liquibase formatted sql
--changeset site-search:028-site-search-norm-fn context:postgres splitStatements:false
CREATE OR REPLACE FUNCTION site_search_norm(input text)
RETURNS text
LANGUAGE sql
IMMUTABLE
PARALLEL SAFE
AS $$
    SELECT trim(regexp_replace(
        regexp_replace(lower(coalesce(input, '')), '[.''’]', '', 'g'),
        '[^[:alnum:]]+', ' ', 'g'))
$$;
--changeset site-search:028-site-search-gin-idx context:postgres
-- Drop first: IF NOT EXISTS would keep an existing index with the same name built on the old expression.
DROP INDEX IF EXISTS sites_ncr_site_id_gin_index;
DROP INDEX IF EXISTS sites_address_line1_gin_index;
DROP INDEX IF EXISTS sites_address_line2_gin_index;
DROP INDEX IF EXISTS sites_city_gin_index;
DROP INDEX IF EXISTS sites_state_gin_index;
DROP INDEX IF EXISTS sites_postal_code_gin_index;
CREATE INDEX IF NOT EXISTS sites_ncr_site_id_gin_index ON sites
    USING gin (site_search_norm(ncr_site_id) public.gin_trgm_ops);
CREATE INDEX IF NOT EXISTS sites_address_line1_gin_index ON sites
    USING gin (site_search_norm(address_line1) public.gin_trgm_ops);
CREATE INDEX IF NOT EXISTS sites_address_line2_gin_index ON sites
    USING gin (site_search_norm(address_line2) public.gin_trgm_ops);
CREATE INDEX IF NOT EXISTS sites_city_gin_index ON sites
    USING gin (site_search_norm(city) public.gin_trgm_ops);
CREATE INDEX IF NOT EXISTS sites_state_gin_index ON sites
    USING gin (site_search_norm(state) public.gin_trgm_ops);
CREATE INDEX IF NOT EXISTS sites_postal_code_gin_index ON sites
    USING gin (site_search_norm(postal_code) public.gin_trgm_ops);
