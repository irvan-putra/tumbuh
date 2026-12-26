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
  @Test
  public void whenTwoThingsWeighTheSameTheOlderOneStarts() {
    Item newer = new Item();
    newer.id = 1;
    newer.title = "Newer";
    newer.weight = 4;
    newer.created = 2000;
    Item older = new Item();
    older.id = 2;
    older.title = "Older";
    older.weight = 4;
    older.created = 1000;

    assertEquals("Older", Triage.startHere(java.util.Arrays.asList(newer, older)).title);
  }

  @Test
  public void aBackupFromANewerTumbuhIsRefusedRatherThanHalfRead() {
    String newer = "{\"format\":\"tumbuh-backup\",\"version\":999,\"items\":[]}";
    try {
      Codec.decode(newer);
      org.junit.Assert.fail("a newer backup must be refused");
    } catch (org.json.JSONException expected) {
      assertTrue(expected.getMessage(), expected.getMessage().contains("newer"));
    }
  }

  @Test
  public void anItemWithNoHistoryComesBackWithAnEmptyOne() throws Exception {
    String json =
        "{\"format\":\"tumbuh-backup\",\"version\":1,\"items\":[{\"id\":1,\"area\":0,\"title\":\"One\"}]}";
    java.util.List<Item> items = Codec.decode(json);
    assertEquals(1, items.size());
    assertTrue(items.get(0).log.isEmpty());
  }
  @Test
  public void twoThingsThatWeighTheSameAndWereMadeTogetherPickTheFirst() {
    Item a1 = new Item();
    a1.id = 1;
    a1.title = "First";
    a1.weight = 3;
    a1.created = 1000;
    Item a2 = new Item();
    a2.id = 2;
    a2.title = "Second";
    a2.weight = 3;
    a2.created = 1000;

    assertEquals("First", Triage.startHere(java.util.Arrays.asList(a1, a2)).title);
  }

  @Test
  public void someoneInThePeopleAreaAskingForHelpGetsTheHelpDraftNotTheGreeting() {
    Item it = new Item();
    it.title = "Sam";
    it.area = Item.PEOPLE;

    String draft = Triage.draft(it, Item.HELP);

    assertTrue(draft, draft.contains("Could you help me with"));
  }

  @Test
  public void aPersonWithNoDecisionYetGetsNoDraftToSend() {
    Item it = new Item();
    it.title = "Sam";
    it.area = Item.PEOPLE;

    assertEquals("nothing has been decided, so there is nothing to send", "", Triage.draft(it, Item.OPEN));
  }
}
