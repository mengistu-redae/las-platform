-- Generic Annex B v1.0 seed data: role catalog, permission matrix, segregation-of-duties rules.
-- Generated from docs/LAS – Role & Responsibility Matrix.xlsx. Product-wide seed, no town-specific data
-- (Section 8.1 of docs/system-design.md: "the role catalog and conflict rules are generic product seed data").

INSERT INTO iam.matrix_version (version, effective_from, approved_by, source_doc_id, status) VALUES
  ('1.0', '2026-11-30T00:00:00Z', 'Office Head', NULL, 'ACTIVE');

INSERT INTO iam.role (code, module, role_type, default_scope, personal_data_level, risk, description, active, matrix_version) VALUES
  ('FO_Intake_User', 'Front Office', 'MAKER', 'OFFICE', 'FULL', 'MEDIUM', 'Receive applications at the counter, verify applicant ID and documents, scan attachments and issue a tracking number', true, '1.0'),
  ('FO_Status_Inquiry', 'Front Office', 'VIEWER', 'OFFICE', 'MASKED', 'LOW', 'View application status and tell citizens the next step; no personal data beyond the applicant''s own case', true, '1.0'),
  ('CAD_Survey_User', 'Cadastre & Survey', 'MAKER', 'KEBELE', 'MASKED', 'HIGH', 'Capture and edit parcel boundaries, coordinates and survey plans as Draft; submit for approval', true, '1.0'),
  ('CAD_Field_Adjudicator', 'Cadastre & Survey', 'MAKER', 'KEBELE', 'FULL', 'HIGH', 'Record field demarcation and adjudication evidence: boundary walk, neighbour and witness statements, photos', true, '1.0'),
  ('CAD_Survey_Approver', 'Cadastre & Survey', 'CHECKER', 'CITY', 'MASKED', 'HIGH', 'Check and approve or reject parcel geometry, survey plans and adjudication records', true, '1.0'),
  ('CAD_Map_Viewer', 'Cadastre & Survey', 'VIEWER', 'CITY', 'NONE', 'LOW', 'View cadastral maps and parcel attributes (no personal data)', true, '1.0'),
  ('CAD_Reference_Admin', 'Cadastre & Survey', 'ADMIN', 'CITY', 'NONE', 'HIGH', 'Maintain base maps, coordinate reference system, kebele and block boundaries and the parcel numbering scheme', true, '1.0'),
  ('REG_FirstReg_User', 'Registry', 'MAKER', 'KEBELE', 'FULL', 'HIGH', 'Prepare first (systematic or sporadic) registration of rights: party, right type, share and parcel link', true, '1.0'),
  ('REG_FirstReg_Approver', 'Registry', 'CHECKER', 'CITY', 'FULL', 'CRITICAL', 'Approve or reject first registration after checking evidence, approved survey and completion of the public display period', true, '1.0'),
  ('REG_Transfer_User', 'Registry', 'MAKER', 'KEBELE', 'FULL', 'HIGH', 'Prepare transfers of holding: sale, gift, inheritance, exchange and court-ordered transfer', true, '1.0'),
  ('REG_Transfer_Approver', 'Registry', 'CHECKER', 'CITY', 'FULL', 'CRITICAL', 'Approve or reject transfers after confirming payment, no legal hold, and consent of all right holders including spouses', true, '1.0'),
  ('REG_Mutation_User', 'Registry', 'MAKER', 'KEBELE', 'FULL', 'HIGH', 'Prepare subdivision, merger and boundary-change transactions (requires an approved survey)', true, '1.0'),
  ('REG_Mutation_Approver', 'Registry', 'CHECKER', 'CITY', 'FULL', 'CRITICAL', 'Approve or reject subdivision, merger and boundary changes', true, '1.0'),
  ('REG_Encumbrance_User', 'Registry', 'MAKER', 'KEBELE', 'FULL', 'HIGH', 'Record and release mortgages, sub-leases, servitudes and caveats', true, '1.0'),
  ('REG_Encumbrance_Approver', 'Registry', 'CHECKER', 'CITY', 'FULL', 'HIGH', 'Approve or reject registration and release of encumbrances', true, '1.0'),
  ('REG_Correction_User', 'Registry', 'MAKER', 'KEBELE', 'FULL', 'HIGH', 'Prepare rectification of clerical errors (names, areas, typing mistakes) with supporting evidence', true, '1.0'),
  ('REG_Correction_Approver', 'Registry', 'CHECKER', 'CITY', 'FULL', 'CRITICAL', 'Approve or reject rectifications; the audit trail keeps before and after values of every change', true, '1.0'),
  ('REG_Void', 'Registry', 'SPECIAL', 'CITY', 'FULL', 'CRITICAL', 'Cancel an erroneous or fraudulent registration entry; requires a written reason and reference to a formal decision', true, '1.0'),
  ('REG_Certificate_Issuer', 'Registry', 'MAKER', 'CITY', 'FULL', 'CRITICAL', 'Print and issue landholding certificates / title deeds, only for approved and fully paid transactions', true, '1.0'),
  ('REG_Certificate_Custodian', 'Registry', 'SPECIAL', 'CITY', 'NONE', 'HIGH', 'Manage stock of serial-numbered blank certificate paper: receive, release to printing, record spoiled sheets', true, '1.0'),
  ('REG_Registry_Viewer', 'Registry', 'VIEWER', 'KEBELE', 'FULL', 'MEDIUM', 'View the full register, including personal data of right holders, for case processing', true, '1.0'),
  ('LEASE_LandBank_User', 'Lease & Allocation', 'MAKER', 'CITY', 'NONE', 'HIGH', 'Maintain the land bank: cleared and serviced plots available for allocation', true, '1.0'),
  ('LEASE_LandBank_Approver', 'Lease & Allocation', 'CHECKER', 'CITY', 'NONE', 'HIGH', 'Approve plots entering or leaving the land bank', true, '1.0'),
  ('LEASE_Allocation_User', 'Lease & Allocation', 'MAKER', 'CITY', 'MASKED', 'CRITICAL', 'Prepare tender or allotment packages: plot, permitted land use, floor price and conditions', true, '1.0'),
  ('LEASE_Tender_Committee', 'Lease & Allocation', 'SPECIAL', 'CITY', 'MASKED', 'CRITICAL', 'Record bid opening and evaluation results; each member is recorded individually; granted per tender and time-limited', true, '1.0'),
  ('LEASE_Allocation_Approver', 'Lease & Allocation', 'CHECKER', 'CITY', 'MASKED', 'CRITICAL', 'Approve or reject the allocation decision (tender winner or allotment)', true, '1.0'),
  ('LEASE_Contract_User', 'Lease & Allocation', 'MAKER', 'CITY', 'FULL', 'HIGH', 'Prepare lease contracts: term, lease price, payment schedule and construction deadlines', true, '1.0'),
  ('LEASE_Contract_Approver', 'Lease & Allocation', 'CHECKER', 'CITY', 'FULL', 'CRITICAL', 'Approve or reject lease contracts and amendments', true, '1.0'),
  ('LEASE_Valuation_User', 'Lease & Allocation', 'MAKER', 'CITY', 'NONE', 'HIGH', 'Prepare benchmark lease prices and compensation valuations', true, '1.0'),
  ('LEASE_Valuation_Approver', 'Lease & Allocation', 'CHECKER', 'CITY', 'NONE', 'CRITICAL', 'Approve benchmark prices and compensation valuations', true, '1.0'),
  ('LEASE_Compliance_User', 'Lease & Allocation', 'MAKER', 'CITY', 'MASKED', 'MEDIUM', 'Monitor lease conditions such as construction start and completion deadlines, and record breaches', true, '1.0'),
  ('REV_Assessment_User', 'Revenue & Payments', 'MAKER', 'CITY', 'MASKED', 'HIGH', 'Calculate fees, lease instalments, penalties and land-use tax from approved tariffs', true, '1.0'),
  ('REV_Payment_Verifier', 'Revenue & Payments', 'CHECKER', 'CITY', 'MASKED', 'CRITICAL', 'Confirm payments against bank or treasury receipts before a transaction can be approved or a certificate issued', true, '1.0'),
  ('REV_Waiver_User', 'Revenue & Payments', 'MAKER', 'CITY', 'FULL', 'HIGH', 'Prepare fee waivers, exemptions and instalment rescheduling, citing the legal basis', true, '1.0'),
  ('REV_Waiver_Approver', 'Revenue & Payments', 'CHECKER', 'CITY', 'FULL', 'CRITICAL', 'Approve or reject waivers, exemptions and refunds', true, '1.0'),
  ('REV_Tariff_Admin', 'Revenue & Payments', 'ADMIN', 'CITY', 'NONE', 'CRITICAL', 'Maintain fee and tariff tables as Draft', true, '1.0'),
  ('REV_Tariff_Approver', 'Revenue & Payments', 'CHECKER', 'CITY', 'NONE', 'CRITICAL', 'Approve tariff table changes and set their effective date', true, '1.0'),
  ('REV_Report', 'Revenue & Payments', 'VIEWER', 'CITY', 'NONE', 'MEDIUM', 'View revenue, arrears and collection reports', true, '1.0'),
  ('PLAN_Compliance_Reviewer', 'Planning', 'CHECKER', 'CITY', 'NONE', 'HIGH', 'Check that a proposed allocation, subdivision or change of use conforms to the approved structure / local development plan', true, '1.0'),
  ('DISP_Case_User', 'Disputes & Legal', 'MAKER', 'CITY', 'FULL', 'HIGH', 'Register disputes, complaints, court orders and injunctions against a parcel', true, '1.0'),
  ('DISP_Hold_Approver', 'Disputes & Legal', 'CHECKER', 'CITY', 'FULL', 'CRITICAL', 'Place or lift a legal hold that blocks all transactions on a parcel', true, '1.0'),
  ('DISP_Grievance_User', 'Disputes & Legal', 'MAKER', 'CITY', 'FULL', 'MEDIUM', 'Record and track citizen grievances about service or staff conduct', true, '1.0'),
  ('DOC_Scan_User', 'Records & Migration', 'MAKER', 'BATCH', 'FULL', 'MEDIUM', 'Scan and index legacy paper files and link them to parcels', true, '1.0'),
  ('DOC_Migration_Verifier', 'Records & Migration', 'CHECKER', 'BATCH', 'FULL', 'HIGH', 'Compare migrated digital records with the paper originals and accept or return them', true, '1.0'),
  ('DOC_Archive_Viewer', 'Records & Migration', 'VIEWER', 'KEBELE', 'FULL', 'MEDIUM', 'View scanned original documents', true, '1.0'),
  ('RPT_Operational', 'Reports', 'VIEWER', 'OWN_UNIT', 'NONE', 'LOW', 'View workload, queue and turnaround-time reports for own unit', true, '1.0'),
  ('RPT_Management', 'Reports', 'VIEWER', 'CITY', 'NONE', 'LOW', 'View city-wide dashboards and statistics', true, '1.0'),
  ('RPT_Data_Export', 'Reports', 'SPECIAL', 'CITY', 'MASKED', 'CRITICAL', 'Export bulk data (CSV, shapefile); each export is logged with its purpose and approver', true, '1.0'),
  ('PUB_Citizen', 'External & Public', 'EXTERNAL', 'OWN', 'OWN', 'LOW', 'Self-service portal: apply, pay, track status, view own parcels and documents', true, '1.0'),
  ('PUB_Public_Search', 'External & Public', 'EXTERNAL', 'PUBLIC', 'NONE', 'LOW', 'Search non-personal parcel information: parcel ID, area, land use, whether encumbered', true, '1.0'),
  ('EXT_Bank_Viewer', 'External & Public', 'EXTERNAL', 'CONSENT', 'MASKED', 'MEDIUM', 'Verify holding and encumbrances of a parcel with the holder''s consent; submit mortgage registration requests', true, '1.0'),
  ('EXT_Court_Viewer', 'External & Public', 'EXTERNAL', 'CASE', 'FULL', 'MEDIUM', 'View parcel history and documents for active cases; submit court orders electronically', true, '1.0'),
  ('AUD_Auditor_ReadOnly', 'Oversight', 'VIEWER', 'CITY', 'FULL', 'MEDIUM', 'Read-only access to all records, workflows and reports, with logged data extracts', true, '1.0'),
  ('AUD_AuditLog_Viewer', 'Oversight', 'VIEWER', 'CITY', 'FULL', 'HIGH', 'View the full audit trail: who did what and when, before and after values, device', true, '1.0'),
  ('AUD_Ethics_Viewer', 'Oversight', 'VIEWER', 'CITY', 'FULL', 'HIGH', 'Read-only access for ethics and anti-corruption investigations', true, '1.0'),
  ('SYS_User_Admin', 'System', 'ADMIN', 'CITY', 'NONE', 'CRITICAL', 'Create, disable and reset user accounts; assign roles only after an approved access request', true, '1.0'),
  ('SYS_Access_Approver', 'System', 'CHECKER', 'CITY', 'NONE', 'CRITICAL', 'Approve role-assignment requests and run the six-monthly access review', true, '1.0'),
  ('SYS_Config_Admin', 'System', 'ADMIN', 'CITY', 'NONE', 'HIGH', 'Maintain workflows, document types, lookup lists and system settings', true, '1.0'),
  ('SYS_Security_Admin', 'System', 'ADMIN', 'CITY', 'NONE', 'CRITICAL', 'Backups, encryption keys and security monitoring; no access to land records or transactions', true, '1.0');

