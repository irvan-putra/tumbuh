package com.vanipy.tumbuh;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The words the app puts on a status, and the drafts it offers to send. */
public class LabelsAndDraftsTest {

  @Test
  public void everyStatusHasItsOwnLabel() {
    assertEquals("Keeping it", Item.statusLabel(Item.KEEP));
    assertEquals("Renegotiating", Item.statusLabel(Item.RENEGOTIATE));
    assertEquals("Asking for help", Item.statusLabel(Item.HELP));
    assertEquals("Let go", Item.statusLabel(Item.LETGO));
    assertEquals("Done", Item.statusLabel(Item.DONE));
    assertEquals("Not decided", Item.statusLabel(Item.OPEN));
    assertEquals("Not decided", Item.statusLabel("something nobody wrote"));
  }

  @Test
  public void aPersonInThePeopleAreaGetsAGreetingRatherThanADebt() {
    Item it = new Item();
    it.title = "Sam";
    it.area = Item.PEOPLE;

    String draft = Triage.draft(it, Item.KEEP);

    assertTrue(draft, draft.startsWith("Hi!"));
    assertTrue("the greeting names nobody's debt", !draft.contains("fallen behind"));
  }

  @Test
  public void askingForHelpNamesWhatTheHelpIsFor() {
    Item it = new Item();
    it.title = "The shed";

    String draft = Triage.draft(it, Item.HELP);

    assertTrue(draft, draft.contains("Could you help me with"));
  }
}
