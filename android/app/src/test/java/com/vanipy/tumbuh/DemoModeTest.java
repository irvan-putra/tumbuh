package com.vanipy.tumbuh;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.util.List;

/** The opt-in demo switch: it seeds the made-up profile once, and a profile it cannot write does not take the app down. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class DemoModeTest {

  private final Context context = RuntimeEnvironment.getApplication();

  @Test
  public void turningDemoOnAgainKeepsTheProfileThatIsAlreadyThere() throws Exception {
    DemoMode.set(context, true);
    List<Item> demo = Storage.load(context, Storage.DEMO_NAME);
    Item edited = new Item();
    edited.id = 99;
    edited.area = Item.SPACE;
    edited.title = "Edited while showing a friend";
    demo.add(edited);
    Storage.save(context, Storage.DEMO_NAME, demo);

    DemoMode.set(context, true);

    assertEquals(
        "the profile a person has edited is not seeded over the second time demo is turned on",
        15,
        Storage.load(context, Storage.DEMO_NAME).size());
    assertTrue("demo is on either way", DemoMode.isOn(context));
  }

  @Test
  public void aDemoProfileThatCannotBeWrittenStillTurnsDemoOn() throws Exception {
    // A directory holding a file at both names is the one state the atomic save cannot get past:
    // the store cannot be replaced, and neither can the copy kept beside it.
    blocked(new File(context.getFilesDir(), Storage.DEMO_NAME));
    blocked(new File(context.getFilesDir(), Storage.DEMO_NAME + ".bak"));

    DemoMode.set(context, true);

    assertTrue("the switch still takes effect when the profile cannot be written", DemoMode.isOn(context));
  }

  private static void blocked(File f) throws Exception {
    assertTrue("could not make the path a directory: " + f, f.mkdirs());
    assertTrue("could not fill the directory: " + f, new File(f, "in-the-way").createNewFile());
  }
}
