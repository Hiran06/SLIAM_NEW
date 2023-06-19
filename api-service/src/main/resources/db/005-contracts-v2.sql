--liquibase formatted sql
--changeset Pramod:contract-2 context:h2
ALTER TABLE CONTRACTS DROP CONSTRAINT CONSTRAINT_8;