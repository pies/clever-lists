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

## Build

Build: `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew assembleDebug testDebugUnitTest`
Icon options: `design/icon` (not chosen yet; the launcher icon is a placeholder).

## License

MIT, see [LICENSE](LICENSE). The Morfologik word forms keep their own BSD license.
