package pl.ninozaur.lists.smart

/**
 * Built-in products: one line each, "Polish forms | English forms", forms separated by commas.
 * The first form on each side is how the product is written on the list; the others are how it
 * is said ("dwa kilo jabłek" → "Jabłka"). Words that are not here are matched by their stem.
 */
private val DATA: Map<Category, String> = mapOf(
  Category.PRODUCE to """
    jabłka, jabłko, jabłek, jabłkami | apples, apple
    gruszki, gruszka, gruszek, gruszkę | pears, pear
    banany, banan, bananów, banana | bananas, banana
    pomarańcze, pomarańcza, pomarańczy, pomarańczę | oranges, orange
    mandarynki, mandarynka, mandarynek | tangerines, tangerine, mandarins, mandarin, clementines, clementine
    cytryny, cytryna, cytryn, cytrynę | lemons, lemon
    limonki, limonka, limonek, limonkę | limes, lime
    grejpfrut, grejpfruty, grejpfrutów, grejpfruta | grapefruit, grapefruits
    winogrona, winogron, winogrono | grapes, grape
    truskawki, truskawka, truskawek | strawberries, strawberry
    maliny, malina, malin | raspberries, raspberry
    borówki, borówka, borówek, jagody, jagoda, jagód | blueberries, blueberry
    jeżyny, jeżyna, jeżyn | blackberries, blackberry
    wiśnie, wiśnia, wiśni, czereśnie, czereśnia, czereśni | cherries, cherry
    śliwki, śliwka, śliwek | plums, plum
    brzoskwinie, brzoskwinia, brzoskwiń | peaches, peach
    nektarynki, nektarynka, nektarynek | nectarines, nectarine
    morele, morela, moreli | apricots, apricot
    arbuz, arbuza, arbuzy | watermelon, watermelons
    melon, melona, melony | melon, melons
    ananas, ananasa, ananasy | pineapple, pineapples
    mango | mango, mangoes, mangos
    kiwi | kiwi, kiwis
    awokado | avocado, avocados
    granat, granaty | pomegranate, pomegranates
    ziemniaki, ziemniak, ziemniaków, kartofle, kartofli, młode ziemniaki | potatoes, potato
    bataty, batat, batatów | sweet potatoes, sweet potato
    marchew, marchewka, marchewki, marchewek, marchwi | carrots, carrot
    pietruszka, pietruszki, pietruszkę, natka pietruszki, natka, natki | parsley, parsnip, parsnips
    seler, selera, selery, seler naciowy | celery, celeriac
    buraki, burak, buraków, buraczki | beetroot, beetroots, beets, beet
    cebula, cebule, cebuli, cebulę, cebulka, cebulki | onions, onion
    czerwona cebula, czerwonej cebuli | red onion, red onions
    dymka, dymki, szczypior | spring onions, spring onion, scallions, scallion, green onions
    szczypiorek, szczypiorku | chives
    czosnek, czosnku, główka czosnku | garlic
    por, pory, pora, porów | leeks, leek
    pomidory, pomidor, pomidorów, pomidora, pomidorki, pomidorki koktajlowe | tomatoes, tomato, cherry tomatoes
    ogórki, ogórek, ogórków, ogórka | cucumbers, cucumber
    papryka, papryki, paprykę, papryk | peppers, pepper, bell peppers, bell pepper
    cukinia, cukinie, cukinii, cukinię | courgettes, courgette, zucchini, zucchinis
    bakłażan, bakłażany, bakłażana | aubergine, aubergines, eggplant, eggplants
    dynia, dyni, dynię | pumpkin, squash, butternut squash
    sałata, sałaty, sałatę, sałatka lodowa, sałata lodowa, rukola, rukoli, roszponka, roszponki | lettuce, salad leaves, rocket, arugula
    szpinak, szpinaku | spinach
    kapusta, kapusty, kapustę, kapusta pekińska, kapusty pekińskiej | cabbage, chinese cabbage
    brokuły, brokuł, brokułów, brokuła | broccoli
    kalafior, kalafiora, kalafiory | cauliflower, cauliflowers
    brukselka, brukselki | brussels sprouts, sprouts
    jarmuż, jarmużu | kale
    fasolka szparagowa, fasolki szparagowej | green beans
    szparagi, szparag, szparagów | asparagus
    groszek cukrowy | sugar snap peas, mangetout
    kukurydza, kukurydzy, kolby kukurydzy | corn on the cob, sweet corn
    rzodkiewki, rzodkiewka, rzodkiewek | radishes, radish
    koper, koperek, koperku, kopru | dill
    bazylia, bazylii, bazylię | basil
    kolendra, kolendry | coriander, cilantro
    mięta, mięty | mint
    imbir, imbiru | ginger
    pieczarki, pieczarka, pieczarek, grzyby, grzybów, boczniaki | mushrooms, mushroom
    kiełki, kiełków | bean sprouts
    owoce, owoców | fruit, fruits
    warzywa, warzyw | vegetables, veg, veggies
  """,
  Category.BAKERY to """
    chleb, chleba, chlebek, chlebka, chleb razowy, chleb żytni, chleb tostowy | bread, loaf, toast bread, sourdough, rye bread
    bułki, bułka, bułek, bułkę, bułeczki, kajzerki, kajzerka, grahamki, grahamka | rolls, roll, bread rolls, buns, bun
    bagietka, bagietki, bagietkę, bagietek | baguette, baguettes
    rogaliki, rogalik, rogalików, croissanty, croissant | croissants, croissant
    pączki, pączek, pączków | doughnuts, doughnut, donuts, donut
    drożdżówki, drożdżówka, drożdżówek | sweet buns, sweet bun
    ciasto, ciasta, ciastko, ciastka, ciastek, sernik, szarlotka, babka | cake, cakes, pastry, pastries, cheesecake
    tortille, tortilla, tortilli, wrapy, wrap | tortillas, tortilla, wraps, wrap
    pita, pity, chlebek pita | pitta, pita, pita bread
    bajgle, bajgiel, bajgli | bagels, bagel
    bułka tarta, bułki tartej | breadcrumbs
  """,
  Category.MEAT to """
    kurczak, kurczaka, kurczaki, kurczakiem | chicken, chickens, whole chicken
    pierś z kurczaka, piersi z kurczaka, filet z kurczaka, filety z kurczaka, pierś, piersi | chicken breast, chicken breasts, chicken fillets, chicken fillet
    udka, udko, udek, udka z kurczaka, podudzia | chicken thighs, chicken legs, drumsticks
    skrzydełka, skrzydełek | chicken wings, wings
    indyk, indyka | turkey, turkey breast
    mięso mielone, mielone, mielonego, mielonej | mince, minced meat, ground beef, ground meat
    wołowina, wołowiny, wołowinę, stek, steki, steków | beef, steak, steaks
    wieprzowina, wieprzowiny, wieprzowinę, schab, schabu, karkówka, karkówki, łopatka, łopatki, żeberka, żeberek | pork, pork chops, ribs, spare ribs
    cielęcina, cielęciny | veal
    jagnięcina, jagnięciny | lamb
    kaczka, kaczki, kaczkę | duck
    boczek, boczku | bacon
    szynka, szynki, szynkę, szyneczka | ham
    kiełbasa, kiełbasy, kiełbasę, kiełbaski, kiełbasek | sausage, sausages
    parówki, parówka, parówek | hot dogs, frankfurters, wieners
    salami | salami, pepperoni
    wędlina, wędliny, wędlin, polędwica, polędwicy | cold cuts, deli meat, sliced meat
    kabanosy, kabanos, kabanosów | kabanos, meat sticks
    pasztet, pasztetu | pâté, pate, liver pate
    mięso, mięsa | meat
    wątróbka, wątróbki | liver
  """,
  Category.FISH to """
    ryba, ryby, rybę, ryb | fish
    łosoś, łososia, łososie, łosoś wędzony | salmon, smoked salmon
    dorsz, dorsza | cod
    tuńczyk, tuńczyka | tuna
    makrela, makreli, makrelę | mackerel
    śledź, śledzie, śledzia, śledzi | herring
    pstrąg, pstrąga | trout
    mintaj, mintaja | pollock
    krewetki, krewetka, krewetek | prawns, shrimp
    owoce morza | seafood
    paluszki rybne, paluszków rybnych | fish fingers, fish sticks
    paluszki krabowe | crab sticks, surimi
    kawior, kawioru | caviar
  """,
  Category.DAIRY to """
    mleko, mleka, mlekiem | milk
    mleko owsiane, mleka owsianego, napój owsiany, mleko roślinne, mleko sojowe, mleko migdałowe | oat milk, soy milk, almond milk, plant milk
    jajka, jajko, jajek, jaja, jajo, jaj | eggs, egg
    masło, masła, masełko | butter
    margaryna, margaryny | margarine, spread
    ser, sera, sery, serów, ser żółty, sera żółtego, gouda, goudy, cheddar, edamski | cheese, cheddar, gouda
    mozzarella, mozzarelli, mozarella | mozzarella
    parmezan, parmezanu | parmesan
    feta, fety | feta
    twaróg, twarogu, ser biały, sera białego | quark, cottage cheese, curd cheese
    serek, serka, serki, serek wiejski, serek homogenizowany, serek kremowy, mascarpone | cream cheese, mascarpone, soft cheese
    jogurt, jogurtu, jogurty, jogurtów, jogurt naturalny, jogurt grecki | yogurt, yoghurt, yogurts, greek yogurt
    kefir, kefiru, kefiry | kefir
    maślanka, maślanki | buttermilk
    śmietana, śmietany, śmietanę, śmietanka, śmietanki | cream, sour cream, double cream, whipping cream
    budyń, budyniu, deser mleczny | pudding, custard
  """,
  Category.CHILLED to """
    hummus, hummusu | hummus
    tofu | tofu
    pierogi, pierogów | pierogi, dumplings
    sałatka, sałatki | salad, coleslaw
    gotowe danie, gotowe dania | ready meal, ready meals
    świeży makaron, świeżego makaronu | fresh pasta
    ciasto francuskie, ciasta francuskiego, ciasto na pizzę | puff pastry, pizza dough
    drożdże, drożdży | yeast
  """,
  Category.FROZEN to """
    lody, lodów | ice cream, ice lollies
    mrożonki, mrożonek | frozen food
    pizza mrożona, mrożona pizza | frozen pizza
    frytki, frytek | chips, fries, french fries
    groszek, groszku | peas, frozen peas
    mieszanka warzywna, warzywa mrożone, mrożone warzywa | frozen vegetables, frozen veg
    lód, kostki lodu | ice, ice cubes
  """,
  Category.PANTRY to """
    makaron, makaronu, makarony, spaghetti, penne, świderki, kokardki | pasta, spaghetti, penne, noodles
    ryż, ryżu | rice
    kasza, kaszy, kaszę, kasza gryczana, kaszy gryczanej, kasza jaglana, kuskus, kuskusu, bulgur, bulguru, komosa | buckwheat, couscous, bulgur, quinoa, groats, millet
    mąka, mąki, mąkę | flour
    cukier, cukru, cukier puder | sugar, icing sugar
    olej, oleju, olej rzepakowy, oliwa, oliwy, oliwa z oliwek | oil, olive oil, vegetable oil, rapeseed oil
    ocet, octu | vinegar
    fasola, fasoli, fasolę, ciecierzyca, ciecierzycy, soczewica, soczewicy | beans, chickpeas, lentils
    pomidory z puszki, pomidory w puszce, passata, przecier pomidorowy, koncentrat pomidorowy | canned tomatoes, chopped tomatoes, passata, tomato puree, tomato paste
    kukurydza konserwowa, kukurydza z puszki | canned corn, sweetcorn
    tuńczyk w puszce, tuńczyk z puszki | canned tuna, tinned tuna
    konserwa, konserwy | canned food, tinned food
    oliwki, oliwek | olives
    ogórki konserwowe, ogórki kiszone, ogórków kiszonych, kiszone ogórki | pickles, gherkins
    zupa, zupy, zupkę, zupki chińskie | soup, instant noodles
    bulion, bulionu, kostki rosołowe, kostka rosołowa | stock, stock cubes, broth
    proszek do pieczenia, soda oczyszczona, sody | baking powder, baking soda
    kakao | cocoa, cocoa powder
    orzechy, orzechów, migdały, migdałów, orzeszki, orzeszków, nerkowce, pestki dyni, słonecznik, słonecznika | nuts, almonds, peanuts, walnuts, cashews, seeds
    rodzynki, rodzynek, suszone owoce, daktyle, żurawina suszona | raisins, dried fruit, dates
    mleko kokosowe, mleczko kokosowe | coconut milk
  """,
  Category.SPICES to """
    sól, soli | salt
    pieprz, pieprzu | black pepper, ground pepper
    przyprawy, przyprawa, przypraw | spices, spice, seasoning, herbs
    papryka słodka, papryka wędzona, chili, chilli | paprika, chili powder, chilli flakes
    cynamon, cynamonu | cinnamon
    oregano | oregano
    curry | curry powder
    ketchup, ketchupu, keczup | ketchup, tomato ketchup
    musztarda, musztardy, musztardę | mustard
    majonez, majonezu | mayonnaise, mayo
    sos, sosu, sosy, sos sojowy, sosu sojowego, sos pomidorowy, pesto | sauce, soy sauce, pesto, pasta sauce, hot sauce
    chrzan, chrzanu | horseradish
    cukier wanilinowy, wanilia | vanilla sugar, vanilla, vanilla extract
  """,
  Category.BREAKFAST to """
    płatki, płatków, płatki owsiane, płatków owsianych, płatki kukurydziane, owsianka, musli, granola | cereal, cereals, oats, porridge, porridge oats, cornflakes, muesli, granola
    dżem, dżemu, konfitura, konfitury | jam, jelly, marmalade
    miód, miodu | honey
    nutella, krem czekoladowy | nutella, chocolate spread
    masło orzechowe, masła orzechowego | peanut butter
    kawa, kawy, kawę, kawa mielona, kawa ziarnista, kawa rozpuszczalna, kapsułki, kapsułek | coffee, ground coffee, coffee beans, instant coffee, coffee pods
    herbata, herbaty, herbatę, herbatka, herbata zielona, herbata owocowa | tea, tea bags, green tea
    syrop klonowy | maple syrup
  """,
  Category.SNACKS to """
    czekolada, czekolady, czekoladę, czekoladki, czekoladek | chocolate, chocolates
    słodycze, słodyczy, cukierki, cukierków, żelki, żelków, lizaki | sweets, candy, candies, gummies
    batony, baton, batonów, batonik, batoniki | chocolate bars, cereal bars, snack bars, bar, bars
    chipsy, chipsów, chrupki, chrupek, nachosy | crisps, potato chips, tortilla chips, nachos
    paluszki, paluszków, krakersy, krakersów, precle | pretzels, crackers, breadsticks
    popcorn, popcornu | popcorn
    herbatniki, herbatników, wafelki, wafle, wafli, wafle ryżowe | biscuits, cookies, wafers, rice cakes
    przekąski, przekąsek | snacks
  """,
  Category.DRINKS to """
    woda, wody, wodę, woda mineralna, woda gazowana, woda niegazowana | water, sparkling water, still water, mineral water
    sok, soku, soki, soków, sok pomarańczowy, sok jabłkowy | juice, orange juice, apple juice
    cola, coli, colę, pepsi, fanta, sprite | cola, coke, pepsi, lemonade, soda, fizzy drinks
    napój, napoju, napoje, napojów, napój gazowany | drink, drinks, soft drinks
    lemoniada, lemoniady | lemonade
    energetyk, energetyki, energetyków, red bull | energy drink, energy drinks
    syrop, syropu | squash, cordial, syrup
    izotonik, izotoniki | sports drink
  """,
  Category.ALCOHOL to """
    piwo, piwa, piw | beer, beers, lager, ale
    wino, wina, win, wino czerwone, wino białe, prosecco, szampan | wine, red wine, white wine, prosecco, champagne
    wódka, wódki, wódkę | vodka
    whisky, whiskey | whisky, whiskey
    gin, ginu, rum, rumu | gin, rum
    cydr, cydru | cider
    nalewka, likier | liqueur
  """,
  Category.HOUSEHOLD to """
    papier toaletowy, papieru toaletowego, papier | toilet paper, toilet roll, loo roll
    ręczniki papierowe, ręcznik papierowy, ręczników papierowych | paper towels, kitchen roll
    chusteczki, chusteczek, chusteczki higieniczne | tissues
    płyn do naczyń, płynu do naczyń | washing up liquid, dish soap
    tabletki do zmywarki, kapsułki do zmywarki, sól do zmywarki | dishwasher tablets, dishwasher pods
    proszek do prania, proszku do prania, płyn do prania, kapsułki do prania | laundry detergent, washing powder, washing liquid, laundry pods
    płyn do płukania, płynu do płukania | fabric softener, conditioner
    gąbki, gąbka, gąbek, zmywaki, ściereczki, ścierki | sponges, sponge, cloths
    worki na śmieci, worków na śmieci, worki | bin bags, trash bags, garbage bags
    folia aluminiowa, folia spożywcza, papier do pieczenia, woreczki | foil, aluminium foil, cling film, baking paper, freezer bags
    płyn do mycia, środek czystości, domestos, cif, odkamieniacz | cleaner, bleach, cleaning spray, descaler
    baterie, bateria, baterii | batteries, battery
    żarówki, żarówka, żarówek | light bulbs, light bulb, bulbs
    świeczki, świeczka, świece | candles
    zapałki, zapalniczka | matches, lighter
  """,
  Category.PERSONAL to """
    mydło, mydła, mydło w płynie | soap, hand soap, hand wash
    szampon, szamponu, szampony | shampoo
    odżywka, odżywki, odżywkę | hair conditioner
    żel pod prysznic, żelu pod prysznic, płyn do kąpieli | shower gel, body wash, bubble bath
    pasta do zębów, pasty do zębów | toothpaste
    szczoteczka do zębów, szczoteczki, nić dentystyczna, płyn do płukania ust | toothbrush, toothbrushes, floss, mouthwash
    dezodorant, dezodorantu, antyperspirant | deodorant, antiperspirant
    krem, kremu, balsam, balsamu, krem do rąk | lotion, moisturiser, moisturizer, hand cream, body lotion
    maszynki, maszynka, maszynki do golenia, pianka do golenia, żyletki | razors, razor, shaving foam
    podpaski, podpasek, tampony, tamponów, wkładki | pads, sanitary pads, tampons, panty liners
    patyczki, płatki kosmetyczne, waciki | cotton buds, cotton pads
    plastry, plastrów, leki, tabletki przeciwbólowe, witaminy | plasters, band aids, painkillers, vitamins, medicine
  """,
  Category.BABY to """
    pieluchy, pielucha, pieluch, pieluszki, pieluszek | nappies, nappy, diapers, diaper
    chusteczki nawilżane, chusteczek nawilżanych | wet wipes, baby wipes, wipes
    mleko modyfikowane, mleka modyfikowanego | formula, baby formula
    słoiczki, słoiczek, kaszka, kaszki | baby food
  """,
  Category.PETS to """
    karma dla kota, karmy dla kota, karma dla psa, karmy dla psa, karma, karmy | cat food, dog food, pet food
    żwirek, żwirku | cat litter, litter
    przysmaki dla psa, przysmaki dla kota | dog treats, cat treats
  """,
)

