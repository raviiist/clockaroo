# Clockaroo v2.2: learn to tell time (kids 4–8)

**Package:** com.dhruvaxtechnologies.clockaroo · **Version:** 2.2 (code 5) · minSdk 26 (Android 8) · targetSdk 36
**In-app product (one-time):** `clockaroo_full_unlock` · **Free trial:** 10 days (shown in small, light text on Home)
**Tech:** Kotlin 2.2.21 + Jetpack Compose (BOM 2025.09.01) · Play Billing 8.0.0 · offline, no ads, no data collected
*(Renamed from "Tick Tock Pals" in v2.0. New package name and new upload key, so it's a fresh app on Play.)*

**Play Store upload sheet:** see `store/PLAY-STORE-UPLOAD.md` (every Play Console answer, store texts, graphics, privacy policy link).

## What's new in 2.2 (final)
- **Questions are spoken aloud** in every challenge (except the speed round), with a 🔊 button to hear them again. This helps 4–6 year olds who can't read yet.
- **🔥 Daily streak** on the "Today's challenge" card (days in a row).
- **Alarm list** shows "Rings in 7 h 20 min" for each alarm, updated every minute.
- **Swiping the alarm notification away** counts as Stop, so it won't pop up again when the app is opened.
- **Pending payments** (common with UPI) show "Payment is processing…" in Parents' corner. The app unlocks by itself when the payment completes.
- **Hidden developer signature:** Parents' corner → tap the version line at the bottom **7 times** (within 3 seconds between taps) → "Designed & developed by Ravi Kumar · DhruvaX Technologies · Bengaluru, India".
- **Personal unlocked build** (`owner` build type): app ID `com.dhruvaxtechnologies.clockaroo.owner`, label "Clockaroo ★", everything unlocked, no trial. It installs next to the Play version. Build it with `./gradlew assembleOwner`. **Never upload it to Play.**

## What was new in 2.1
- **14 languages:** English, Hindi, Kannada, Tamil, Telugu, Bengali, Chinese, Spanish, Arabic (right-to-left), French, Portuguese, Russian, Japanese and German. Choose one on first launch or anytime in **Parents' corner → 🌐 Language**. Screens and the spoken time ("halb 4", "Il est 3 heures et quart", "3時半"…) follow the choice.
- **Alarm volume = the phone's alarm volume:** ringing, the spoken time and sound previews all use the alarm stream, so the volume no longer changes when the phone is unlocked.
- **Alarm with the phone locked or the app closed:** a dedicated ring screen wakes the phone and shows over the lock screen (full-screen alarm). The notification has Stop / 5 more minutes buttons, and opening the app while an alarm is ringing jumps straight to the ring screen. It stops by itself after 5 minutes. Parents' corner shows buttons for any missing alarm permission (notifications, on-time alarms, full-screen alarms).
- **Free trial is now 10 days.**
- **Privacy section** in Parents' corner and a public privacy policy page.
- Back arrow and digital clock display correctly in Arabic (right-to-left).

## What the app does
- **First launch:** pick one of 14 languages, then the child's age (4–5 / 6 / 7–8). All screens and the spoken time follow that language.
- **Play with the clock:** drag the hour or minute hand **one minute at a time**. The hour hand creeps forward with every minute. There's a tick for each minute, a deeper "tock" every 5 minutes, and a chime on the hour (the cuckoo clock says "cuckoo!" and its bird pops out). ➖ / ➕ buttons move one minute. A digital clock and the time in words update live.
- **12 clock designs:**

  | # | Design | Numbers | Seconds hand | Unlock ⭐ |
  |---|---|---|---|---|
  | 1 | Sunny Classic (sun rays) | 1–12 | ✔ | 0 |
  | 2 | Wise Owl (eyes follow the minute hand, blinks, wings flap) | 12/3/6/9 only | — | 4 |
  | 3 | Cuckoo House (roof, pendulum, pine-cone weights, bird pops out on the hour) | 1–12 | ✔ | 8 |
  | 4 | Kitty Clock (swinging tail, eyes look left-right, bow tie) | 1–12 | — | 12 |
  | 5 | Ring-Ring Alarm (twin bells, hammer, legs) | 1–12 | ✔ | 18 |
  | 6 | Cool Square (rounded-square, modern dark) | 12/3/6/9 only | ✔ | 24 |
  | 7 | Space Rocket (porthole face, flickering flame) | 1–12 | — | 30 |
  | 8 | Flower Petals (numbers on 12 petals) | on petals | — | 38 |
  | 9 | Grandpa Pendulum (tall wooden case, swinging pendulum) | Roman | ✔ | 46 |
  | 10 | Fish Tank (fish swim, bubbles, seaweed) | 1–12 | — | 55 |
  | 11 | Teddy Bear (hugging the clock) | 1–12 | ✔ | 65 |
  | 12 | Planet (with rings and moon; no numbers!) | dots only | — | 75 |

  3D shading throughout: bevelled rims, glossy glass, shaded hands, soft shadows. Tap any number to see its Roman twin. Optional Roman ring, minute ring (5, 10, 15…) and "past / to" colours.
- **Sky background** follows the clock time: sunrise, day, sunset, moon and stars.
- **Real clock:** live time with seconds, analog and LED-style digital side by side, chime on the hour.
- **7 challenges** (Set, Read, Find, My day, Fix, How long?, Speed round), with stars, a 30-sticker book and design unlocks. Hands move by the minute here too. Ages 4–5 get ±2 minutes leeway and age 6 gets ±1; after 2 wrong tries, faint hint hands appear. A kangaroo buddy hops beside every question.
- **Today's challenge:** a daily round with +3 bonus stars and a sticker.
- **Kids' alarm:** set the time by dragging the hands of the alarm clock and choose AM/PM, what it's for (wake up, school, play, bath, bed…) and a sound. There are 5 original built-in sounds (Cuckoo bird, Happy bells, Magic tune, Boing boing, Robot beeps), each previewed on tap, set to every day or once. When it rings, the app shows a "Ring ring!" screen with a shaking clock, the time spoken aloud, and Stop or 5-more-minutes buttons. When the app is closed it rings through a notification and keeps ringing until tapped. Alarms are restored after a phone restart.
- **Parents' corner** (behind a times-table question): unlock/restore, progress and tricky times, language, age level, toggles, voice, alarm permissions (on-time alarms, notifications), and routine times.
- **After the trial:** free play with the Sunny Classic stays free; everything else needs the one-time unlock. Alarms already set keep working.

## Build in Android Studio
1. Open this folder in Android Studio and let Gradle sync.
2. ▶ Run on your phone (debug).
3. Play build: **Build › Generate Signed App Bundle** or `./gradlew bundleRelease`. Signing is set up through `keystore.properties` and `signing-key/` (password in `signing-key/KEY-DETAILS.txt`). The output is `app/build/outputs/bundle/release/app-release.aab`.

## Play Console steps
1. Create app → "Clockaroo", App, Free.
2. Upload the AAB to **Internal testing** first and accept Play App Signing.
3. Monetize → In-app products → **clockaroo_full_unlock**, set a price, activate.
4. Setup → License testing → add your Gmail.
5. **Target audience: 5 & under and 6–8**, which puts the app under the Families policy. It has no ads, collects no data, and keeps the purchase and system settings behind a parent gate. You'll need a privacy policy URL.
6. Data safety: no data collected or shared.
7. Permissions in use: `SCHEDULE_EXACT_ALARM` (user-granted, for on-time alarms; no Play declaration needed), `POST_NOTIFICATIONS` (alarm ringing), `RECEIVE_BOOT_COMPLETED` (restore alarms), `USE_FULL_SCREEN_INTENT` (ring screen over the lock screen; declare "Alarm clock" in App content), `BILLING`.
8. Content rating → Everyone. Store listing: `store/play-icon-512.png`, `store/feature-graphic-1024x500.png`, plus screenshots of several clock designs, an alarm ringing, and a challenge.

## Suggested store text
**Short (80):** Learn to tell time! 12 fun clocks, minute-by-minute play, challenges & alarms.
**Full:** Clockaroo makes telling time fun for children aged 4 to 8. Kids drag the hands of 12 delightful clocks (a wise owl, a cuckoo house whose bird pops out on the hour, a kitty with a swinging tail, a rocket, a fish tank, a teddy bear and more) one minute at a time, with a tick for every minute, and hear the time spoken: "quarter past 3", "20 minutes to 5". A digital clock sits beside the analog one, the sky turns from sunrise to starry night, and Roman numerals appear with a tap. Seven challenges earn stars, stickers and new clocks. Kids can even set their own alarm with funny sounds. Works in 14 languages including English, Hindi, Kannada, Tamil, Telugu, Bengali, Chinese, Spanish, Arabic, French and more. No ads, no data collection, works offline. Try free for 10 days, then a one-time purchase unlocks everything.

## Before publishing
- Have native speakers check the Kannada, Spanish and Chinese wording.
- Test on a phone: each clock design, an alarm with the app closed, and the purchase with a licence tester.

## Updating later
Bump `versionCode` (now 5) in `app/build.gradle.kts`, then build the signed AAB with the same upload key.
Strings for all languages: edit `tools/make_strings.py`, then run `python3 tools/make_strings.py`. Sounds: `python3 tools/gen_sounds.py`.
