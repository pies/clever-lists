#!/usr/bin/env python3
"""Rebuilds app/src/main/assets/products.txt.

- Moves existing products to new sections (MOVES below).
- Adds the products in tools/dictionary/new/*.txt (same format; a line whose first Polish form is
  already known is skipped).
- Adds Polish case forms (nominative, accusative, genitive; singular and plural) of every Polish
  form (the ones that aren't nominative marked "~", so the app writes the product's own name for them), from the Morfologik dictionary (adjectives agree with their noun; words after a preposition
  stay as they are), and regular English plurals.
- Drops forms another product already has, and single words the parser uses for units or grammar.

Run from the project folder: python3 tools/dictionary/merge.py
Needs Java 21 and downloads the Morfologik jars to ~/.cache/clever-lists-morfologik.
"""
import collections, glob, os, re, subprocess, sys, unicodedata, urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
PRODUCTS = os.path.join(ROOT, "app/src/main/assets/products.txt")
NEW = sorted(glob.glob(os.path.join(ROOT, "tools/dictionary/new/*.txt")))
CATEGORIES = ("PRODUCE BAKERY MEAT FISH DAIRY CHILLED FROZEN PANTRY SPICES BREAKFAST SNACKS DRINKS ALCOHOL "
              "HOUSEHOLD PERSONAL HEALTH BABY PETS HOME DIY GARDEN ELECTRONICS OFFICE CLOTHES TOYS AUTO OTHER").split()

# Existing products that belong in a newer section, by their first Polish form.
MOVES = {
  "baterie": "ELECTRONICS", "żarówki": "DIY", "świeczki": "HOME",
  "plastry": "HEALTH", "leki przeciwbólowe": "HEALTH", "plastry opatrunkowe": "HEALTH", "soczewki kontaktowe": "HEALTH",
  "kalesony": "CLOTHES", "skarpetki": "CLOTHES", "rajstopy": "CLOTHES", "majtki": "CLOTHES", "podkoszulek": "CLOTHES",
  "rękawiczki": "CLOTHES", "sznurówki": "CLOTHES", "długopis": "OFFICE",
}

UNITS = set("""kg kilo kilos kilogram kilograma kilogramy kilogramow kilograms dag dkg deko deka dekagram dekagramy dekagramow
dekagrama g gr gram grama gramy gramow grams gramme grammes l litr litra litry litrow liter liters litre litres ml mililitr
mililitry mililitrow milliliter milliliters millilitre millilitres lb lbs pound pounds funt funty funtow oz ounce ounces
uncja uncje uncji szt sztuka sztuki sztuk sztuke piece pieces pcs opak opakowanie opakowania opakowan paczka paczki paczek
paczke pack packs package packages packet packets butelka butelki butelek butelke bottle bottles puszka puszki puszek
puszke can cans tin tins sloik sloiki sloikow sloika jar jars karton kartony kartonow pudelko pudelka pudelek box boxes
carton cartons torebka torebki torebek torebke worek worki workow bag bags bochenek bochenki bochenkow loaf loaves peczek
peczki peczkow bunch bunches""".split())
RESERVED = set("""i a oraz and plus potem then also z ze w we do bez na dla pod o with without in for of the an some kup buy
get add x razy jeden dwa trzy one two three pol half tak nie yes no""".split())
PREPOSITIONS = {"do", "na", "z", "ze", "dla", "w", "we", "od", "pod", "bez", "o", "po", "przeciw", "przy"}
TARGETS = [(n, c) for n in ("sg", "pl") for c in ("nom", "acc", "gen")]

def norm(s):
  s = s.lower().replace("ł", "l")
  s = "".join(ch for ch in unicodedata.normalize("NFD", s) if unicodedata.category(ch) != "Mn")
  return " ".join(w for w in re.split(r"[^\w]+", s) if w)

def parse(path):
  """Sections → [(pl forms, en forms)], in file order."""
  out = collections.OrderedDict((c, []) for c in CATEGORIES)
  cat = "OTHER"
  for line in open(path, encoding="utf-8"):
    line = line.strip()
    if not line: continue
    if line.startswith("#"):
      c = line[1:].strip()
      if c in out: cat = c
      continue
    sides = [[f.strip() for f in side.split(",") if f.strip()] for side in line.split("|")]
    out[cat].append((sides[0], sides[1] if len(sides) > 1 else []))
  return out

# ---- Polish forms from Morfologik ----

JARS = ["org/carrot2/morfologik-polish/2.1.9/morfologik-polish-2.1.9.jar",
        "org/carrot2/morfologik-stemming/2.1.9/morfologik-stemming-2.1.9.jar",
        "org/carrot2/morfologik-fsa/2.1.9/morfologik-fsa-2.1.9.jar", "com/carrotsearch/hppc/0.8.1/hppc-0.8.1.jar"]

