-- changeset Priyanka:007_1-services
        CREATE INDEX services_status_asset_idx
        ON ncr_schema.services (asset_id, service_status)
        WHERE service_status IN ('ACTIVE', 'PROPOSED');