# Project Guidelines

## Java Coding Guidelines

### Avoid Redundant Null Checks on `@NotNull` Fields

- Do not add defensive null checks (`field != null ? ... : null`, `if (field != null)`, or safe navigations) on entity attributes, DTO records, or method parameters that are already annotated with `@NotNull` or guaranteed non-null by domain invariants.
- Convert or access values directly (e.g. `String.valueOf(tier.getIsActive())` or `tier.getRankOrder() == 1`, without checking `!= null` first).
- Reserve null checks strictly for nullable fields (optional fields without `@NotNull`, e.g. `version`, `confirm`, `benefits`).
