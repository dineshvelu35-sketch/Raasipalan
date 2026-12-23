# Raasi Palan 2.1 (offline Android app)

- Kotlin + Jetpack Compose. No INTERNET permission, no database: every reading is worked out on the phone in a few milliseconds.
- Languages: Tamil, English, Telugu, Hindi.
- Covers 50 years: **2025–2074** (change `START_YEAR` / `END_YEAR` in `Gochara.kt`).
- **Birthplace:** offline Country → State/UT → District picker (`Places.kt`, ~770 districts, India-wide, IST throughout) with an optional free-text town, plus a short overseas-city list for the diaspora; the lat/lon/UTC fields stay editable for manual fine-tuning.
- **Sharing:** Share as text, or as a dynamically-sized image card (`ShareCard.kt`) via the system share sheet.
- **Look:** temple-maroon / turmeric-gold palette. Logo: the golden zodiac wheel on maroon (launcher icon, splash, share-card and PDF header; Play icon in `store/play-icon-512.png`).

## How the palan is made
All readings come from real planetary positions (Lahiri sidereal), using classical gochara rules counted from the Moon sign. Nothing is random.
- **Daily:** Moon's house at 06:00 local time (with waxing/waning Moon), vedha (obstruction), Jupiter, Saturn, Rahu, Venus and Mars.
  Alerts for Chandrashtamam (with start/end time), the Moon's sign change, and Jupiter/Saturn/Rahu peyarchi.
- **Monthly:** Sun's house for most of the month, the slower planets, Chandrashtamam days, solar month start and peyarchi dates.
- **Saturn status:** Sade Sati phases, Ashtama, Ardhashtama and Kandaka Sani.
- **Lucky number and colour:** the weekday lord if it is friendly to your raasi lord, otherwise your raasi lord.
- Files: `Astro.kt` (planet positions), `Gochara.kt` (rules), `Texts.kt` (all sentences in 4 languages), `Strings.kt` (UI text).

## Build
- **GitHub:** push to the repo (the workflow lives in the repo root `.github/workflows/build.yml`) -> Actions -> "Build APK" -> download the `RaasiPalan-apk` artifact.
  To sign with your own key (needed for the Play Store), add repository secrets `KEYSTORE_BASE64`
  (output of `base64 -w0 release.jks`), `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
- **Android Studio:** open the folder (it sets up Gradle itself), then Build > Generate Signed Bundle / APK, or run on a phone.
- To create a key once: `keytool -genkeypair -v -keystore release.jks -alias raasi -keyalg RSA -keysize 2048 -validity 10000`
  Keep this file and its passwords safe: all future updates must be signed with the same key.
