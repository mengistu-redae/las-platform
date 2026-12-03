-- Generic setting definitions (Section 4.1's example settings table). Product-wide seed: no
-- town-specific values, only the definition and its default.
INSERT INTO cfg.setting_definition
  (key, data_type, json_schema, allowed_scopes, category, legal_reference_required, default_value, description_en, description_ti)
VALUES
  (
    'notice.period.days',
    'INT',
    '{"type": "integer", "minimum": 1, "maximum": 90}',
    'GLOBAL',
    'LEGAL',
    true,
    '15',
    'Number of days a transfer stays on public notice before it can be approved.',
    'ምልክታ ህዝቢ ዝጸንሓሉ መዓልትታት ቁጽሪ ቅድሚ ምጽዳቑ (ምትሕልላፍ መሬት)።'
  );
