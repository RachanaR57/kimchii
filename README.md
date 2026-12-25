# kimchii
Kimchii Memory App

## Building a release for the Play Store

The Play Store only accepts an app signed with your own key. Make the key once:

```bash
keytool -genkeypair -v -keystore kimchii-upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

It asks for a password and a few details about you, then writes `kimchii-upload.jks` into this
folder. Copy `keystore.properties.example` to `keystore.properties` and fill in the password.
Git ignores both files. Keep a backup of them outside this folder: every later update has to be
signed with the same key.

Then build the bundle to upload:

```bash
./gradlew :androidApp:bundleRelease
```

The result is `androidApp/build/outputs/bundle/release/androidApp-release.aab`. Before each
upload after the first, raise `versionCode` in `androidApp/build.gradle.kts` by one.

To try the release build on a phone or emulator first:

```bash
./gradlew :androidApp:assembleRelease
```

Without `keystore.properties` this is signed with the debug key, which is fine for trying it
out but is refused by the Play Store.

## Finding out about crashes

Kimchii has no crash-reporting library of its own. It relies on what the two stores collect,
so nothing extra is sent from people's phones and there is no extra account to look after.

**Android.** In the Play Console, open the app and go to *Android vitals*, then *Crashes and
ANRs*. Each crash shows the file and line it happened on. That works because the release
bundle carries the list that turns R8's shortened names back into the real ones
(`BUNDLE-METADATA/.../proguard.map` inside the `.aab`); there is nothing to upload separately.
When a bundle is uploaded to a testing track, Play also runs it on a few real devices and
lists any crash under *Pre-launch report*.

On upload, Play may warn that the bundle "contains native code" without debug symbols. That
is about two small libraries from Android itself (the database and drawing code), not
Kimchii's code, and can be ignored.

**iOS.** In Xcode, open *Window > Organizer > Crashes*. It lists crashes from TestFlight
testers and App Store users. For the entries to be readable, build the version you upload
with *Product > Archive*, which keeps the matching symbol files (dSYMs).

**What this does not give you.** Both stores only pass on crashes from people who agreed to
share diagnostics with developers, reports can take a day or more to show up, and they say
where the app crashed but not what the person was doing. If that turns out to be too little,
the next step is a library such as Sentry or Firebase Crashlytics, which would also need a
line in the privacy policy.

## Data credits

The country and city suggestions come from [GeoNames](https://www.geonames.org/), licensed under
[CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). The bundled files in
`shared/src/commonMain/composeResources/files/` are built from the GeoNames `cities15000` and
`countryInfo` downloads by `tools/generate_places.py`.

## Font credits

[Bricolage Grotesque](https://github.com/ateliertriay/bricolage) (titles) and
[Figtree](https://github.com/erikdkennedy/figtree) (everything else) are bundled under the SIL Open Font
License. The licence texts are in `licenses/`.
