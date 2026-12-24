package com.vanipy.tumbuh;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowAlertDialog;
import org.robolectric.shadows.ShadowLooper;

/** The screens, walked the way a person walks them: read the words, press the thing. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MainActivityTest {

  private MainActivity launch() {
    return Robolectric.buildActivity(MainActivity.class).setup().get();
  }

  private static ViewGroup content(MainActivity a) {
    return a.findViewById(android.R.id.content);
  }

  private static <T extends View> T find(View v, Class<T> type, String text) {
    if (type.isInstance(v) && text.equals(String.valueOf(((TextView) v).getText()))) {
      return type.cast(v);
    }
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) {
        T hit = find(g.getChildAt(i), type, text);
        if (hit != null) return hit;
      }
    }
    return null;
  }

  private static TextView text(MainActivity a, String s) {
    return find(content(a), TextView.class, s);
  }

  private static Button button(MainActivity a, String s) {
    return find(content(a), Button.class, s);
  }

  /** The nth button reading {@code label}, for the lists that repeat the same word. */
  private static Button nthButton(MainActivity a, String label, int n) {
    return nth(content(a), label, n, new int[] {0});
  }

  private static Button nth(View v, String label, int want, int[] seen) {
    if (v instanceof Button && label.equals(String.valueOf(((TextView) v).getText()))) {
      if (seen[0] == want) return (Button) v;
      seen[0]++;
    }
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) {
        Button hit = nth(g.getChildAt(i), label, want, seen);
        if (hit != null) return hit;
      }
    }
    return null;
  }

  private static void press(MainActivity a, String label) {
    Button b = button(a, label);
    assertNotNull("no button reading: " + label, b);
    b.performClick();
  }

  @Test
  public void homeNamesTheFourAreasAndSaysWhenThereIsNothing() {
    MainActivity a = launch();

    assertNotNull(text(a, "tumbuh"));
    assertNotNull(text(a, "Nothing here yet"));
    for (String area : Item.AREA_NAMES) {
      assertNotNull("area card missing: " + area, text(a, area + "  (0)"));
    }
    assertNotNull(text(a, "Archive (let go or done): 0"));
    assertNotNull(text(a, "Demo data: OFF - tap to show a made-up profile instead"));
    assertNotNull(button(a, "Save a backup file"));
    assertNotNull(button(a, "Restore from a backup file"));
    assertNotNull(button(a, "About and limits"));
  }

  @Test
  public void aboutOpensAndBackComesHome() {
    MainActivity a = launch();

    press(a, "About and limits");
    assertNotNull(text(a, "\nWhat it does not do"));
    assertNotNull(text(a, "\nYour data"));

    press(a, "Back");
    assertNotNull(text(a, "Nothing here yet"));
  }

  @Test
  public void anAreaWithNothingOpenSaysSoAndBackComesHome() {
    MainActivity a = launch();

    Button open = nthButton(a, "Open", 0);
    assertNotNull("the first area card has no Open button", open);
    open.performClick();

    assertNotNull(text(a, Item.AREA_NAMES[Item.COMMITMENTS]));
    assertNotNull(text(a, "\nNothing open here."));
    assertNotNull(button(a, "+ Add to Commitments"));

    press(a, "Back");
    assertNotNull(text(a, "Nothing here yet"));
  }

  @Test
  public void theArchiveIsEmptyAndBackComesHome() {
    MainActivity a = launch();

    press(a, "Archive (let go or done): 0");
    assertNotNull(text(a, "\nEmpty."));

    press(a, "Back");
    assertNotNull(text(a, "Nothing here yet"));
  }

  @Test
  public void addingSomethingPutsItOnTheStartHereCard() {
    MainActivity a = launch();

    press(a, "+ Add something that is weighing on me");
    AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
    assertNotNull(dialog);
    EditText title = find(dialog.getWindow().getDecorView(), EditText.class, "");
    assertNotNull("the add dialog has no empty title field", title);
    title.setText("Reply to the landlord");
    dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    assertNotNull(text(a, "Start here"));
    assertNotNull(text(a, "Commitments  (1)"));
    assertEquals(1, Storage.load(a).size());
  }

  @Test
  public void addingWithNoWordsSaysSoAndAddsNothing() {
    MainActivity a = launch();

    press(a, "+ Add something that is weighing on me");
    AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
    dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    assertNull("an empty title must not add an item", text(a, "Start here"));
    assertTrue(Storage.load(a).isEmpty());
  }
  private static String dumpButtons(View v) {
    StringBuilder sb = new StringBuilder();
    if (v instanceof Button) sb.append("[").append(((TextView) v).getText()).append("]");
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) sb.append(dumpButtons(g.getChildAt(i)));
    }
    return sb.toString();
  }

  private static String dumpTexts(View v) {
    StringBuilder sb = new StringBuilder();
    if (v instanceof TextView) sb.append("{").append(((TextView) v).getText()).append("}");
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) sb.append(dumpTexts(g.getChildAt(i)));
    }
    return sb.toString();
  }
}
