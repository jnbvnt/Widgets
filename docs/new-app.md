# Make a new app

Read the [data rules](data-rules.md) before you start.

## Make the folder

1. Make a folder in `apps/`. Use only small letters and digits in its name, for example `apps/weather`. Start the name with a letter.
2. In this folder, make the file `version.txt`. Write `1.0.0` in it.
3. In this folder, make the file `build.gradle` with this text:

```groovy
plugins { id "com.android.application" }
apply from: rootProject.file("gradle/widget-app.gradle")

android {
    namespace "io.github.jnbvnt.weather"
    defaultConfig { applicationId "io.github.jnbvnt.weather" }
}
```

The build finds the new folder automatically.

**CAUTION: DO NOT CHANGE THE `applicationId` AFTER THE FIRST RELEASE. ANDROID WILL INSTALL THE APP AS A DIFFERENT APP, WITHOUT THE USER DATA.**

## Write the app

1. Put the manifest in `src/main/AndroidManifest.xml`.
2. Put the Java code in `src/main/java/`.
3. Put the layouts, colors and texts in `src/main/res/`.
4. For each widget, add one `AppWidgetProvider` and one file in `src/main/res/xml/`.
5. Use `apps/stocks` as an example.

## Connect the updates

1. Add a `TextView` for the update line to the layout of the main screen.
2. Add this line to `onCreate` of the main activity. Use the name of the folder as the last value.

```java
Updater.attach(this, findViewById(R.id.update), "weather");
```

**CAUTION: MAKE SURE THAT THE LAST VALUE IS THE SAME AS THE FOLDER NAME. IF IT IS DIFFERENT, THE APP CANNOT FIND ITS UPDATES.**

## Do a check of the app

1. Put the tests in `src/test/java/`. Use only fictitious data.
2. Push your work to a new branch.
3. Make sure that the **Check** workflow is successful.
4. Add the app to the table in `README.md`.
5. [Release the version](release.md).