class Entry(val category: Category, val pl: List<String>, val en: List<String>) {
  fun display(polish: Boolean) = (if (polish) pl.firstOrNull() else en.firstOrNull()) ?: pl.firstOrNull() ?: en.first()
}

/** One spoken form: its words (normalised), whether it is Polish, and its product. */
class Form(val words: List<String>, val polish: Boolean, val entry: Entry)

object Dictionary {
  val entries: List<Entry> = DATA.flatMap { (category, text) ->
    text.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { line ->
      val (pl, en) = line.split("|").map { side -> side.split(",").map { it.trim() }.filter { it.isNotEmpty() } }
      Entry(category, pl, en)
    }
  }

  /** Every form, keyed by its first word, longest first, so the longest phrase wins. */
  val byFirstWord: Map<String, List<Form>> = entries.flatMap { e ->
    e.pl.map { Form(productKey(it).split(" "), true, e) } + e.en.map { Form(productKey(it).split(" "), false, e) }
  }.groupBy { it.words.first() }.mapValues { (_, v) -> v.sortedByDescending { it.words.size } }

  /** Single-word forms by their stem, for words said in a form the dictionary doesn't list. */
  val byStem: Map<String, List<Form>> = byFirstWord.values.flatten().filter { it.words.size == 1 }
    .groupBy { stem(it.words[0]) }.filterKeys { it.length >= 3 }

  /** The word without its final vowels: "kawa" → "kaw", "pomidor" → "pomidor". */
  fun stem(word: String): String = word.trimEnd('a', 'e', 'i', 'o', 'u', 'y')
}