def morfologik(words):
  cache = os.path.expanduser("~/.cache/clever-lists-morfologik")
  os.makedirs(cache, exist_ok=True)
  for j in JARS:
    dst = os.path.join(cache, os.path.basename(j))
    if not os.path.exists(dst): urllib.request.urlretrieve("https://repo1.maven.org/maven2/" + j, dst)
  java = os.path.join(os.environ["JAVA_HOME"], "bin/java") if "JAVA_HOME" in os.environ else "java"  # Java 21 or later
  cp = ":".join(os.path.join(cache, os.path.basename(j)) for j in JARS)
  res = subprocess.run([java, "-cp", cp, os.path.join(ROOT, "tools/dictionary/Forms.java")],
                       input="\n".join(sorted(words)), capture_output=True, text=True, check=True)
  analyses = collections.defaultdict(list)   # word → [(lemma, tag)]
  forms = collections.defaultdict(list)      # lemma → [(form, tag)]
  for line in res.stdout.splitlines():
    p = line.split("\t")
    if p[0] == "W": analyses[p[1]].append((p[2], p[3]))
    elif p[0] == "F": forms[p[1]].append((p[2], p[3]))
  return analyses, forms

def tags(tag):
  """'subst:pl:acc:m2+subst:pl:nom:m2' → [(pos, {num}, {case}, {gender}, rest)]."""
  out = []
  for t in tag.split("+"):
    f = t.split(":")
    if len(f) < 4: continue
    out.append((f[0], set(f[1].split(".")), set(f[2].split(".")), set(f[3].split(".")), f[4:]))
  return out

ADJ = {"adj", "ppas", "pact"}

def inflect(phrase, analyses, forms):
  """Case forms of a Polish phrase as (form, nominative?), or [] if its head noun isn't known."""
  words = phrase.split()
  cut = next((i for i, w in enumerate(words) if i > 0 and w.lower() in PREPOSITIONS), len(words))
  head, tail = words[:cut], words[cut:]
  def an(w): return [(lem, t) for lem, tag in analyses.get(w.lower(), []) for t in tags(tag)]
  def is_adj(w): return any(t[0] in ADJ and "nom" in t[2] for _, t in an(w))
  nouns = [i for i, w in enumerate(head) if any(t[0] == "subst" and t[2] & {"nom", "acc"} for _, t in an(w))]
  if not nouns: return []
  h = next((i for i in nouns if not is_adj(head[i])), nouns[0])
  # A word Morfologik doesn't know that looks like an adjective ("wieloziarnisty") would stay in the
  # wrong case: leave such phrases as written.
  if any(not an(w) and i != h and re.search(r"[a-ząęółżźćńś]{3,}(y|i|a|e|ej|ego|ą)$", w.lower()) for i, w in enumerate(head)):
    return []
  cand = [(lem, t) for lem, t in an(head[h]) if t[0] == "subst" and t[2] & {"nom", "acc"}]
  lemma, t0 = next(((l, t) for l, t in cand if l.lower() == head[h].lower()), cand[0])
  gender = t0[3]
  out = []
  for num, case in TARGETS:
    def form_of(lem, pos_ok, need_gender):
      for f, tag in forms.get(lem, []):
        for pos, n, c, g, rest in tags(tag):
          if pos in pos_ok and num in n and case in c and (g & need_gender) and "sup" not in rest and "com" not in rest \
             and "neg" not in rest and not f.startswith("nie"):
            return f
      return None
    hf = form_of(lemma, {"subst"}, gender)
    if not hf: continue
    # Plural adjectives: masculine-personal (m1) take the p1 forms, the rest the non-m1 ones.
    adj_gender = (gender | ({"p1"} if "m1" in gender else {"p2", "p3"} if num == "pl" else set()))
    words_out = []
    for i, w in enumerate(head):
      if i == h: words_out.append(hf); continue
      agree = [(lem, t) for lem, t in an(w) if t[0] in ADJ and "nom" in t[2]]
      if agree:
        f = form_of(agree[0][0], {agree[0][1][0]}, adj_gender)
        if not f: words_out = None; break
        words_out.append(f)
      else:
        words_out.append(w)
    if words_out is None: continue
    out.append((" ".join(words_out + tail), case == "nom"))
    # Both orders of a noun and its adjective: "herbata zielona" is also "zielona herbata".
    if len(head) == 2 and not tail and any(t[0] in ADJ for _, t in an(head[1 - h])):
      out.append((" ".join(reversed(words_out)), case == "nom"))
  # Nominatives first: "farby" is both the genitive singular and the nominative plural.
  return sorted(out, key=lambda g: not g[1])

# ---- English plurals ----

# Said without a plural ("two milks" isn't how anyone shops).
UNCOUNTABLE = set("""milk bread water juice rice flour sugar salt pepper oil butter honey tea coffee meat beef pork lamb
veal mince fish seafood food wash fluid liquid foam cream paint glue soil compost sand cement plaster grout paper foil
pasta fruit veg spinach lettuce cabbage broccoli garlic ginger parsley dill basil mint coriander chives cress rocket
cheese yogurt yoghurt ham bacon salami chocolate cocoa jam marmalade porridge muesli granola cereal oats couscous
quinoa bulgur barley buckwheat millet ketchup mayonnaise mayo mustard vinegar sauce gravy stock spice sourdough
toast popcorn fudge liquorice licorice candy chewing gum soap shampoo conditioner toothpaste deodorant lotion bleach
detergent softener polish wax spray litter hay sawdust fuel petrol gasoline gas diesel antifreeze coolant adblue
underwear clothing workwear luggage furniture bedding equipment hardware software jewellery jewelry money cash""".split())

