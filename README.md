# Başlayalım

**Language:** English | [Türkçe](README.tr.md)

**Başlayalım** is an offline-first, ad-free, open-source Android study timer and exam planner built with Kotlin and Jetpack Compose for students preparing for YKS (MSÜ, TYT, AYT, YDT), LGS, and KPSS.

![Başlayalım Hero Banner](docs/screenshots/hero-banner.jpg)

Source repository: [github.com/alierdemsenol/Baslayalim](https://github.com/alierdemsenol/Baslayalim)  
Developer: [Ali Erdem Şenol](https://github.com/alierdemsenol)  
Package ID: `com.alierdemsenol.baslayalim`  
Current version: `0.0.9`

## Key Features

- **Stopwatch:** Track study sessions by subject or in **Mixed** mode, record laps, edit or delete laps before saving, and log topic reviews, question counts, and test counts with quick stepper controls in a responsive full-screen save page (including two-column landscape layout).
- **Countdown Timer:** Customizable study and mock exam countdowns. Selecting a full exam or subject mock focuses the view cleanly with a quick arrow to return to individual subjects.
- **Pomodoro Technique:** Structured study intervals with short/long breaks and session tracking.
- **Locked Focus Mode:** Distraction-free immersive AMOLED pitch-black focus screen with adaptive brightness fallback (auto-dim when light sensor, automatic brightness, or battery saver dictates), slide-to-unlock safety, media controls, clear duration/elapsed pills, and a subtle long-press lap control for the stopwatch.
- **Agenda & Bookshelf:** Daily study logs with topic review, question/test counts, mock exam scores, end-of-day notes, and a dedicated book library supporting multi-book entry and optional LAN sync.
- **Statistics & Reports:** Daily averages, weekly summaries, subject distributions, and monthly/weekly check-in reports.
- **Home Screen Widgets:** Exam countdowns, all-exams summary, weekly statistics, and an interactive stopwatch widget (launches the full-screen subject picker when started without a subject).
- **Built-in Calculator:** Full-screen calculator with two-column landscape layout.
- **Local Wi-Fi Sync & Backup:** Serverless LAN progress transfer and parent/student companion view with explicit receiver approval, online-first saved devices, and `.json` export/import backup.
- **Manual Update Check:** Check for newer GitHub Releases directly from the About section (HTTPS-only validation, zero background tracking).

![Başlayalım Focus and Analytics Overview](docs/screenshots/focus-modes.jpg)

## What's New in 0.0.9

- Renamed mixed study mode from "Karışık" to "Karma" across Turkish UI ("Mixed" in English).
- Countdown timer hides subject chips when an exam/mock is active and adds a quick arrow button to restore subjects.
- Full-screen stopwatch save confirmation with stepper buttons (Review, Questions, Tests) and lap edit/delete support.
- Full-screen landscape-ready calculator and widget subject picker page.
- Improved locked focus mode with true fullscreen, manual-brightness/no-sensor auto-dim fallback, clear duration/elapsed labels, long-press lap button, and smoother battery-saver performance.
- Collapsible Edit Profile card containing role switching; exam dates filtered by target exam/track with merged custom countdown creation; cleaner About section with GitHub Releases update checker and 7-tap developer diagnostics on the footer.
- Explicit receiver confirmation before applying incoming LAN sync payloads; saved devices appear pinned at the top only when online.

## Privacy & Open-Source Standards

- Contains zero closed-source analytics, advertising, or tracking SDKs.
- All user data stays locally on the device (`Room` + `SharedPreferences`).
- Local network transfer runs directly between devices on the same Wi-Fi network without an external server.
- Network requests occur only when the user manually triggers the update check in Settings.

## Building

1. Clone the repository: `git clone https://github.com/alierdemsenol/Baslayalim.git`
2. Open in Android Studio or run `./gradlew :app:assembleDebug`.
3. Run local unit tests with `./gradlew :app:testDebugUnitTest`.

## License

This project is licensed under the **GNU General Public License v3.0 (GNU GPLv3)**.  
Copyright (C) 2026 Ali Erdem Şenol.

See [LICENSE](LICENSE) in the repository root or `app/src/main/assets/LICENSE.txt` inside the app package for the full license text.
