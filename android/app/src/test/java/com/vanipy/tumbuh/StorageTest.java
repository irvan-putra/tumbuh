package com.vanipy.tumbuh;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

/** The private store: a file that no longer parses falls back to the copy kept beside it, and a save that cannot land says so. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class StorageTest {

  private final Context context = RuntimeEnvironment.getApplication();

  private static Item item(String title) {
    Item it = new Item();
    it.id = 1;
    it.area = Item.COMMITMENTS;
    it.title = title;
    it.weight = 3;
    it.created = it.updated = 1000L;
    return it;
  }

  @Test
  public void aFileThatNoLongerParsesFallsBackToTheCopyBesideIt() throws Exception {
    Storage.save(context, Collections.singletonList(item("The first version")));
    Storage.save(context, Collections.singletonList(item("The second version")));
    write(new File(context.getFilesDir(), Storage.NAME), "not json");

    List<Item> loaded = Storage.load(context);

    assertEquals(1, loaded.size());
    assertEquals("The first version", loaded.get(0).title);
  }

  @Test
  public void aSaveThatCannotReplaceTheFileFailsRatherThanPretending() throws Exception {
    blocked(new File(context.getFilesDir(), Storage.NAME));
    blocked(new File(context.getFilesDir(), Storage.NAME + ".bak"));

    try {
      Storage.save(context, Collections.singletonList(item("Nothing lands")));
      fail("a save that could not replace the file must not report success");
    } catch (IOException expected) {
      assertEquals("Could not save", expected.getMessage());
    }
  }

  private static void write(File f, String text) throws Exception {
    try (FileOutputStream out = new FileOutputStream(f)) {
      out.write(text.getBytes(StandardCharsets.UTF_8));
    }
  }

  private static void blocked(File f) throws Exception {
    assertTrue("could not make the path a directory: " + f, f.mkdirs());
    assertTrue("could not fill the directory: " + f, new File(f, "in-the-way").createNewFile());
  }
}
