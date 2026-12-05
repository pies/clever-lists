# Clever Lists

Android shopping and to-do lists, in Polish and English.

- Shopping items are sorted into shop sections (fruit & veg, bakery, dairy, frozen…) from a
  built-in PL/EN product dictionary (`smart/Dictionary.kt`), with stem matching for unlisted word
  forms. A section picked by hand is remembered for that product.
- Typed or dictated text is split into items with amounts: "mleko dwa kilo jabłek chleb razowy"
  → Mleko | Jabłka 2 kg | Chleb razowy (`smart/ItemParser.kt`).
- Voice listens continuously until Done; each phrase is added as it's recognised. One undo for all.
- Section order is set in Settings to match your shop.

## Credits

- Polish word forms in the product dictionary come from the [Morfologik](https://github.com/morfologik/morfologik-stemming)
  Polish dictionary, © 2016 Marcin Miłkowski, BSD license (`app/src/main/assets/products.LICENSE.txt`).
- Store names and logos are trademarks of their owners. They are shown only so you can recognise the store.

## Store reminders and permissions

- **Microphone:** only while you dictate. Speech is recognised by the phone's speech service.
- **Location:** when you tick items, the app can ask which store you're in and remember the place.
  Store reminders (what to buy when you're at a remembered store) are off until you turn them on in
  Settings, which then asks for location "Allow all the time" and notifications.
- Your lists and places stay on the phone. The app has no internet access.
- Starter stores (with their logos) are the biggest chains in Poland, the UK and the US; elsewhere you
  add your own.

## Build

You need JDK 21 and the Android SDK (API level 37).

```sh
./gradlew assembleDebug testDebugUnitTest
adb install app/build/outputs/apk/debug/app-debug.apk
```

The product dictionary is `app/src/main/assets/products.txt`; `tools/dictionary/merge.py` rebuilds it
(it needs Java 21: `java` on the PATH, or `JAVA_HOME`).

## License

MIT, see [LICENSE](LICENSE). The Morfologik word forms keep their own BSD license.
