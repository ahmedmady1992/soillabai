# Phase 5: PWL (Percent Within Limits) Statistical Engine Plan

This phase introduces high-level statistical quality control used in international highway and airport projects to determine lot acceptance and payment factors.

## User Review Required
- **Acceptance Criteria**: The initial implementation will use a standard $N=5$ to $N=10$ sample size model.
- **Limits**: We will focus on OAC (Asphalt Content) and Compaction (Field Density) as the primary PWL parameters.

## Proposed Changes

### 1. Mathematical Logic
- **New Tool**: `PwlStatisticsLogic.kt` in `asphalt/common`.
- **Functions**:
    - Calculate Quality Index ($Q_U$ and $Q_L$).
    - Map $Q$ values to PWL using the Beta Distribution approximation.
    - Calculate **Pay Factor (PF)** based on standard Agency formulas (e.g., $PF = 55 + 0.5 \times PWL$).

### 2. UI - Lot Analysis Screen
- **New Route**: `LOT_PWL_ANALYSIS`.
- **Features**:
    - Multi-test selection (Select 5-10 tests from history).
    - Real-time "Normal Distribution" visualization.
    - Pay adjustment estimator (Green for Bonus, Red for Deduction).

### 3. Data Storage
- **Migration v29**: Tables to group individual tests into a "Production Lot".

---

## Verification Plan
### Automated Tests
- Unit test for PWL calculation with known textbook values (e.g., AASHTO R 9 table values).

### Manual Verification
- Enter 5 samples with mean 5.0% and high deviation.
- Verify that PWL drops significantly compared to 5 samples with same mean but low deviation.
