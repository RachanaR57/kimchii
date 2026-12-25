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

## Data credits

The country and city suggestions come from [GeoNames](https://www.geonames.org/), licensed under
[CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). The bundled files in
`shared/src/commonMain/composeResources/files/` are built from the GeoNames `cities15000` and
`countryInfo` downloads by `tools/generate_places.py`.

## Font credits

[Bricolage Grotesque](https://github.com/ateliertriay/bricolage) (titles) and
[Figtree](https://github.com/erikdkennedy/figtree) (everything else) are bundled under the SIL Open Font
License. The licence texts are in `licenses/`.
