# Make a new widget

Read the [data rules](data-rules.md) before you start.

A module contains one widget, or some widgets that use the same data. The app includes each module in `widgets/` automatically.

## Make the module

1. Make a folder in `widgets/`. Use only small letters and digits in its name, for example `widgets/weather`. Start the name with a letter.
2. In this folder, make the file `build.gradle` with this text:

```groovy
plugins { id "com.android.library" }
apply from: rootProject.file("gradle/widget.gradle")

android { namespace "io.github.jnbvnt.weather" }
```

## Write the widget

1. Put the manifest in `src/main/AndroidManifest.xml`. Write the full name of each class.
2. Put the Java code in `src/main/java/io/github/jnbvnt/weather/`.
3. Put the layouts and texts in `src/main/res/`.
4. For each widget, add one `AppWidgetProvider` and one file in `src/main/res/xml/`.
5. In the XML file, give the `android:description` of the widget.
6. If the widget has a settings screen, give its class in `android:configure`.
7. Use `widgets/stocks` as an example.

The app shows the name and the description of the new widget in its list. A tap on the name opens the settings screen.

## Prevent conflicts between modules

All the modules are in the same app. Obey these rules:

1. Start the name of each layout, text and XML file with the name of the module, for example `weather_main.xml`.
2. Use the colors, text styles and icons in `ui/`. Do not define them again.
3. Use one `SharedPreferences` file with the name of the module.
4. Use different job numbers in each module. The module `stocks` uses the numbers 1 and 2.

**CAUTION: DO NOT CHANGE THE CLASS NAME OF A WIDGET AFTER ITS FIRST RELEASE. ANDROID WILL REMOVE THE WIDGET FROM THE HOME SCREEN.**

## Do a check of the widget

1. Put the tests in `src/test/java/`. Use only fictitious data.
2. Push your work to a new branch.
3. Make sure that the **Check** workflow is successful.
4. Add the widget to the table in `README.md`.
5. [Release the version](release.md).
