package pl.ninozaur.lists.smart

/** Shop sections. The order here is the default walk through a shop; the user can reorder. */
enum class Category {
  PRODUCE, BAKERY, MEAT, FISH, DAIRY, CHILLED, FROZEN, PANTRY, SPICES, BREAKFAST, SNACKS,
  DRINKS, ALCOHOL, HOUSEHOLD, PERSONAL, HEALTH, BABY, PETS, HOME, DIY, GARDEN, ELECTRONICS, OFFICE,
  CLOTHES, TOYS, AUTO, OTHER;

  companion object {
    fun of(name: String?): Category? = entries.firstOrNull { it.name == name }
  }
}
