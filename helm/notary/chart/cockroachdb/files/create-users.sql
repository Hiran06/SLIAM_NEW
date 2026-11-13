create user if not exists corda;

GRANT ALL ON DATABASE corda TO corda;
grant create on database corda to corda;

grant select on table corda.* to corda;
grant insert on table corda.* to corda;
grant create on table corda.* to corda;
grant drop on table corda.* to corda;