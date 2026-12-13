# Signing the installers

`./gradlew :app:package` makes installers that are **not signed**. They install, but each system warns first: macOS
will not open the app until a person allows it in System Settings, and Windows SmartScreen warns about an unknown
publisher. Signing removes the warnings. It needs keys and accounts that are a person's: nothing here is automated, and
the build never reads them.

The build leaves what the steps below need in `app/build/installer/`: `image/` (the app as installed, from
`./gradlew :app:appImage`), `runtime/` and `input/`.

## macOS: sign and notarize

You need an Apple Developer account and a **Developer ID Application** certificate in your login keychain.

1. Make the app image: `./gradlew :app:appImage`.
2. Sign the app image, then make the `.dmg` from it, signed too, with jpackage (from the JDK of `-Pjdk`):

   ```sh
   key="Developer ID Application: Your Name (TEAMID)"
   jpackage --type app-image --app-image "app/build/installer/image/My App.app" \
     --mac-sign --mac-signing-key-user-name "$key"
   jpackage --type dmg --app-image "app/build/installer/image/My App.app" --dest app/build/installer/signed \
     --mac-sign --mac-signing-key-user-name "$key"
   ```

   jpackage signs the runtime, JavaFX's native libraries, the launcher and the app, with the hardened runtime.
3. Notarize it, then staple the ticket so it opens offline:

   ```sh
   xcrun notarytool submit "app/build/installer/signed/My App-1.0.0.dmg" --keychain-profile <profile> --wait
   xcrun stapler staple "app/build/installer/signed/My App-1.0.0.dmg"
   ```

   `<profile>` is one you stored once with `xcrun notarytool store-credentials`.

## Windows: sign the .msi

You need a code signing certificate (from a certificate authority, or a cloud signing service) and `signtool`, from the
Windows SDK.

```bat
signtool sign /fd SHA256 /tr http://timestamp.digicert.com /td SHA256 /n "Your Name" "app\build\installer\msi\My App-1.0.0.msi"
```

To sign the app's launcher too, sign `app\build\installer\image\My App\My App.exe` first, then make the `.msi` from that
image with `jpackage --type msi --app-image "app\build\installer\image\My App"` and sign the `.msi`.

## Linux: sign the packages, or the repository

Packages are usually trusted through the repository that serves them, signed with your GPG key. To sign the files
themselves: `rpm --addsign my-app-1.0.0-1.x86_64.rpm` (with `%_gpg_name` in `~/.rpmmacros`), and `debsigs` or
`dpkg-sig` for the `.deb`.

## Never

- Keys, certificates, passwords or profiles in this repository, in `gradle.properties` or in CI logs.
- A signing step in the build that reads them: a person signs, from their own machine or their own CI secrets.
