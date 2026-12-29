# SamGram

A third-party Telegram client for Android, forked from
[exteraGram](https://github.com/exteraSquad/exteraGram) (itself built on the
[official Telegram for Android sources](https://github.com/DrKLO/Telegram)).
SamGram keeps exteraGram's Python plugin system (full flavor) and adds features
ported natively from plugins, plus AyuGram-inspired ghost mode and
deleted/edited message history.

SamGram is not exteraGram and is not endorsed by its authors.

## Native features added in SamGram

- Download speed & ETA in the download progress label
- Delete own messages (whole chat, count + confirm, chunked)
- Navigation drawer background image/video
- Long-press media peek in shared media
- LiteGram-style UI declutter toggles (41)
- NoForwardLimit-style selection cap lift, chunked delete/forward,
  forward-all-messages (restricted content is **not** bypassed)
- AMLL TTML and Karalyr lyrics providers (opt-in)
- Player skins: Glass and LastWave (full player + mini player)
- Liquid-glass chat header preset
- Ghost mode: hide online, typing/recording, read receipts, story views
  (each toggleable, default off)
- Deleted/edited message history with viewer (local only, default off)

## Credits

- [exteraGram](https://github.com/exteraSquad/exteraGram) — base client,
  plugin system, glass engine, lyrics stack
- Plugin authors whose work was ported natively:
  @Nedomyzekant (Download Speed & ETA), Raqib and @bleizix (Own Messages
  Deleter), @ka1Plugins (NavDrawerBackground), Raqib and @lunaref
  (iPhonePeek), @nonPlugins and @wepinek (LiteGram), @zwylair
  (NoForwardLimit), @idkwhatlhavetodotobewithyou and @meeownnews
  (Lyrics Sources), @itsRin and @rPlugin (iOS Experience preset),
  Raqib / @op_raqib (Player Skins)
- AyuGram — inspiration for ghost mode and message history
- [Telegram for Android](https://github.com/DrKLO/Telegram),
  [Catogram](https://github.com/Catogram/Catogram),
  [Nekogram](https://gitlab.com/Nekogram/Nekogram),
  [OwlGram](https://github.com/OwlGramDev/OwlGram)

## Building

### Requirements

- JDK 17
- Android SDK (compileSdk 37, targetSdk 36, build-tools 36.0.0) and
  NDK 29.0.14206865
- Python 3.11 for the `full` flavor, on `PATH` as `python3.11` or set as
  `python.build` in `local.properties`

### Steps

1. Clone with submodules:
   ```bash
   git clone --recursive --shallow-submodules https://github.com/opraqib/SamGram.git
   ```
2. Create `API_KEYS` in the repository root with your own keys
   (get `APP_ID`/`APP_HASH` at <https://core.telegram.org/api/obtaining_api_id>,
   a Maps key in the Google Cloud console). Do not ship builds with
   someone else's keys:
   ```
   APP_ID = 123456
   APP_HASH = "abcdef0123456789abcdef0123456789"
   MAPS_V2_API = your-google-maps-key
   SIGNING_KEY_STORE_PASSWORD = your-keystore-password
   SIGNING_KEY_ALIAS = key-alias
   SIGNING_KEY_PASSWORD = your-key-password
   ```
   Without `API_KEYS`, placeholder keys are used so the project still
   configures; such builds are for compile testing only.
3. Generate a signing key and save it as `TMessagesProj/config/samgram.jks`.
   Without it, builds fall back to debug signing (testing only; cannot
   update a properly signed install).
4. Replace `TMessagesProj/google-services.json` with your own Firebase
   project config for `com.samgram.messenger` before distributing.
5. Build:
   ```bash
   ./gradlew :TMessagesProj:assembleFullArm64Release
   ```
   The APK appears in `TMessagesProj/build/outputs/apk/`.

### CI

`.github/workflows/build.yml` builds `assembleFullArm64Release` on push to
`samgram-features`/`main` or manual dispatch, and uploads the APK as an
artifact. It works with no secrets (placeholder keys, debug signing). For
real builds set these Actions secrets: `SAMGRAM_API_ID`,
`SAMGRAM_API_HASH`, `SAMGRAM_MAPS_API_KEY`, `SAMGRAM_KEYSTORE_BASE64`
(base64 of `samgram.jks`), `SAMGRAM_KEYSTORE_PASSWORD`,
`SAMGRAM_KEY_ALIAS`, `SAMGRAM_KEY_PASSWORD`.

## License

[GNU General Public License v3.0 or later](LICENSE), with
[additional terms](ADDITIONAL_TERMS.md) about attribution and the use of
the exteraGram name and logo. SamGram is based on exteraGram:
<https://github.com/exteraSquad/exteraGram>
