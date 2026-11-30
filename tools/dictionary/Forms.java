import morfologik.stemming.*;
import morfologik.stemming.polish.PolishStemmer;
import java.io.*;
import java.util.*;

/** stdin: words, one per line. stdout: "W word lemma tag" for each analysis, then "F lemma form tag" for every form of those lemmas. */
public class Forms {
  public static void main(String[] a) throws Exception {
    PolishStemmer st = new PolishStemmer();
    DictionaryLookup dl = new DictionaryLookup(st.getDictionary());
    BufferedReader in = new BufferedReader(new InputStreamReader(System.in, "UTF-8"));
    PrintStream out = new PrintStream(new FileOutputStream(FileDescriptor.out), true, "UTF-8");
    Set<String> lemmas = new HashSet<>();
    for (String w; (w = in.readLine()) != null; ) {
      w = w.trim(); if (w.isEmpty()) continue;
      for (WordData d : dl.lookup(w.toLowerCase())) {
        out.println("W\t" + w + "\t" + d.getStem() + "\t" + d.getTag());
        lemmas.add(d.getStem().toString());
      }
    }
    for (WordData d : dl) {
      String lemma = d.getStem().toString();
      if (lemmas.contains(lemma)) out.println("F\t" + lemma + "\t" + d.getWord() + "\t" + d.getTag());
    }
  }
}
