# Finance module (Member 1A) - API & design notes

Package: `com.arena.finance` (entities, repositories, `FinancialMathService`, `OfferScorecardController`).
Run: `cd backend && mvn spring-boot:run` (port 8080). H2 console: `/h2-console` (JDBC `jdbc:h2:mem:arena`, user `sa`).
A demo Startup + Pitch (id 1) is seeded when `arena.seed-demo-data: true`.
Tests: `mvn test`. Manual calls: `backend/finance.http`.

## Endpoints
| Method | Path | Notes |
|---|---|---|
| POST | `/api/pitches/{id}/offers` | Body: `offerType` (EQUITY default / ROYALTY), `offerAmount`, `equityPercent` or `royaltyMultiple`, optional `investorPersona`, `investorNote`, `expiresInSeconds` (10-3600, default 120) or `expiresAt`. 201 on success. |
| POST | `/api/offers/{id}/counter` | Any of `offerAmount`, `equityPercent` (0.1-100), `royaltyMultiple`, `investorNote`, `expiresInSeconds`. Recalculates math, status -> COUNTERED, new deadline. 410 if expired. |
| POST | `/api/offers/{id}/accept` | Status -> ACCEPTED; other open offers on the pitch -> DECLINED. 410 if expired. |
| GET | `/api/pitches/{id}/scorecard` | Deal history, private investor notes, INVEST/PASS tally, moderator feedback; also persists a `Scorecard` row. |

## Money math (`FinancialMathService`)
All `BigDecimal`, scale 2, `RoundingMode.HALF_UP`.
- implied valuation = `offerAmount / (equityPercent / 100)`
- pre-money = implied valuation - offerAmount
- founder stake after = `before * (100 - equity) / 100`; dilution = before - after
- royalty total = `offerAmount * royaltyMultiple`
- royalty per unit = `total / (unitsPerYear * years)`; revenue share % = `total * 100 / (annualRevenue * years)` (years = 3)

## Errors
JSON `{timestamp, status, error, message}`: 400 validation, 404 not found, 409 conflict/not open, 410 deadline expired.

## For other modules
`AudienceVote` + `AudienceVoteRepository` (voteType INVEST/PASS) are used by the vote endpoint in the `ai` package.
`Pitch` + `Startup` are created by `POST /api/pitches`.
