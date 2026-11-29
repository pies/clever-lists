package pl.ninozaur.lists.smart

/** Units an amount can be in. Spoken forms are normalised (see [norm]). */
enum class Measure(val pl: String, val en: String, vararg val spoken: String) {
  KG("kg", "kg", "kg", "kilo", "kilos", "kilogram", "kilograma", "kilogramy", "kilogramow", "kilograms"),
  DAG("dag", "dag", "dag", "dkg", "deko", "deka", "dekagram", "dekagramy", "dekagramow", "dekagrama"),
  G("g", "g", "g", "gr", "gram", "grama", "gramy", "gramow", "grams", "gramme", "grammes"),
  L("l", "l", "l", "litr", "litra", "litry", "litrow", "liter", "liters", "litre", "litres"),
  ML("ml", "ml", "ml", "mililitr", "mililitry", "mililitrow", "milliliter", "milliliters", "millilitre", "millilitres"),
  LB("lb", "lb", "lb", "lbs", "pound", "pounds", "funt", "funty", "funtow"),
  OZ("oz", "oz", "oz", "ounce", "ounces", "uncja", "uncje", "uncji"),
  PIECE("szt.", "pcs", "szt", "sztuka", "sztuki", "sztuk", "sztuke", "piece", "pieces", "pcs"),
  PACK("opak.", "pack", "opak", "opakowanie", "opakowania", "opakowan", "paczka", "paczki", "paczek", "paczke",
    "pack", "packs", "package", "packages", "packet", "packets"),
  BOTTLE("but.", "btl", "butelka", "butelki", "butelek", "butelke", "bottle", "bottles"),
  CAN("puszka", "can", "puszka", "puszki", "puszek", "puszke", "can", "cans", "tin", "tins"),
  JAR("słoik", "jar", "sloik", "sloiki", "sloikow", "sloika", "jar", "jars"),
  BOX("karton", "box", "karton", "kartony", "kartonow", "pudelko", "pudelka", "pudelek", "box", "boxes", "carton", "cartons"),
  BAG("torebka", "bag", "torebka", "torebki", "torebek", "torebke", "worek", "worki", "workow", "bag", "bags"),
  LOAF("bochenek", "loaf", "bochenek", "bochenki", "bochenkow", "loaf", "loaves"),
  BUNCH("pęczek", "bunch", "peczek", "peczki", "peczkow", "bunch", "bunches");

  fun label(polish: Boolean) = if (polish) pl else en

  companion object {
    private val bySpoken = entries.flatMap { u -> u.spoken.map { it to u } }.toMap()
    fun fromSpoken(normalised: String): Measure? = bySpoken[normalised]
    fun of(name: String?): Measure? = entries.firstOrNull { it.name == name }
  }
}
