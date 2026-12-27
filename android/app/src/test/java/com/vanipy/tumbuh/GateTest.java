package com.vanipy.tumbuh;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/** The two words a restore has to be confirmed with. */
public class GateTest {
  @Test
  public void everyPhraseIsTwoDifferentOneWordWords() {
    for (int seed = 0; seed < 50; seed++) {
      String phrase = Gate.pick(new Random(seed));
      assertTrue("two words: " + phrase, phrase.matches("[a-z]+ [a-z]+"));
      String[] parts = phrase.split(" ");
      assertFalse("the two words differ: " + phrase, parts[0].equals(parts[1]));
    }
  }

  @Test
  public void everyWordComesFromTheListAndTheListIsShort() {
    Set<String> seen = new HashSet<>();
    for (int seed = 0; seed < 50; seed++) {
      for (String word : Gate.pick(new Random(seed)).split(" ")) {
        assertTrue("a word from the list: " + word, Gate.words().contains(word));
        seen.add(word);
      }
    }
    assertEquals("every word can come up", Gate.words().size(), seen.size());
  }

  @Test
  public void theLettersMustMatchButNotTheCaseOrTheSpacesAround() {
    assertTrue(Gate.matches("  EMBER Moon  ", "ember moon"));
    assertFalse(Gate.matches("ember", "ember moon"));
    assertFalse(Gate.matches("ember moom", "ember moon"));
  }
}
