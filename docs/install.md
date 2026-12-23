# Install and update the app

The phone must have Android 12 or a later version.

## Install the app for the first time

1. On the phone, open the **Releases** page of this repository.
2. Find the newest release.
3. Download the file that has the extension `.apk`.
4. Open the file.
5. If Android asks for permission to install apps from this source, give the permission.
6. Tap **Install**.
7. Open the app. It shows the list of widgets.
8. Tap the name of a widget and enter your data.
9. Go back to the list and tap **+** to add the widget to the Home screen.

## Update the app

The app looks for a new version each time you open it. If there is a new version, the app shows an update line at the top of the screen.

1. Tap the update line.
2. If Android asks for permission to install apps from this source, give the permission.
3. If the installation did not start, tap the update line again.
4. Tap **Update** in the Android window.

The update keeps your data.

**CAUTION: DO NOT REMOVE THE APP BEFORE AN UPDATE. ANDROID ERASES THE DATA OF AN APP WHEN YOU REMOVE IT.**

## How the update operates

The app reads the list of releases from GitHub. The app does not use a password or a token. For this reason, the repository must be public. If the repository is private, the app cannot find updates.

The app does these checks before the installation:

- The release is for the same app.
- The version is higher than the installed version.
- The file comes from this repository.
- The SHA-256 checksum of the file is correct.

Android then compares the signature of the file with the signature of the installed app. If the signatures are different, Android stops the installation.

## Change from version 1.0.0

Version 1.0.0 had the name "Mes actions" and contained only the share widgets. It cannot find the versions that have the name "Widgets".

1. Do not remove version 1.0.0.
2. Install the newest version. Use the procedure for the first installation.

Android replaces version 1.0.0 and keeps your data.
