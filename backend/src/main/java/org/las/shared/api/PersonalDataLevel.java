package org.las.shared.api;

/**
 * The four personal-data levels a role can see (Section 8.1 of docs/system-design.md): Full (all
 * details), Masked (name and parcel only), Own (the citizen's own records — version 2), None (no
 * personal data).
 */
public enum PersonalDataLevel {
  NONE,
  OWN,
  MASKED,
  FULL
}
