# Sales Tracker — Pure Native Android App (Zero HTML, Zero WebView)

A **100% pure native Java Android project** styled after the **Safety-PRO dark Material 3 UI (`50669.jpg`)** — **no HTML, no CSS, no JavaScript, no WebView, no search bars, zero permissions, and zero external libraries**.

## What Is Included
- **Pure Native Java + SQLite (`sales_tracker.db`)** — `Enquiry.java`, `ShowroomDb.java`, `UiKit.java`, `MainActivity.java`
- **Dark Material 3 Layout matching `50669.jpg`**:
  - Top bar: Showroom Title + `Executive • ST01`, Refresh icon, 3-dot Menu (**no search icon**)
  - Home: Showroom Code card with **Copy** button, **2×2 KPI Grid** (`Total Enquiries`, `Due / Overdue`, `Test Drive (Yes)`, `Home / F2F (Yes)`), scrollable quick-action pill row (`+ Enquiry` filled pill, `+ Follow-Up`, `EMI Calc`, `Export CSV`, `Records`), Priority Follow-Ups section
  - 5-Tab Bottom Navigation: `Home`, `Enquiries`, `Follow-Ups`, `Pending`, `Records`
- **All Voice Note Requirements Preserved**:
  - **Enquiry**, **Follow-up Date**, **Current Status / Remark**, **Next Follow-up Date**
  - **Test Drive (`Yes`/`No`)** & **Home / Face-to-Face Meet (`Yes`/`No`)** one-tap switches on cards, table, and dialogs
  - **Records tab**: Scrollable column table view with CSV Export & JSON Backup/Restore via Android SAF picker
- **Zero Search Options** (removed everywhere per user request)
- **Zero Third-Party Dependencies / Zero Permissions** (`INTERNET`, storage, phone, SMS NOT declared; calls/SMS/share use system intents)

## Build the Signed `.apk` via GitHub Actions (Recommended, ~1–2 min)
1. Create a repo on GitHub (e.g., `donyjoseph1990/Sales-tracker`).
2. Extract this ZIP and push all files — including hidden `.github/workflows/build-apk.yml` — to `main`.
3. Open **Actions** tab → download **`Sales-Tracker-release`** artifact → extract and install **`Sales-Tracker-release.apk`**.

## Build Locally Without Gradle (JDK 17 + Android SDK API 36)
- Linux/macOS: `chmod +x build_apk.sh && ./build_apk.sh release`
- Windows: `build_apk.bat`
