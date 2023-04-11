--
-- Create users and schemas for Corda nodes
--
create USER "notary_node" WITH LOGIN PASSWORD 'test';
create SCHEMA "notary_node_schema";
grant USAGE, create ON SCHEMA "notary_node_schema" TO "notary_node";
grant select, insert, update, delete, REFERENCES ON ALL tables IN SCHEMA "notary_node_schema" TO "notary_node";
alter DEFAULT privileges IN SCHEMA "notary_node_schema" grant select, insert, update, delete, REFERENCES ON tables TO "notary_node";
grant USAGE, select ON ALL sequences IN SCHEMA "notary_node_schema" TO "notary_node";
alter DEFAULT privileges IN SCHEMA "notary_node_schema" grant USAGE, select ON sequences TO "notary_node";
alter role "notary_node" SET search_path = "notary_node_schema";

create USER "ncr_node" with LOGIN PASSWORD 'test';
create SCHEMA "ncr_node_schema";
grant USAGE, create ON SCHEMA "ncr_node_schema" TO "ncr_node";
grant select, insert, update, delete, REFERENCES ON ALL tables IN SCHEMA "ncr_node_schema" TO "ncr_node";
alter DEFAULT privileges IN SCHEMA "ncr_node_schema" grant select, insert, update, delete, REFERENCES ON tables TO "ncr_node";
grant USAGE, select ON ALL sequences IN SCHEMA "ncr_node_schema" TO "ncr_node";
alter DEFAULT privileges IN SCHEMA "ncr_node_schema" grant USAGE, select ON sequences TO "ncr_node";
alter role "ncr_node" SET search_path = "ncr_node_schema";

create USER "client_node" with LOGIN PASSWORD 'test';
create SCHEMA "client_node_schema";
grant USAGE, create ON SCHEMA "client_node_schema" TO "client_node";
grant select, insert, update, delete, REFERENCES ON ALL tables IN SCHEMA "client_node_schema" TO "client_node";
alter DEFAULT privileges IN SCHEMA "client_node_schema" grant select, insert, update, delete, REFERENCES ON tables TO "client_node";
grant USAGE, select ON ALL sequences IN SCHEMA "client_node_schema" TO "client_node";
alter DEFAULT privileges IN SCHEMA "client_node_schema" grant USAGE, select ON sequences TO "client_node";
alter role "client_node" SET search_path = "client_node_schema";
