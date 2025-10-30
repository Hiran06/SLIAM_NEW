-- changeset Priyanka:019_2-suggested_entitlements
        CREATE INDEX IF NOT EXISTS suggested_entitlements_proposed_idx
        ON suggested_entitlements (asset_id)
        WHERE service_status = 'PROPOSED'
        AND recommended_action = 'ADD'
        AND is_active = true
        AND active_in_view = true;