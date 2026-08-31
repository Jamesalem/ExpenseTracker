# Privacy Policy for Expense Tracker

**Effective Date:** August 20, 2026  
**Last Updated:** August 20, 2026

Jamesalem Digital and Tech Foundation [JDTF] ("we," "us," or "our") built **Expense Tracker** as a privacy-first, 100% offline personal finance and productivity management application. We believe your financial data belongs strictly to you.

This Privacy Policy explains how Expense Tracker operates, how your data is handled, and why your privacy is guaranteed.

---

## 1. 100% Offline & Zero-Collection Guarantee

Expense Tracker is architected from the ground up to operate **completely offline without internet connectivity**.

* **No Remote Servers:** We do not own, operate, or maintain any backend servers, databases, or cloud processing infrastructure for this application.
* **No Network Permission:** The `android.permission.INTERNET` permission is completely absent from the application manifest. The app is physically incapable of making outbound network requests or transmitting data over the internet.
* **Zero Telemetry or Analytics:** We do not embed third-party tracking libraries, advertising SDKs, behavioral analytics, or crash telemetry tools.
* **No Account Required:** You do not need to register, log in, or provide an email address, phone number, or name to use any feature of Expense Tracker.

---

## 2. Information You Enter & Local Storage

All data entered into Expense Tracker—including transactions, income, expenses, categories, tags, wallet accounts, budgets, recurring bills and income, focus time logs, savings goals, and records of money lent or borrowed—is stored **locally and exclusively on your physical device** in a private SQLite/Room database.

* **On-Device Mathematical Processing:** All financial algorithms, including Cash Flow Forecasting (Holt-Winters), Safe-to-Spend velocity calculations, Anomaly Detection (MAD / Modified Z-Score), Bayesian category predictions, and Financial Health scoring, execute locally on your device's CPU with zero cloud dependencies.
* **PIN & Vault Security:** If you choose to enable the App Lock/Vault feature, your PIN is never stored in plaintext. It is cryptographically hashed on-device using SHA-256 with a unique 16-byte cryptographically random salt.
* **Biometric Authentication:** If enabled, biometric authentication (fingerprint/face unlock) utilizes Android's official `androidx.biometric` APIs. Biometric data is processed directly by your device's secure hardware enclave (TEE/Keystore) and is never accessible to the app or developer.

---

## 3. Device Permissions & Purpose

Expense Tracker requests only the minimal set of operating system permissions strictly necessary to deliver local features:

| Permission | Purpose |
| :--- | :--- |
| **`USE_BIOMETRIC` / `USE_FINGERPRINT`** | Authenticates your identity locally on-device to unlock the app vault if enabled. |
| **`POST_NOTIFICATIONS`** | Delivers scheduled budget thresholds, subscription renewal alerts, and timer completions locally on Android 13+. |
| **`SCHEDULE_EXACT_ALARM`** | Triggers Pomodoro focus session alarms at the exact moment your session ends. If the system denies exact alarms, the app falls back to an inexact alarm rather than requesting a restricted permission. |
| **`VIBRATE`** | Provides tactile haptic feedback during stopwatch and timer interactions. |
| **Storage Access (SAF / Document Picker)** | Used solely when you explicitly tap **Export Backup** or **Restore Backup** via the Android Storage Access Framework. No storage permission is requested; the system file picker grants access to the single file you choose. |

**Screen privacy.** By default the app sets `FLAG_SECURE`, which keeps your balances
out of the preview Android shows in the app switcher and prevents screenshots of the
app. You can turn this off in Settings if you would rather be able to screenshot your
own records.

The app declares **no `INTERNET` permission**. This is enforced in the manifest with an explicit `tools:node="remove"` directive, so no future dependency can reintroduce network access without that file visibly changing.

---

## 4. Backups & Data Ownership

You maintain 100% ownership and control over your financial records:

1. **Android cloud backup is switched off.** The app sets `android:allowBackup="false"`, which disables both Google's automatic cloud backup and device-to-device transfer. Your financial database is therefore never copied to Google Drive or any other Google service, even implicitly. Backups happen only when you ask for one.
2. **Automated Local Backups:** A background `AutoBackupWorker` can periodically write a JSON snapshot to your app's private internal storage, which no other app can read. This is off by default and stays entirely on the device.
3. **Manual Export & Restore:** You can export your complete records — transactions, categories, budgets, subscriptions and focus logs — to a JSON file at any time, or a CSV for spreadsheets, and save it wherever you choose. Your PIN and biometric settings are deliberately excluded from export files.
4. **Data Deletion:** You can permanently erase all application data at any time by clearing the app data in Android Settings or uninstalling the application.

Because there is no cloud copy, **a backup you export yourself is the only way to recover your records** if you lose or reset your device.

---

## 5. Third-Party Sharing

Because we do not collect, transmit, or store your data on external infrastructure, **we do not sell, rent, monetize, trade, or share any user data with third parties, advertisers, or data brokers.**

---

## 6. Children’s Privacy

Expense Tracker does not collect personal data from anyone, including children under the age of 13. The application is completely safe for all audiences.

---

## 7. Global Privacy Compliance (GDPR, CCPA/CPRA, UK DPA 2018)

Because Expense Tracker does not act as a data controller or data processor of user data on remote servers:
* **GDPR (EU & UK):** Complies with privacy-by-design and data minimization principles. All processing occurs under the personal/household exemption directly on user-owned hardware.
* **CCPA / CPRA:** No personal information is collected or sold.
* **Google Play Data Safety:** Fully compliant with Google Play Store Declarations ("No data collected", "No data shared with third parties").

---

## 8. Changes to This Policy

We may update this Privacy Policy to reflect future on-device features or regulatory standards. Updates will be published in our public repository and reflected within the app's **About** section.

---

## 9. Contact & Inquiries

For questions, feedback, or verification of our open-source codebase, visit our official repository:

* **GitHub Repository:** [https://github.com/Jamesalem/Expense Tracker](https://github.com/Jamesalem/Expense Tracker)
* **Organization:** Jamesalem Digital and Tech Foundation [JDTF]
