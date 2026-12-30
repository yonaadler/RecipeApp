# Recipe Keeper

A personal Android app that turns recipe photos, web pages and YouTube videos into neatly formatted recipes, organized like a restaurant menu.

## How it works

- **Add** a recipe from photos of a cookbook page or handwritten note, a web link, a YouTube link, or pasted text. You can also share to the app from a browser, YouTube or your gallery.
- Claude turns the source into the app's standard format. You check and correct it before it is saved.
- **The menu** groups recipes by course and section. The courses and suggested sections are listed in [`Recipe.kt`](app/src/main/java/app/recipekeeper/data/Recipe.kt).

Reading a recipe uses your own [Claude API key](https://platform.claude.com/settings/keys), entered in the app's settings and stored encrypted on the phone. Everything else works without it.

For videos, the app opens the video's page in a small browser view, presses "Show transcript" ([`read_video.js`](app/src/main/res/raw/read_video.js)) and reads the text together with the description. If the recipe is only linked in the description, it follows that link. A change to YouTube's page can break the transcript step.

## Building

Open the project in Android Studio, or run:

```
./gradlew testDebugUnitTest          # tests on your computer
./gradlew connectedDebugAndroidTest  # tests on a phone or emulator
./gradlew assembleRelease            # the app itself
```

Release builds are signed when a `keystore.properties` file (never committed) gives `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. Updates install over an older version only when signed with the same key.

The fonts are Cormorant Garamond and Playfair Display SC, both under the SIL Open Font License.
