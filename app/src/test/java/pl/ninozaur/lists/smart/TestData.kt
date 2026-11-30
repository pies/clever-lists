package pl.ninozaur.lists.smart

import java.io.File

/** Points the dictionary at the files the app ships (tests run in the app module's folder). */
object TestData {
  fun load() {
    Dictionary.source = { name -> File("src/main/assets/$name").takeIf { it.exists() }?.readText() }
  }
}
