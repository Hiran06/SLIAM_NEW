--
-- Create user and schema for Manawan keycloak data
--
create USER "keycloak" with LOGIN PASSWORD 'test';
create SCHEMA "keycloak_schema";
grant USAGE, create ON SCHEMA "keycloak_schema" TO "keycloak";
grant select, insert, update, delete, REFERENCES ON ALL tables IN SCHEMA "keycloak_schema" TO "keycloak";
alter DEFAULT privileges IN SCHEMA "keycloak_schema" grant select, insert, update, delete, REFERENCES ON tables TO "keycloak";
grant USAGE, select ON ALL sequences IN SCHEMA "keycloak_schema" TO "keycloak";
alter DEFAULT privileges IN SCHEMA "keycloak_schema" grant USAGE, select ON sequences TO "keycloak";
alter role "keycloak" SET search_path = "keycloak_schema";
