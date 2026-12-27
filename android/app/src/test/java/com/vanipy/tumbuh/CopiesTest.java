package com.vanipy.tumbuh;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** The copies the app keeps before a restore, read from their names and their files. */
public class CopiesTest {
  private static File dir() throws Exception {
    File d = File.createTempFile("tumbuh-copies", "");
    assertTrue(d.delete());
    assertTrue(d.mkdirs());
    return d;
  }

  private static File write(File dir, String name, String content) throws Exception {
    File f = new File(dir, name);
    try (FileOutputStream out = new FileOutputStream(f)) {
      out.write(content.getBytes(StandardCharsets.UTF_8));
    }
    return f;
  }

  private static Item item(long id, String title) {
    Item it = new Item();
    it.id = id;
    it.title = title;
    return it;
  }

  @Test
  public void onlyOurCopiesAreListedNewestFirst() throws Exception {
    File d = dir();
    write(d, Copies.PREFIX + "1000" + Copies.SUFFIX, "{}");
    write(d, Copies.PREFIX + "3000" + Copies.SUFFIX, "{}");
    write(d, Copies.PREFIX + "2000" + Copies.SUFFIX, "{}");
    write(d, "tumbuh.json", "{}");
    write(d, Copies.PREFIX + "4000.txt", "{}");
    write(d, Copies.PREFIX + "not-a-time" + Copies.SUFFIX, "{}");

    List<File> copies = Copies.in(d);

    assertEquals(3, copies.size());
    assertEquals(3000L, Copies.taken(copies.get(0)));
    assertEquals(2000L, Copies.taken(copies.get(1)));
    assertEquals(1000L, Copies.taken(copies.get(2)));
  }

  @Test
  public void aDirectoryThatIsNotThereHoldsNoCopies() {
    assertTrue(Copies.in(new File("/nowhere/at/all")).isEmpty());
  }

  @Test
  public void aCopyReadsBackAsTheItemsItHeld() throws Exception {
    File d = dir();
    List<Item> items = new ArrayList<>();
    items.add(item(1, "Reply to the landlord"));
    items.add(item(2, "Call the dentist"));
    File f = write(d, Copies.PREFIX + "1000" + Copies.SUFFIX, Codec.encode(items, "0.3.3"));

    List<Item> read = Copies.read(f);

    assertEquals(2, read.size());
    assertEquals("Reply to the landlord", read.get(0).title);
    assertEquals("Call the dentist", read.get(1).title);
  }

  @Test
  public void clearingRemovesEveryCopyAndNothingElse() throws Exception {
    File d = dir();
    write(d, Copies.PREFIX + "1000" + Copies.SUFFIX, "{}");
    write(d, Copies.PREFIX + "2000" + Copies.SUFFIX, "{}");
    File real = write(d, Storage.NAME, "{}");

    Copies.clear(d);

    assertTrue(Copies.in(d).isEmpty());
    assertTrue("the list itself is not a copy", real.exists());
  }
}
