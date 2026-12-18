# Nálada – release signing and versioning

How a build becomes something Google Play accepts. Written for the founder; the commands are for Windows PowerShell
and assume Android Studio is installed (its JDK has `keytool`). Code side: `app/build.gradle.kts` (signing block),
`.github/workflows/release.yml` (signed bundle on tags).

## Keys: who holds what

- **App signing key:** Google holds it (Play App Signing, the default for new apps). Play re-signs every bundle with it
  before it reaches phones. You never see it and cannot lose it.
- **Upload key:** yours. It only proves to Play that an upload comes from you. If it is lost or leaked, Play can
  reset it (see below), so losing it is an inconvenience, not the end of the app.
- **Debug key:** Android Studio's own key in `%USERPROFILE%\.android\debug.keystore`. Fine for test installs on your
  phone; Play rejects anything signed with it.

## 1. Create the upload key (once)

```powershell
& "$env:ProgramFiles\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v `
  -keystore "$env:USERPROFILE\nalada-upload.jks" -alias nalada-upload `
  -keyalg RSA -keysize 4096 -validity 10000
```

`keytool` asks for a keystore password and your name; use a long password from your password manager. 10,000 days is
about 27 years. Keep the file **outside the repo** (the repo's `.gitignore` also blocks `*.jks`, `*.keystore` and
`keystore.properties`, as a safety net).

## 2. Back it up (twice), before the first upload

1. **Password manager:** a secure note with the keystore as base64, the alias and the password(s).
   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("$env:USERPROFILE\nalada-upload.jks")) | Set-Clipboard
   ```
2. **Offline:** the `.jks` file on an encrypted USB stick (BitLocker To Go is free on Windows), kept somewhere
   other than the laptop.

## 3. Sign builds on your PC

Create `keystore.properties` in the repo root (it is gitignored, never commit it):

```properties
storeFile=C:/Users/<you>/nalada-upload.jks
storePassword=...
keyAlias=nalada-upload
keyPassword=...
```

Then `.\gradlew.bat bundleRelease` writes a signed `app\build\outputs\bundle\release\app-release.aab`, ready for Play.
Without `keystore.properties` (and without the environment variables below) release builds stay unsigned, exactly as
before.

The same four values can come from environment variables instead: `NALADA_KEYSTORE` (path), `NALADA_STORE_PW`,
`NALADA_KEY_ALIAS`, `NALADA_KEY_PW`. CI uses those.

**Your phone:** the copy of Nálada on it today is signed with the debug key. Android refuses to update it with a build
signed by the upload key, so installing an upload-signed APK means uninstalling first, which deletes the app's data.
Export a backup in Nastavení › Záloha before you do that, then import it afterwards. Builds installed from Play are
signed with Google's app signing key, which is different again: the same applies when you switch from a sideloaded
build to the Play one.

## 4. Sign builds in GitHub Actions (optional)

`release.yml` builds and checks a signed bundle whenever a tag starting with `v` is pushed. Add four repository
secrets (GitHub › Settings › Secrets and variables › Actions):

| Secret | Value |
|---|---|
| `NALADA_KEYSTORE_B64` | the base64 text from step 2.1 |
| `NALADA_STORE_PW` | keystore password |
| `NALADA_KEY_ALIAS` | `nalada-upload` |
| `NALADA_KEY_PW` | key password (the same as the keystore password unless you chose another) |

Then tag and push, for example `git tag v1.7.0-ct1` and `git push origin v1.7.0-ct1`. The signed `.aab` appears
under the workflow run's Artifacts. The workflow also fails if the release manifest asks for INTERNET.

## Versioning

- `versionCode` is one integer that only goes up: **+1 for every upload to any track**, internal testing included.
  Play refuses a code it has already seen.
- `versionName`: `1.7.0` for the first closed-test upload (versionCode 6), then `1.7.1`, `1.7.2`… for closed-test
  updates, `1.8.0` for the launch build.
- Tag each upload `v<versionName>-ct<n>` during the closed test (e.g. `v1.7.0-ct1`), plain `v1.8.0` for production,
  and add a one-line changelog to the README's version section.

## Release flow

1. Bump `versionCode` (and `versionName`) in `app/build.gradle.kts`; commit; merge to `main`.
2. Build the signed bundle (step 3 or 4).
3. Upload it to **internal testing** first and read the pre-launch report (crashes, accessibility, screenshots).
4. Promote the same build to the **closed test**.
5. Before any upload, check: `ReleaseConfigTest.theShippedValuesAreReal` is not ignored (real privacy URL and
   email), unit tests pass, and the merged release manifest has no INTERNET permission.

## If the upload key is lost or leaked

The app is not lost: Google still holds the app signing key.

1. Create a new upload key (step 1, with a new file name).
2. Export its certificate:
   ```powershell
   & "$env:ProgramFiles\Android\Android Studio\jbr\bin\keytool.exe" -export -rfc `
     -keystore "$env:USERPROFILE\nalada-upload-2.jks" -alias nalada-upload -file upload_certificate.pem
   ```
3. As the account owner, in Play Console open the app › **Test and release › App integrity › App signing** and
   request an **upload key reset**, attaching `upload_certificate.pem`. Menu names change from time to time; Play
   Help's page "Use Play App Signing" has the current path.
4. Google confirms by email. The new key works only after a waiting period that Google sets (Play Help gives the
   current wait); until then keep uploading nothing, or use the old key if you still have it.
5. Update the backups, `keystore.properties` and the GitHub secrets with the new key.