INSERT INTO iam.role_permission (role_code, object, action) VALUES
  ('FO_Intake_User', 'FRONT_OFFICE', 'VIEW'),
  ('FO_Intake_User', 'FRONT_OFFICE', 'CREATE_EDIT'),
  ('FO_Intake_User', 'FRONT_OFFICE', 'SUBMIT'),
  ('FO_Status_Inquiry', 'FRONT_OFFICE', 'VIEW'),
  ('CAD_Survey_User', 'CADASTRE_SURVEY', 'VIEW'),
  ('CAD_Survey_User', 'CADASTRE_SURVEY', 'CREATE_EDIT'),
  ('CAD_Survey_User', 'CADASTRE_SURVEY', 'SUBMIT'),
  ('CAD_Field_Adjudicator', 'CADASTRE_SURVEY', 'VIEW'),
  ('CAD_Field_Adjudicator', 'CADASTRE_SURVEY', 'CREATE_EDIT'),
  ('CAD_Field_Adjudicator', 'CADASTRE_SURVEY', 'SUBMIT'),
  ('CAD_Survey_Approver', 'CADASTRE_SURVEY', 'VIEW'),
  ('CAD_Survey_Approver', 'CADASTRE_SURVEY', 'APPROVE_REJECT'),
  ('CAD_Map_Viewer', 'CADASTRE_SURVEY', 'VIEW'),
  ('CAD_Reference_Admin', 'CADASTRE_SURVEY', 'VIEW'),
  ('CAD_Reference_Admin', 'CADASTRE_SURVEY', 'CONFIGURE'),
  ('REG_FirstReg_User', 'REGISTRY', 'VIEW'),
  ('REG_FirstReg_User', 'REGISTRY', 'CREATE_EDIT'),
  ('REG_FirstReg_User', 'REGISTRY', 'SUBMIT'),
  ('REG_FirstReg_Approver', 'REGISTRY', 'VIEW'),
  ('REG_FirstReg_Approver', 'REGISTRY', 'APPROVE_REJECT'),
  ('REG_Transfer_User', 'REGISTRY', 'VIEW'),
  ('REG_Transfer_User', 'REGISTRY', 'CREATE_EDIT'),
  ('REG_Transfer_User', 'REGISTRY', 'SUBMIT'),
  ('REG_Transfer_Approver', 'REGISTRY', 'VIEW'),
  ('REG_Transfer_Approver', 'REGISTRY', 'APPROVE_REJECT'),
  ('REG_Mutation_User', 'REGISTRY', 'VIEW'),
  ('REG_Mutation_User', 'REGISTRY', 'CREATE_EDIT'),
  ('REG_Mutation_User', 'REGISTRY', 'SUBMIT'),
  ('REG_Mutation_Approver', 'REGISTRY', 'VIEW'),
  ('REG_Mutation_Approver', 'REGISTRY', 'APPROVE_REJECT'),
  ('REG_Encumbrance_User', 'REGISTRY', 'VIEW'),
  ('REG_Encumbrance_User', 'REGISTRY', 'CREATE_EDIT'),
  ('REG_Encumbrance_User', 'REGISTRY', 'SUBMIT'),
  ('REG_Encumbrance_Approver', 'REGISTRY', 'VIEW'),
  ('REG_Encumbrance_Approver', 'REGISTRY', 'APPROVE_REJECT'),
  ('REG_Correction_User', 'REGISTRY', 'VIEW'),
  ('REG_Correction_User', 'REGISTRY', 'CREATE_EDIT'),
  ('REG_Correction_User', 'REGISTRY', 'SUBMIT'),
  ('REG_Correction_Approver', 'REGISTRY', 'VIEW'),
  ('REG_Correction_Approver', 'REGISTRY', 'APPROVE_REJECT'),
  ('REG_Void', 'REGISTRY', 'VIEW'),
  ('REG_Void', 'REGISTRY', 'VOID_CANCEL'),
  ('REG_Certificate_Issuer', 'REGISTRY', 'VIEW'),
  ('REG_Certificate_Issuer', 'REGISTRY', 'PRINT_ISSUE'),
  ('REG_Certificate_Custodian', 'REGISTRY', 'VIEW'),
  ('REG_Certificate_Custodian', 'REGISTRY', 'CREATE_EDIT'),
  ('REG_Registry_Viewer', 'REGISTRY', 'VIEW'),
  ('LEASE_LandBank_User', 'LEASE_ALLOCATION', 'VIEW'),
  ('LEASE_LandBank_User', 'LEASE_ALLOCATION', 'CREATE_EDIT'),
  ('LEASE_LandBank_User', 'LEASE_ALLOCATION', 'SUBMIT'),
  ('LEASE_LandBank_Approver', 'LEASE_ALLOCATION', 'VIEW'),
  ('LEASE_LandBank_Approver', 'LEASE_ALLOCATION', 'APPROVE_REJECT'),
  ('LEASE_Allocation_User', 'LEASE_ALLOCATION', 'VIEW'),
  ('LEASE_Allocation_User', 'LEASE_ALLOCATION', 'CREATE_EDIT'),
  ('LEASE_Allocation_User', 'LEASE_ALLOCATION', 'SUBMIT'),
  ('LEASE_Tender_Committee', 'LEASE_ALLOCATION', 'VIEW'),
  ('LEASE_Tender_Committee', 'LEASE_ALLOCATION', 'CREATE_EDIT'),
  ('LEASE_Tender_Committee', 'LEASE_ALLOCATION', 'SUBMIT'),
  ('LEASE_Allocation_Approver', 'LEASE_ALLOCATION', 'VIEW'),
  ('LEASE_Allocation_Approver', 'LEASE_ALLOCATION', 'APPROVE_REJECT'),
  ('LEASE_Contract_User', 'LEASE_ALLOCATION', 'VIEW'),
  ('LEASE_Contract_User', 'LEASE_ALLOCATION', 'CREATE_EDIT'),
  ('LEASE_Contract_User', 'LEASE_ALLOCATION', 'SUBMIT'),
  ('LEASE_Contract_Approver', 'LEASE_ALLOCATION', 'VIEW'),
  ('LEASE_Contract_Approver', 'LEASE_ALLOCATION', 'APPROVE_REJECT'),
  ('LEASE_Valuation_User', 'LEASE_ALLOCATION', 'VIEW'),
  ('LEASE_Valuation_User', 'LEASE_ALLOCATION', 'CREATE_EDIT'),
  ('LEASE_Valuation_User', 'LEASE_ALLOCATION', 'SUBMIT'),
  ('LEASE_Valuation_Approver', 'LEASE_ALLOCATION', 'VIEW'),
  ('LEASE_Valuation_Approver', 'LEASE_ALLOCATION', 'APPROVE_REJECT'),
  ('LEASE_Compliance_User', 'LEASE_ALLOCATION', 'VIEW'),
  ('LEASE_Compliance_User', 'LEASE_ALLOCATION', 'CREATE_EDIT'),
  ('LEASE_Compliance_User', 'LEASE_ALLOCATION', 'SUBMIT'),
  ('REV_Assessment_User', 'REVENUE_PAYMENTS', 'VIEW'),
  ('REV_Assessment_User', 'REVENUE_PAYMENTS', 'CREATE_EDIT'),
  ('REV_Assessment_User', 'REVENUE_PAYMENTS', 'SUBMIT'),
  ('REV_Payment_Verifier', 'REVENUE_PAYMENTS', 'VIEW'),
  ('REV_Payment_Verifier', 'REVENUE_PAYMENTS', 'APPROVE_REJECT'),
  ('REV_Waiver_User', 'REVENUE_PAYMENTS', 'VIEW'),
  ('REV_Waiver_User', 'REVENUE_PAYMENTS', 'CREATE_EDIT'),
  ('REV_Waiver_User', 'REVENUE_PAYMENTS', 'SUBMIT'),
  ('REV_Waiver_Approver', 'REVENUE_PAYMENTS', 'VIEW'),
  ('REV_Waiver_Approver', 'REVENUE_PAYMENTS', 'APPROVE_REJECT'),
  ('REV_Tariff_Admin', 'REVENUE_PAYMENTS', 'VIEW'),
  ('REV_Tariff_Admin', 'REVENUE_PAYMENTS', 'CREATE_EDIT'),
  ('REV_Tariff_Admin', 'REVENUE_PAYMENTS', 'SUBMIT'),
  ('REV_Tariff_Approver', 'REVENUE_PAYMENTS', 'VIEW'),
  ('REV_Tariff_Approver', 'REVENUE_PAYMENTS', 'APPROVE_REJECT'),
  ('REV_Report', 'REVENUE_PAYMENTS', 'VIEW'),
  ('PLAN_Compliance_Reviewer', 'PLANNING', 'VIEW'),
  ('PLAN_Compliance_Reviewer', 'PLANNING', 'APPROVE_REJECT'),
  ('DISP_Case_User', 'DISPUTES_LEGAL', 'VIEW'),
  ('DISP_Case_User', 'DISPUTES_LEGAL', 'CREATE_EDIT'),
  ('DISP_Case_User', 'DISPUTES_LEGAL', 'SUBMIT'),
  ('DISP_Hold_Approver', 'DISPUTES_LEGAL', 'VIEW'),
  ('DISP_Hold_Approver', 'DISPUTES_LEGAL', 'APPROVE_REJECT'),
  ('DISP_Grievance_User', 'DISPUTES_LEGAL', 'VIEW'),
  ('DISP_Grievance_User', 'DISPUTES_LEGAL', 'CREATE_EDIT'),
  ('DISP_Grievance_User', 'DISPUTES_LEGAL', 'SUBMIT'),
  ('DOC_Scan_User', 'RECORDS_MIGRATION', 'VIEW'),
  ('DOC_Scan_User', 'RECORDS_MIGRATION', 'CREATE_EDIT'),
  ('DOC_Scan_User', 'RECORDS_MIGRATION', 'SUBMIT'),
  ('DOC_Migration_Verifier', 'RECORDS_MIGRATION', 'VIEW'),
  ('DOC_Migration_Verifier', 'RECORDS_MIGRATION', 'APPROVE_REJECT'),
  ('DOC_Archive_Viewer', 'RECORDS_MIGRATION', 'VIEW'),
  ('RPT_Operational', 'REPORTS', 'VIEW'),
  ('RPT_Management', 'REPORTS', 'VIEW'),
  ('RPT_Data_Export', 'REPORTS', 'VIEW'),
  ('RPT_Data_Export', 'REPORTS', 'BULK_EXPORT'),
  ('PUB_Citizen', 'EXTERNAL_PUBLIC', 'VIEW'),
  ('PUB_Citizen', 'EXTERNAL_PUBLIC', 'CREATE_EDIT'),
  ('PUB_Citizen', 'EXTERNAL_PUBLIC', 'SUBMIT'),
  ('PUB_Public_Search', 'EXTERNAL_PUBLIC', 'VIEW'),
  ('EXT_Bank_Viewer', 'EXTERNAL_PUBLIC', 'VIEW'),
  ('EXT_Bank_Viewer', 'EXTERNAL_PUBLIC', 'CREATE_EDIT'),
  ('EXT_Bank_Viewer', 'EXTERNAL_PUBLIC', 'SUBMIT'),
  ('EXT_Court_Viewer', 'EXTERNAL_PUBLIC', 'VIEW'),
  ('EXT_Court_Viewer', 'EXTERNAL_PUBLIC', 'CREATE_EDIT'),
  ('EXT_Court_Viewer', 'EXTERNAL_PUBLIC', 'SUBMIT'),
  ('AUD_Auditor_ReadOnly', 'OVERSIGHT', 'VIEW'),
  ('AUD_Auditor_ReadOnly', 'OVERSIGHT', 'BULK_EXPORT'),
  ('AUD_AuditLog_Viewer', 'OVERSIGHT', 'VIEW'),
  ('AUD_Ethics_Viewer', 'OVERSIGHT', 'VIEW'),
  ('SYS_User_Admin', 'SYSTEM', 'VIEW'),
  ('SYS_User_Admin', 'SYSTEM', 'CONFIGURE'),
  ('SYS_Access_Approver', 'SYSTEM', 'VIEW'),
  ('SYS_Access_Approver', 'SYSTEM', 'APPROVE_REJECT'),
  ('SYS_Config_Admin', 'SYSTEM', 'VIEW'),
  ('SYS_Config_Admin', 'SYSTEM', 'CONFIGURE'),
  ('SYS_Security_Admin', 'SYSTEM', 'CONFIGURE');

