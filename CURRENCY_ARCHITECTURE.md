# PanamaMatrix V4.0 Global Currency Architecture

## Principles
1. **Mathematical Invariance:** Changing the currency denomination (`INR`, `USD`, `EUR`, `GBP`, `JPY`, etc.) never alters Black-Scholes, Greeks, or Monte Carlo formulas.
2. **ISO 4217 Registry:** `CurrencyManager` loads all active currencies via `java.util.Currency.getAvailableCurrencies()`, prioritizing 15 major currencies (`INR ₹`, `USD $`, `EUR €`, `GBP £`, `JPY ¥`, `AED`, `CAD`, `AUD`, `CHF`, `SGD`, `CNY`, `HKD`, `SAR`, `NZD`, `KRW`) plus Recently Used and full alphabetical search.
3. **Locale-Aware Formatting:**
   - Suggests `INR` for Indian device locales and `USD` (or locale currency) otherwise.
   - Supports Indian Lakh/Crore (`en-IN`) grouping alongside international (`en-US`) grouping.
   - Dimensionless metrics (`Delta`, `Gamma`) never display currency symbols.
4. **Historical Denomination Preservation (Room `MIGRATION_2_3`):**
   - `CalculationEntity` stores `currencyCode` and `precisionDecimals` at save time.
   - Changing the active currency never relabels existing history rows.
   - `CsvExporter` exports `Currency` and `Precision` columns.
5. **Backend Sync:** Authenticated users sync `preferredCurrency` and `indianGrouping` with Spring Boot `UserEntity` (`/api/v1/auth/me` and `/api/v1/auth/register`). Guest mode works 100% offline.
