-- Cadastre business values (Section 5.3, 5.5 of docs/system-design.md), added here because every
-- setting_definition lives in this module regardless of which module reads it (Section 4.1).
--
-- Default values are ILLUSTRATIVE placeholders [OPEN]: the real tolerances need survey-standards
-- sign-off, not a number picked by this build. An admin can override either, per kebele or
-- globally, through the normal two-person-confirm settings flow once that's needed.
INSERT INTO cfg.setting_definition
  (key, data_type, json_schema, allowed_scopes, category, legal_reference_required, default_value, description_en, description_ti)
VALUES
  (
    'cadastre.parcel.overlap_tolerance_m2',
    'NUMERIC',
    '{"type": "number", "minimum": 0}',
    'GLOBAL',
    'SURVEY',
    false,
    '0.5',
    'Maximum area (m2) two registered parcels may overlap by before the overlap is rejected.',
    'ክልተ ዝተመዝገቡ ሕቡራት መሬት ክሳብ ክንደይ ስፍሓት (m2) ተደራርበን ክጸንሑ ዝኽእላ፣ ካብኡ ንላዕሊ ግን ይንጸጉ።'
  ),
  (
    'cadastre.parcel.area_tolerance_m2_by_accuracy_class',
    'JSON',
    '{"type": "object", "properties": {"IMAGERY_FFP": {"type": "number", "minimum": 0}, "GNSS_SURVEY": {"type": "number", "minimum": 0}, "TOTAL_STATION": {"type": "number", "minimum": 0}, "LEGACY_DIGITISED": {"type": "number", "minimum": 0}}, "required": ["IMAGERY_FFP", "GNSS_SURVEY", "TOTAL_STATION", "LEGACY_DIGITISED"]}',
    'GLOBAL',
    'SURVEY',
    false,
    '{"IMAGERY_FFP": 5.0, "GNSS_SURVEY": 1.0, "TOTAL_STATION": 0.1, "LEGACY_DIGITISED": 10.0}',
    'Maximum area (m2) a subdivision or consolidation''s children may differ from their parents'' total area, by the parents'' accuracy class.',
    'ብዓይነት ልክዓት ዳህሳስ፣ ምቅርራብ ወይ ምጥርናፍ መሬት ድሕሪ ምምቕቓል ወይ ምጥርናፍ ዝፍቀድ ዝለዓለ ፍልልይ ስፍሓት (m2)።'
  );