-- role_a_pattern/role_b_pattern: an exact role code, a SQL LIKE pattern (%), 'TYPE:<RoleType>' to match
-- every role of that type, or 'MODULE_NOT:<Module>' to match every role outside that Annex B module.
-- Matched by org.las.access.application.SodPatternMatcher, not by the database. control_code is a short
-- slug; the full compensating-control text from Annex B is kept only in the comment alongside it.
INSERT INTO iam.sod_rule (id, role_a_pattern, role_b_pattern, rule, control_code, risk) VALUES
  (1, 'REG_FirstReg_User', 'REG_FirstReg_Approver', 'PROHIBITED', NULL, 'One person could create and approve a first registration of rights'), -- Annex B #1
  (2, 'REG_Transfer_User', 'REG_Transfer_Approver', 'PROHIBITED', NULL, 'One person could prepare and approve a transfer of holding'), -- Annex B #2
  (3, 'REG_Mutation_User', 'REG_Mutation_Approver', 'PROHIBITED', NULL, 'One person could create and approve a subdivision or merger'), -- Annex B #3
  (4, 'REG_Encumbrance_User', 'REG_Encumbrance_Approver', 'PROHIBITED', NULL, 'One person could register or release a mortgage or caveat alone'), -- Annex B #4
  (5, 'REG_Correction_User', 'REG_Correction_Approver', 'PROHIBITED', NULL, 'One person could silently change names or areas in the register'), -- Annex B #5
  (6, 'CAD_Survey_User', 'CAD_Survey_Approver', 'PROHIBITED', NULL, 'One person could draw and approve parcel boundaries'), -- Annex B #6
  (7, 'CAD_Field_Adjudicator', 'CAD_Survey_Approver', 'PROHIBITED', NULL, 'One person could collect and approve their own field evidence'), -- Annex B #7
  (8, 'CAD_Survey_User', 'REG_Mutation_Approver', 'PROHIBITED', NULL, 'One person could draw a new boundary and approve the resulting subdivision'), -- Annex B #8
  (9, 'REG_Transfer_Approver', 'REG_Certificate_Issuer', 'PROHIBITED', NULL, 'Approval and printing of the title by the same person removes the last independent check'), -- Annex B #9
  (10, 'REG_Certificate_Issuer', 'REG_Certificate_Custodian', 'PROHIBITED', NULL, 'Control of both blank stock and printing allows unrecorded certificates'), -- Annex B #10
  (11, 'REV_Assessment_User', 'REV_Payment_Verifier', 'PROHIBITED', NULL, 'One person could set the amount due and confirm it was paid'), -- Annex B #11
  (12, 'REV_Payment_Verifier', 'REG_Transfer_Approver', 'PROHIBITED', NULL, 'The payment check is the independent gate before approval'), -- Annex B #12
  (13, 'REV_Waiver_User', 'REV_Waiver_Approver', 'PROHIBITED', NULL, 'One person could grant fee exemptions alone'), -- Annex B #13
  (14, 'REV_Tariff_Admin', 'REV_Tariff_Approver', 'PROHIBITED', NULL, 'One person could change official fees alone'), -- Annex B #14
  (15, 'LEASE_LandBank_User', 'LEASE_LandBank_Approver', 'PROHIBITED', NULL, 'One person could add or remove plots from the land bank alone'), -- Annex B #15
  (16, 'LEASE_Allocation_User', 'LEASE_Allocation_Approver', 'PROHIBITED', NULL, 'One person could prepare and award a land allocation'), -- Annex B #16
  (17, 'LEASE_Allocation_User', 'LEASE_Tender_Committee', 'PROHIBITED', NULL, 'The person who set the tender terms would also evaluate the bids'), -- Annex B #17
  (18, 'LEASE_Valuation_User', 'LEASE_Valuation_Approver', 'PROHIBITED', NULL, 'One person could set and approve benchmark prices or compensation'), -- Annex B #18
  (19, 'LEASE_Contract_User', 'LEASE_Contract_Approver', 'PROHIBITED', NULL, 'One person could draft and approve lease terms'), -- Annex B #19
  (20, 'DISP_Case_User', 'DISP_Hold_Approver', 'PROHIBITED', NULL, 'One person could place or lift a hold based on their own case entry'), -- Annex B #20
  (21, 'DISP_Hold_Approver', 'REG_Transfer_Approver', 'PROHIBITED', NULL, 'One person could lift a court hold and then approve a transfer on that parcel'), -- Annex B #21
  (22, 'DOC_Scan_User', 'DOC_Migration_Verifier', 'PROHIBITED', NULL, 'One person could migrate and accept their own legacy records, hiding alterations'), -- Annex B #22
  (23, 'REG_Void', 'REG_%_User', 'PROHIBITED', NULL, 'One person could create and then cancel register entries'), -- Annex B #23
  (24, 'SYS_User_Admin', 'SYS_Access_Approver', 'PROHIBITED', NULL, 'One person could request, approve and grant their own access'), -- Annex B #24
  (25, 'SYS_User_Admin', 'REG_%', 'PROHIBITED', NULL, 'An administrator could give themselves transaction rights'), -- Annex B #25
  (26, 'SYS_User_Admin', 'LEASE_%', 'PROHIBITED', NULL, 'An administrator could give themselves transaction rights'), -- Annex B #25
  (27, 'SYS_User_Admin', 'REV_%', 'PROHIBITED', NULL, 'An administrator could give themselves transaction rights'), -- Annex B #25
  (28, 'SYS_User_Admin', 'DISP_%', 'PROHIBITED', NULL, 'An administrator could give themselves transaction rights'), -- Annex B #25
  (29, 'SYS_Config_Admin', 'TYPE:Checker', 'PROHIBITED', NULL, 'One person could change a workflow to skip approval and then approve'), -- Annex B #26
  (30, 'SYS_Security_Admin', 'MODULE_NOT:System', 'PROHIBITED', NULL, 'Technical staff with key access must not touch land data'), -- Annex B #27
  (31, 'AUD_%', 'TYPE:Maker', 'PROHIBITED', NULL, 'Auditors would review their own work'), -- Annex B #28
  (32, 'AUD_%', 'TYPE:Checker', 'PROHIBITED', NULL, 'Auditors would review their own work'), -- Annex B #28
  (33, 'FO_Intake_User', 'REG_%_Approver', 'CONDITIONAL', 'FO_APPROVAL_MONTHLY_REVIEW', 'The person who meets the applicant would also decide the case, inviting informal payments'), -- Annex B #29 — compensating control: Allowed only where staff numbers make separation impossible; Office Head reviews all such approvals monthly
  (34, 'REG_Transfer_User', 'REG_Encumbrance_Approver', 'CONDITIONAL', 'BLOCK_SAME_PARCEL_OPEN_TXN', 'Different transaction types, but on the same parcel the person could combine actions'), -- Annex B #30 — compensating control: System blocks approval on any parcel where the same user has an open transaction
  (35, 'LEASE_Tender_Committee', 'LEASE_Allocation_Approver', 'CONDITIONAL', 'COMMITTEE_NO_SELF_SCORE', 'The approver would also have scored the bids'); -- Annex B #31 — compensating control: Approver may chair the committee but does not score; minutes signed by all members
