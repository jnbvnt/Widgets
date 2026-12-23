# Release a version

The **Release** workflow starts after each push to the `main` branch. It releases each app that has a new version number. It does not release the other apps again.

## Prepare the signing key

Do this procedure one time only. All the apps use the same key.

**WARNING: KEEP THE SIGNING KEY AND ITS PASSWORD SECRET. A PERSON WHO HAS THEM CAN MAKE A FALSE UPDATE THAT YOUR PHONE ACCEPTS.**

**CAUTION: KEEP A COPY OF THE KEY AND THE PASSWORD IN A SAFE LOCATION. IF YOU LOSE THEM, YOU CANNOT UPDATE THE INSTALLED APPS.**

1. In the repository on GitHub, open **Settings**.
2. Open **Secrets and variables**, then **Actions**.
3. Add the secret `SIGNING_KEY_BASE64`. Its value is the PKCS12 key file in Base64 on one line. The alias of the key is `widgets`.
4. Add the secret `SIGNING_PASSWORD`. Its value is the password of the key file.

## Release a new version

1. Open the file `version.txt` in the folder of the app.
2. Increase the version number. Use three numbers, for example `1.2.0`.
3. Merge the change into the `main` branch.
4. Open the **Actions** tab.
5. Make sure that the **Release** workflow is successful.

The release has the tag `stocks-v1.2.0` and the file `stocks-1.2.0.apk`. The installed apps find the new version automatically.

**CAUTION: DO NOT CHANGE THE NAME OF A TAG OR A FILE. THE INSTALLED APPS USE THESE NAMES TO FIND THE UPDATES.**

## Correct a bad release

An installed app does not go back to an older version.

1. Delete the bad release on GitHub. Phones that do not have it will not find it.
2. Correct the error.
3. Release a higher version number.
