# RAP (Reclaimed Asphalt Pavement) Integration Plan

This plan outlines the integration of RAP support into the Marshall Mix Design module, enabling sustainable and cost-effective pavement engineering.

## User Review Required
- **Calculations**: Binder Replacement Ratio will follow the standard formula: $BRR = \frac{\%RAP \times Pb_{RAP}}{OAC}$.
- **UI Placement**: RAP inputs will be added to the "General" tab under a new "Sustainability & RAP" section.

## Proposed Changes

### Data Models & Database
#### [AsphaltModels.kt](file:///C:/Users/Dell%20Vostro/Downloads/2112025updateSoilMaster-soilmaster45/2112025updateSoilMaster-soilmaster45/app/src/main/java/com/example/soillab/asphalt/common/AsphaltModels.kt)
- Add `useRap: Boolean`, `rapPercent: Double`, and `rapBinderContent: Double` to `AsphaltMarshallDesign`.

#### [SoilLabDatabase.kt](file:///C:/Users/Dell%20Vostro/Downloads/2112025updateSoilMaster-soilmaster45/2112025updateSoilMaster-soilmaster45/app/src/main/java/com/example/soillab/data/SoilLabDatabase.kt)
- Implement `MIGRATION_26_27` to add RAP columns to `asphalt_marshall_designs`.

---

### Logic & ViewModel
#### [MarshallDesignViewModel.kt](file:///C:/Users/Dell%20Vostro/Downloads/2112025updateSoilMaster-soilmaster45/2112025updateSoilMaster-soilmaster45/app/src/main/java/com/example/soillab/asphalt/marshall/MarshallDesignViewModel.kt)
- Add RAP state variables and update `calculateDesign()` to compute **Binder Replacement Ratio (BRR)**.
- Trigger alerts if BRR exceeds standard limits (e.g., > 25% requires binder grade adjustment).

---

### User Interface
#### [MarshallDesignScreen.kt](file:///C:/Users/Dell%20Vostro/Downloads/2112025updateSoilMaster-soilmaster45/2112025updateSoilMaster-soilmaster45/app/src/main/java/com/example/soillab/asphalt/marshall/MarshallDesignScreen.kt)
- Add "Sustainability (RAP)" card with toggle and numeric inputs for RAP % and RAP Pb.

---

## Verification Plan
### Automated Tests
- `gradle_build("clean app:assembleDebug")`

### Manual Verification
- Enter 20% RAP with 5% Binder Content.
- Verify that for an OAC of 5.0%, the Binder Replacement Ratio is calculated as $(20 \times 0.05) / 5.0 = 20\%$.
- Verify that a warning appears if RAP exceeds 25% (Consultant requirement for Grade Bump).