def plural(phrase):
  words = phrase.split()
  w = words[-1]
  if not w.isalpha() or len(w) < 3 or w.endswith("s") or w.lower() in UNCOUNTABLE: return None
  lw = w.lower()
  if lw.endswith(("ch", "sh", "x", "z")): p = w + "es"
  elif lw.endswith("y") and lw[-2] not in "aeiou": p = w[:-1] + "ies"
  elif lw.endswith("fe"): p = w[:-2] + "ves"
  elif lw.endswith("f") and lw not in ("roof", "chef", "proof", "beef", "reef"): p = w[:-1] + "ves"
  elif lw.endswith("man"): p = w[:-3] + "men"
  else: p = w + "s"
  return " ".join(words[:-1] + [p])

# ---- Build ----

def main():
  data = parse(PRODUCTS)
  for cat in list(data):
    keep = []
    for e in list(data[cat]):
      to = MOVES.get(e[0][0])
      (data[to] if to and to != cat else keep).append(e)
    data[cat] = keep
  # A new line that repeats a product's written form adds to it (and moves it to the new line's
  # section); one that repeats only other forms of it is more specific ("chleb żytni" was a way to
  # say "chleb"), so it takes those forms over.
  def index():
    ix = {}
    for cat, es in data.items():
      for e in es:
        for f in e[0] + e[1]: ix.setdefault(norm(f), (cat, e))
    return ix
  ix = index()
  added = merged = 0
  for path in NEW:
    for cat, es in parse(path).items():
      for pl, en in es:
        hit = ix.get(norm(pl[0]))
        if hit and norm(hit[1][0][0]) == norm(pl[0]):
          hcat, e = hit
          e[0].extend(f for f in pl[1:] if norm(f) not in {norm(x) for x in e[0]})
          e[1].extend(f for f in en if norm(f) not in {norm(x) for x in e[1]})
          if hcat != cat: data[hcat].remove(e); data[cat].append(e)
          merged += 1
        else:
          mine = {norm(f) for f in pl + en}
          for es2 in data.values():
            for e in es2:
              if norm(e[0][0]) in mine: continue
              e[0][:] = [e[0][0]] + [f for f in e[0][1:] if norm(f) not in mine]
              e[1][:] = e[1][:1] + [f for f in e[1][1:] if norm(f) not in mine]
          data[cat].append((list(pl), list(en)))
          added += 1
        ix = index()
  print(f"added {added} products, merged {merged} into ones already known", file=sys.stderr)

  words = {w for es in data.values() for pl, _ in es for f in pl if "#" not in f for w in f.split()}
  analyses, forms = morfologik(words)

  # Forms the writer listed win over generated ones; within each, the earlier product wins.
  owner = {}
  for es in data.values():
    for e in es:
      for f in e[0] + e[1]:
        owner.setdefault(norm(f), id(e))
  def ok(f, e):
    k = norm(f)
    if not k: return False
    if " " not in k and (k in UNITS or k in RESERVED): return False
    if owner.setdefault(k, id(e)) != id(e): return False
    return True
  total = 0
  with open(PRODUCTS, "w", encoding="utf-8") as out:
    for cat, es in data.items():
      if not es: continue
      out.write(f"# {cat}\n")
      for e in es:
        pl, en = e
        pl_out, en_out, seen = [], [], {}
        def add(lst, f):
          keys = seen.setdefault(id(lst), set())
          k = norm(f) + ("#" if "#" in f else "")
          if k in keys: return
          keys.add(k); lst.append(f)
        for f in pl: add(pl_out, f)
        # Only the first form and other words for it get their cases: "wina" listed as a case of
        # "wino" mustn't be inflected as "wina" (guilt).
        first = {lem for lem, _ in analyses.get(pl[0].split()[0].lower(), [])}
        for i, f in enumerate(pl):
          if "#" in f: continue
          if i > 0 and " " not in f and first & {lem for lem, _ in analyses.get(f.lower(), [])}: continue
          for g, nom in inflect(f, analyses, forms):
            if ok(g, e): add(pl_out, g if nom else "~" + g)
        for f in en: add(en_out, f)
        for f in en:
          p = plural(f)
          if p and "#" not in f and ok(p, e): add(en_out, p)
        # The first form is how it's written: keep it even if another product said it first.
        pl_out = [pl_out[0]] + [f for f in pl_out[1:] if "#" in f or ok(f, e)]
        en_out = en_out[:1] + [f for f in en_out[1:] if ok(f, e)]
        total += len(pl_out) + len(en_out)
        out.write(", ".join(pl_out) + " | " + ", ".join(en_out) + "\n")
      out.write("\n")
  print(f"{sum(len(es) for es in data.values())} products, {total} forms", file=sys.stderr)

if __name__ == "__main__":
  main()
