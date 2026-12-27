package com.vanipy.tumbuh;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** What a restore would drop, judged on the items themselves. */
public class RestoreTest {
  private static Item item(long id, String title) {
    Item it = new Item();
    it.id = id;
    it.area = Item.COMMITMENTS;
    it.title = title;
    it.weight = 4;
    it.created = it.updated = 1000L;
    it.log.add("1000|Added");
    return it;
  }

  @Test
  public void nothingIsLostWhenTheBackupHasEveryItemAsItStands() throws Exception {
    List<Item> working = new ArrayList<>();
    working.add(item(1, "Reply to the landlord"));
    List<Item> backup = new ArrayList<>();
    backup.add(item(1, "Reply to the landlord"));

    assertTrue(Restore.wouldLose(working, backup).isEmpty());
  }

  @Test
  public void anItemTheBackupHasNeverSeenIsNamed() throws Exception {
    List<Item> working = new ArrayList<>();
    working.add(item(1, "Reply to the landlord"));
    working.add(item(2, "Call the dentist"));
    List<Item> backup = new ArrayList<>();
    backup.add(item(1, "Reply to the landlord"));

    assertEquals("[Call the dentist]", Restore.wouldLose(working, backup).toString());
  }

  @Test
  public void anItemTheBackupHasAnOlderVersionOfIsNamed() throws Exception {
    Item now = item(1, "Reply to the landlord");
    now.note = "The letter is on the desk";
    List<Item> working = new ArrayList<>();
    working.add(now);
    List<Item> backup = new ArrayList<>();
    backup.add(item(1, "Reply to the landlord"));

    assertEquals("[Reply to the landlord]", Restore.wouldLose(working, backup).toString());
  }

  @Test
  public void anItemWithNoTitleIsStillNamed() throws Exception {
    List<Item> working = new ArrayList<>();
    working.add(item(5, ""));
    List<Item> backup = new ArrayList<>();

    assertEquals("[Untitled item]", Restore.wouldLose(working, backup).toString());
  }
}
