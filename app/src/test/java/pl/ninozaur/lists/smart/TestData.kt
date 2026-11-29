package pl.ninozaur.lists.smart

import java.io.File

/** Points the dictionary at the files the app ships (tests run in the app module's folder). */
object TestData {
  fun load() {
    Dictionary.source = { File("src/main/assets/products.txt").readText() to File("src/main/assets/brands.txt").readText() }
  }
}
