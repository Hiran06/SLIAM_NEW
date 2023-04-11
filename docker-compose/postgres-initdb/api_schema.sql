--
-- Create user and schema for ncr off-ledger data
--
create USER "ncr" with LOGIN PASSWORD 'test';
create SCHEMA "ncr_schema";
grant USAGE, create ON SCHEMA "ncr_schema" TO "ncr";
grant select, insert, update, delete, REFERENCES ON ALL tables IN SCHEMA "ncr_schema" TO "ncr";
alter DEFAULT privileges IN SCHEMA "ncr_schema" grant select, insert, update, delete, REFERENCES ON tables TO "ncr";
grant USAGE, select ON ALL sequences IN SCHEMA "ncr_schema" TO "ncr";
alter DEFAULT privileges IN SCHEMA "ncr_schema" grant USAGE, select ON sequences TO "ncr";
alter role "ncr" SET search_path = "ncr_schema";
