# Clockaroo 2.2: Google Play upload sheet

Everything to type or choose in Play Console, in order. Upload file: **Clockaroo-v2.2.aab** (signed with your upload key `signing-key/clockaroo-upload.jks`).

## 0. Before you start
- **Privacy policy page:** https://claude.ai/artifact/5aQnKA388pYVdApZFNXmxh
  It is private right now. Open it on claude.ai → Share → make it public (anyone with the link), then check the link opens in a private/incognito browser window. If you'd rather host it yourself, the same page is in `store/privacy-policy.html`; GitHub Pages or Google Sites both work.
- **Developer email:** use one you read regularly. It shows on the store page and is the privacy contact.

## 1. Create app
| Field | Value |
|---|---|
| App name | Clockaroo |
| Default language | English (United States) – en-US |
| App or game | App |
| Free or paid | Free (the unlock is an in-app purchase) |
| Declarations | Tick Developer Program Policies + US export laws |

## 2. Release → Testing → Internal testing (do this first)
1. Create release → accept **Play App Signing** (Google keeps the app-signing key; you keep the upload key).
2. Upload `Clockaroo-v2.2.aab`. Release name: `2.2 (5)`.
3. Release notes (en-US):
   `First release of Clockaroo: 12 playful clocks, minute-by-minute hands, 7 time-telling challenges, kids' alarms and 14 languages.`
4. Testers: add your own Gmail list, roll out, and install from the opt-in link to test once.

## 3. Monetize → Products → In-app products
| Field | Value |
|---|---|
| Product ID | `clockaroo_full_unlock` (must match exactly) |
| Name | Clockaroo Full Unlock |
| Description | Unlock all challenges, 12 clock designs, real clock, alarms and stickers. |
| Price | your choice (e.g. ₹149–₹249). Set it, then **Activate**. |

Setup → **License testing** → add your Gmail, so you can test the purchase without being charged.

## 4. App content (Policy → App content)
| Section | Answer |
|---|---|
| **Privacy policy** | the public URL from step 0 |
| **Ads** | No, my app does not contain ads |
| **App access** | All functionality is available without special access |
| **Content rating** | Category: *Reference, News, or Educational*. Answer **No** to every question (violence, fear, sexuality, language, drugs, gambling, user interaction, sharing location, digital purchases → **Yes, in-app purchases**). Expected: Everyone / PEGI 3 / IARC 3+ |
| **Target audience** | Ages **5 & under** and **6–8**. Appeals to children: yes |
| **Families** | Join the Designed for Families programme. Ads: none. Third-party SDKs: none besides Google Play Billing. Teacher Approved: optional, you can opt in |
| **News app** | No |
| **Data safety** | *Does your app collect or share any required user data?* → **No**. *Is all data encrypted in transit?* → not applicable (no data sent). *Deletion request* → not applicable (nothing collected). |
| **Government app** | No |
| **Financial features** | None |
| **Health** | None |
| **Full-screen intent** (Android 14+ declaration) | Choose **Other** (the core function is learning to tell time, not an alarm clock). No pre-grant. A parent can allow it in Parents' corner → "Allow full-screen alarms". |
| **Exact alarm** | Nothing to declare: we use `SCHEDULE_EXACT_ALARM` (user-granted), not `USE_EXACT_ALARM` |
| **Foreground service** | Not used |

## 5. Store presence → Main store listing
**Short description (en, 77 chars):**
Learn to tell time! 12 fun clocks, minute-by-minute play, challenges & alarms.

**Full description (en):**
Clockaroo makes learning to tell time fun for children aged 4 to 8.

🕰️ 12 PLAYFUL CLOCKS
A wise owl whose eyes follow the minute hand, a cuckoo house whose bird pops out on the hour, a kitty with a swinging tail, a rocket, a fish tank, a teddy bear, a grandfather pendulum clock, a flower, a planet with no numbers and more. Half of them have a ticking seconds hand.

👆 MOVE THE HANDS, MINUTE BY MINUTE
Children drag the hour and minute hands one minute at a time, with a tick for every minute, a tock every five and a chime on the hour. The time is spoken aloud ("quarter past 3", "20 minutes to 5") and shown on a digital clock beside it.

🌅 MORNING OR NIGHT?
The sky changes with the clock, from sunrise to sunset and moon and stars, so AM and PM make sense.

🏆 7 CHALLENGES
Set the clock, read the clock, find the clock, my day, fix the broken clock, how long, and a speed round. Earn stars, collect stickers and unlock new clocks. A daily challenge brings bonus stars.

⏰ MY OWN ALARM
Kids set their own alarm on a real-looking alarm clock and pick a funny sound: a cuckoo bird, happy bells, a magic tune, boing boing or robot beeps.

🔢 ROMAN NUMERALS
Tap any number to see it in Roman numerals.

🌐 14 LANGUAGES
English, Hindi, Kannada, Tamil, Telugu, Bengali, Chinese, Spanish, Arabic, French, Portuguese, Russian, Japanese and German.

👪 FOR PARENTS
Age levels (4–5, 6, 7–8), progress and "tricky times", routine times, voice and sound settings, all behind a parent check.

🔒 SAFE FOR KIDS
No ads. No accounts. No data collected. Works offline.

Try everything free for 10 days, then unlock the full app with one purchase. No subscription.

**Hindi short description (optional translation):**
समय पढ़ना सीखो! 12 मज़ेदार घड़ियाँ, मिनट-दर-मिनट खेल, चुनौतियाँ और अलार्म।

**Graphics:**
| Asset | File / what to capture |
|---|---|
| App icon 512×512 | `store/play-icon-512.png` |
| Feature graphic 1024×500 | `store/feature-graphic-1024x500.png` |
| Phone screenshots (2–8, required) | Take them on your phone: (1) Home page, (2) Play screen with the Owl or Cuckoo clock, (3) Clock styles grid, (4) a challenge with the kangaroo, (5) the round-complete stars, (6) the alarm "Ring ring!" screen, (7) Real clock at night, (8) the language list |
| Tablet screenshots | Optional, but help for the Families/Teacher Approved badge |

**Categorisation:**
| Field | Value |
|---|---|
| App category | Education |
| Tags | Education, Kids, Learning, Clock |
| Contact email | your developer email |
| Website | optional |

## 6. Countries and rollout
- Production → Countries/regions → add India (and any others).
- After the internal test works, **Promote release** to Production → Send for review. The first review of an app for children usually takes a few days.

## 7. Each later update
1. Bump `versionCode` (now 5) and `versionName` in `app/build.gradle.kts`.
2. Build the signed AAB with the **same upload key**.
3. Upload it to a new release.
