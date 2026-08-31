# Changelog

All notable changes to Expense Tracker. Dates are release dates; versions follow
[semantic versioning](https://semver.org/), and `versionCode` increases by one per upload.

## [1.1.0] — unreleased (versionCode 2)

### Added

- **Savings goals.** Set a target and an optional date, and see the monthly contribution
  that arrives on time. Goals accumulate contributions rather than restating a balance,
  and are archived rather than deleted so a goal you met stays part of your record.
- **Debts.** Track money lent to or borrowed from people — invisible in an expense ledger,
  since handing a friend cash looks identical to spending it. Supports partial repayment
  and can optionally write the matching transaction.
- **Recurring income.** Record a salary or stipend the way you already record bills. This
  is what lets the financial health score work in your first week rather than your second
  month.
- **Wallet balances.** Every transaction already carried an account; those balances are now
  totalled and shown per account.
- **Screen privacy.** On by default: keeps your balances out of the app-switcher preview
  and blocks screenshots. Switchable in Settings.
- **Editing a goal or a debt.** Both could only be created and deleted. Correcting a
  mistyped amount meant deleting the record and entering it again, which for a debt threw
  away every repayment logged against it.
- Continuous integration running the unit tests, lint, a debug build and a minified release
  build on every push.

### Changed

- **The financial health score no longer reports what it cannot measure.** A new install
  previously received a confident 43/100 labelled "Needs Work" derived from no data at all.
  It now shows what it still needs, scores only the pillars it can measure, and
  redistributes the rest rather than treating a missing input as a failing one.
- The score reads a median across completed months instead of the month in progress, so it
  no longer swings from excellent on payday to poor by month end.
- Your emergency buffer is a figure you enter, not one inferred from logged transactions.
  Anyone who tracked only spending previously sat at zero for ever with no visible cause.
- PIN hashing moved from a single round of SHA-256 to PBKDF2, upgrading existing PINs on
  the next successful unlock.
- **The app speaks one language throughout.** Around forty pieces of user-facing text were
  written into Kotlin rather than into resources — every snackbar in settings, budgets and
  categories, the biometric prompt, the spending-pace verdicts, and the titles the app
  writes into your own ledger for a repayment or a tracked focus session. None of it could
  be translated. The layers below the screen now report a typed reason and the screen
  supplies the words, so a translation reaches all of it.
- **Failures stop quoting the exception at you.** Messages like "Failed to save budget:
  NullPointerException" told you nothing you could act on and were never translated. The
  detail goes to the log; the message says what happened and what to do.
- The version shown in Settings is read from the build. It had been typed in by hand and
  was a release out of date.

### Fixed

- **Totals no longer add amounts recorded in different currencies.** Logging 50,000 in one
  currency and 50 in another reported 50,050, and the defect reached the balance, the
  category breakdown, the forecast and the health score. Foreign amounts are now reported
  separately rather than summed or silently dropped.
- **Backups contained nothing.** The full-export query bounded a date range with sentinel
  values that sort outside every real date, so every backup was an empty file. Backups now
  contain every table, in a versioned envelope, restored in a single transaction.
- **The app lock could be bypassed** when app lock was enabled but no PIN had been stored.
- A missing migration no longer erases the database. The destructive fallback is gone and
  the migration chain is covered by tests.
- Subscription totals respect the billing cycle, so a yearly plan is no longer charged in
  full every month.
- CSV export follows RFC 4180 and neutralises spreadsheet formula injection.

### Removed

- Coil, which was declared as a dependency but never used.
- The subscription price-creep check. It was written but never called from anywhere, so no
  price rise was ever detected or shown; it also needed a payment history the app does not
  keep. Removed rather than left as a feature the README claimed and the app did not have.
- 141 strings that nothing referenced, left behind as the redesign replaced the screens
  that used them.

## [1.0.0] — versionCode 1

First release.
