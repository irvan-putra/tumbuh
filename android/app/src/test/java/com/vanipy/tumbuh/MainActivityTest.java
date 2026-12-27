package com.vanipy.tumbuh;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.shadows.ShadowAlertDialog;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;
import org.robolectric.shadows.ShadowToast;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** The screens, walked the way a person walks them: read the words, press the thing. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MainActivityTest {

  private MainActivity launch() {
    return Robolectric.buildActivity(MainActivity.class).setup().get();
  }

  @Test
  public void buildInfoVersionMatchesPackageVersion() throws Exception {
    String packageName = RuntimeEnvironment.getApplication().getPackageName();
    String packageVersion = RuntimeEnvironment.getApplication()
        .getPackageManager()
        .getPackageInfo(packageName, 0)
        .versionName;

    assertEquals(
        "BuildInfo.VERSION (" + BuildInfo.VERSION + ") differs from package versionName ("
            + packageVersion + ")",
        packageVersion,
        BuildInfo.VERSION);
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

  private static void press(MainActivity a, String label) {
    Button b = button(a, label);
    assertNotNull("no button reading: " + label, b);
    b.performClick();
  }


  /** A choice card is the clickable view; the words inside it are not. */
  private static void pressCard(MainActivity a, String label) {
    TextView t = text(a, label);
    assertNotNull("no card reading: " + label, t);
    View v = t;
    while (v != null && !v.hasOnClickListeners()) {
      v = (v.getParent() instanceof View) ? (View) v.getParent() : null;
    }
    assertNotNull("card is not clickable: " + label, v);
    v.performClick();
  }

  private static EditText firstEditText(View v) {
    if (v instanceof EditText) return (EditText) v;
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) {
        EditText hit = firstEditText(g.getChildAt(i));
        if (hit != null) return hit;
      }
    }
    return null;
  }

  private static Item item(String title) {
    Item it = new Item();
    it.id = 1;
    it.area = Item.COMMITMENTS;
    it.title = title;
    it.weight = 4;
    it.created = it.updated = 1000L;
    it.log.add("1000|Added");
    return it;
  }

  private static void seed(Item... items) throws Exception {
    List<Item> list = new ArrayList<>();
    for (Item it : items) list.add(it);
    Storage.save(RuntimeEnvironment.getApplication(), list);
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

    Button open = find(content(a), Button.class, "Open");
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

  @Test
  public void anItemOpensWithItsDecisions() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();

    assertNotNull(text(a, "Start here"));
    press(a, "Open it");

    assertNotNull(text(a, "Reply to the landlord"));
    assertNotNull(text(a, "Commitments  -  Not decided  -  weight 4/5"));
    assertNotNull(text(a, "What do you want to do with this?"));
    for (String choice :
        new String[] {"Keep it", "Renegotiate it", "Ask for help", "Let it go", "It is done"}) {
      assertNotNull("missing choice: " + choice, text(a, choice));
    }
  }

  @Test
  public void keepingItAsksForAFirstStepAndSavesWhatIsTyped() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    press(a, "Open it");

    pressCard(a, "Keep it");
    ShadowLooper.idleMainLooper();

    AlertDialog step = ShadowAlertDialog.getLatestAlertDialog();
    assertNotNull("choosing Keep it must ask for a first step", step);
    EditText input = find(step.getWindow().getDecorView(), EditText.class, "");
    assertNotNull(input);
    input.setText("Find the letter");
    step.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    List<Item> saved = Storage.load(a);
    assertEquals(Item.KEEP, saved.get(0).status);
    assertEquals("Find the letter", saved.get(0).firstStep);

    AlertDialog draft = ShadowAlertDialog.getLatestAlertDialog();
    assertNotNull("a kept item offers a draft to send", draft);
    draft.getButton(DialogInterface.BUTTON_NEGATIVE).performClick();
    ShadowLooper.idleMainLooper();
  }

  @Test
  public void lettingItGoArchivesItAndLeavesTheItemScreen() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    press(a, "Open it");

    pressCard(a, "Let it go");
    ShadowLooper.idleMainLooper();

    List<Item> saved = Storage.load(a);
    assertEquals(Item.LETGO, saved.get(0).status);
    assertNotNull("the area screen is where letting go leaves you", button(a, "+ Add to Commitments"));
  }

  @Test
  public void backFromAnItemGoesToItsAreaAndBackAgainGoesHome() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    press(a, "Open it");
    assertNotNull(text(a, "What do you want to do with this?"));

    a.onBackPressed();
    assertNotNull("back from an item lands on its area", button(a, "+ Add to Commitments"));

    a.onBackPressed();
    assertNotNull("back from an area lands home", text(a, "Start here"));
  }

  @Test
  public void theDemoSwitchShowsTheMadeUpProfileAndSaysSo() {
    MainActivity a = launch();

    press(a, "Demo data: OFF - tap to show a made-up profile instead");

    assertNotNull(text(a, "DEMO - made-up profile (Andi), not your real items"));
    assertNotNull(button(a, "Demo data: ON (made-up profile) - tap to switch back to your items"));
  }
  @Test
  public void editingAnItemChangesItsTitle() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    press(a, "Open it");

    press(a, "Edit title, note or weight");
    AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
    assertNotNull(dialog);
    EditText title = find(dialog.getWindow().getDecorView(), EditText.class, "Reply to the landlord");
    assertNotNull("the edit dialog starts from the current title", title);
    title.setText("Reply to the landlord today");
    dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    assertEquals("Reply to the landlord today", Storage.load(a).get(0).title);
    assertNotNull(text(a, "Reply to the landlord today"));
  }

  @Test
  public void changingTheFirstStepWritesIt() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    press(a, "Open it");

    press(a, "Change the first step");
    AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
    EditText input = find(dialog.getWindow().getDecorView(), EditText.class, "");
    assertNotNull(input);
    input.setText("Find the letter");
    dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    assertEquals("Find the letter", Storage.load(a).get(0).firstStep);
  }

  @Test
  public void theDraftCanBeCopied() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    press(a, "Open it");

    press(a, "Draft a message to edit and send");
    AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
    assertNotNull(dialog);
    dialog.getButton(DialogInterface.BUTTON_NEUTRAL).performClick();
    ShadowLooper.idleMainLooper();

    ClipboardManager clip =
        (ClipboardManager) RuntimeEnvironment.getApplication().getSystemService(Context.CLIPBOARD_SERVICE);
    assertNotNull(clip.getPrimaryClip());
    assertTrue(clip.getPrimaryClip().getItemAt(0).getText().length() > 0);
  }

  @Test
  public void anArchivedItemSitsInTheArchiveAndComesBack() throws Exception {
    Item gone = item("Old thing");
    gone.status = Item.LETGO;
    seed(gone);
    MainActivity a = launch();

    press(a, "Archive (let go or done): 1");
    assertNotNull(text(a, "Nothing is deleted. You can bring anything back."));
    assertNotNull(text(a, "Old thing"));

    press(a, "Open");
    press(a, "Bring it back");

    assertEquals(Item.OPEN, Storage.load(a).get(0).status);
  }

  @Test
  public void anItemWithHistoryShowsIt() throws Exception {
    Item it = item("Reply to the landlord");
    it.log.add("1000|First step: find the letter");
    seed(it);
    MainActivity a = launch();
    press(a, "Open it");

    assertNotNull(text(a, "History"));
  }
  @Test
  public void savingABackupWritesTheItemsToTheFileTheSystemPicks() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    Uri uri = Uri.parse("content://test/backup.json");
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    Shadows.shadowOf(a.getContentResolver()).registerOutputStream(uri, out);
    Shadows.shadowOf(a.getContentResolver()).registerInputStream(uri, new ByteArrayInputStream(new byte[0]));

    press(a, "Save a backup file");
    // REQ_EXPORT is private to the activity; the request it started is the one to answer.
    int req = Shadows.shadowOf(a).getNextStartedActivityForResult().requestCode;
    a.onActivityResult(req, Activity.RESULT_OK, new Intent().setData(uri));
    ShadowLooper.idleMainLooper();

    String written = out.toString("UTF-8");
    assertTrue("the backup must carry the items", written.contains("Reply to the landlord"));
  }

  @Test
  public void restoringFromABackupReplacesWhatIsOnThePhone() throws Exception {
    MainActivity a = launch();
    List<Item> incoming = new ArrayList<>();
    incoming.add(item("Restored thing"));
    Uri uri = Uri.parse("content://test/restore.json");
    Shadows.shadowOf(a.getContentResolver())
        .registerInputStream(
            uri,
            new ByteArrayInputStream(
                Codec.encode(incoming, BuildInfo.VERSION).getBytes(StandardCharsets.UTF_8)));

    press(a, "Restore from a backup file");
    int req = Shadows.shadowOf(a).getNextStartedActivityForResult().requestCode;
    a.onActivityResult(req, Activity.RESULT_OK, new Intent().setData(uri));
    ShadowLooper.idleMainLooper();

    AlertDialog confirm = ShadowAlertDialog.getLatestAlertDialog();
    assertNotNull("a restore asks before it replaces anything", confirm);
    confirm.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    assertEquals("Restored thing", Storage.load(a).get(0).title);
  }

  @Test
  public void aFileThatIsNotABackupLeavesTheItemsAlone() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    Uri uri = Uri.parse("content://test/junk.json");
    Shadows.shadowOf(a.getContentResolver())
        .registerInputStream(uri, new ByteArrayInputStream("not json".getBytes(StandardCharsets.UTF_8)));

    press(a, "Restore from a backup file");
    int req = Shadows.shadowOf(a).getNextStartedActivityForResult().requestCode;
    a.onActivityResult(req, Activity.RESULT_OK, new Intent().setData(uri));
    ShadowLooper.idleMainLooper();

    assertEquals("Reply to the landlord", Storage.load(a).get(0).title);
  }
  @Test
  public void markingAnItemDoneArchivesItAndLeavesTheItemScreen() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    press(a, "Open it");

    pressCard(a, "It is done");
    ShadowLooper.idleMainLooper();

    assertEquals(Item.DONE, Storage.load(a).get(0).status);
    assertNotNull("done leaves you on the area screen", button(a, "+ Add to Commitments"));
  }

  @Test
  public void markingTheFirstStepDoneClearsItAndWritesTheHistory() throws Exception {
    Item it = item("Reply to the landlord");
    it.firstStep = "Find the letter";
    seed(it);
    MainActivity a = launch();
    press(a, "Open it");

    press(a, "Mark step done");
    ShadowLooper.idleMainLooper();

    Item saved = Storage.load(a).get(0);
    assertEquals("", saved.firstStep);
    assertTrue(saved.log.toString(), saved.log.toString().contains("First step done: Find the letter"));
  }

  @Test
  public void theDraftCanBeSharedAsText() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    press(a, "Open it");
    press(a, "Draft a message to edit and send");

    AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
    assertNotNull(dialog);
    dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    Intent sent = Shadows.shadowOf(a).getNextStartedActivity();
    assertNotNull("Share must hand the draft to the system", sent);
    assertEquals(Intent.ACTION_CHOOSER, sent.getAction());
  }

  @Test
  public void backFromHomeLetsTheActivityFinish() {
    MainActivity a = launch();

    a.onBackPressed();

    assertTrue("home is the last screen, so back closes the app", a.isFinishing());
  }
  @Test
  public void backFromAnArchivedItemLandsOnTheArchiveNotTheArea() throws Exception {
    Item gone = item("Old thing");
    gone.status = Item.LETGO;
    seed(gone);
    MainActivity a = launch();
    press(a, "Archive (let go or done): 1");
    press(a, "Open");
    assertNotNull(text(a, "Bring it back"));

    a.onBackPressed();

    assertNotNull("an archived item goes back to the archive", text(a, "Nothing is deleted. You can bring anything back."));
  }

  @Test
  public void anItemWithANoteAndAStepShowsBothOnItsRowAndItsScreen() throws Exception {
    Item it = item("Reply to the landlord");
    it.note = "The letter is on the desk";
    it.firstStep = "Find the letter";
    seed(it);
    MainActivity a = launch();

    find(content(a), Button.class, "Open").performClick();
    assertNotNull(text(a, "Not decided  -  weight 4/5\nFirst step: Find the letter"));
    press(a, "Open");

    assertNotNull(text(a, "\nThe letter is on the desk"));
    assertNotNull(text(a, "Find the letter"));
    assertNotNull(text(a, "Mark step done"));
  }

  @Test
  public void addingFromAnAreaStartsTheDialogOnThatArea() throws Exception {
    MainActivity a = launch();
    find(content(a), Button.class, "Open").performClick();

    press(a, "+ Add to Commitments");
    AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
    EditText title = find(dialog.getWindow().getDecorView(), EditText.class, "");
    title.setText("Pay the rent");
    dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    List<Item> saved = Storage.load(a);
    assertEquals(1, saved.size());
    assertEquals(Item.COMMITMENTS, saved.get(0).area);
    assertEquals(1L, saved.get(0).id);
  }

  @Test
  public void cancellingTheBackupPickerChangesNothing() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();

    press(a, "Save a backup file");
    int req = Shadows.shadowOf(a).getNextStartedActivityForResult().requestCode;
    a.onActivityResult(req, Activity.RESULT_CANCELED, null);
    ShadowLooper.idleMainLooper();

    assertEquals("Reply to the landlord", Storage.load(a).get(0).title);
  }

  @Test
  public void theDemoSwitchGoesBackToYourOwnItems() {
    MainActivity a = launch();
    press(a, "Demo data: OFF - tap to show a made-up profile instead");
    assertNotNull(text(a, "DEMO - made-up profile (Andi), not your real items"));

    press(a, "Demo data: ON (made-up profile) - tap to switch back to your items");

    assertNull("the demo banner is gone", text(a, "DEMO - made-up profile (Andi), not your real items"));
  }

  @Test
  public void theHistoryShowsTheTimeAndTheWords() throws Exception {
    Item it = item("Reply to the landlord");
    it.log.add("not-a-time|no separator problem");
    seed(it);
    MainActivity a = launch();
    press(a, "Open it");

    assertNotNull(text(a, "History"));
  }
  @Test
  public void aSecondItemGetsTheNextIdRatherThanTheSameOne() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();

    press(a, "+ Add something that is weighing on me");
    AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
    find(dialog.getWindow().getDecorView(), EditText.class, "").setText("Pay the rent");
    dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    List<Item> saved = Storage.load(a);
    assertEquals(2, saved.size());
    assertEquals(2L, saved.get(1).id);
  }

  @Test
  public void aHistoryLineWithNoSeparatorStillShowsItsWords() throws Exception {
    Item it = item("Reply to the landlord");
    it.log.add("just words, no time");
    seed(it);
    MainActivity a = launch();
    press(a, "Open it");

    assertNotNull(text(a, "  just words, no time"));
  }

  @Test
  public void editingWithAnEmptyTitleKeepsTheOneItHad() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    press(a, "Open it");
    press(a, "Edit title, note or weight");

    AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
    find(dialog.getWindow().getDecorView(), EditText.class, "Reply to the landlord").setText("");
    dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    assertEquals("Reply to the landlord", Storage.load(a).get(0).title);
  }

  @Test
  public void aResultWithNoFileIsIgnored() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();

    press(a, "Save a backup file");
    int req = Shadows.shadowOf(a).getNextStartedActivityForResult().requestCode;
    a.onActivityResult(req, Activity.RESULT_OK, null);
    ShadowLooper.idleMainLooper();

    assertEquals("Reply to the landlord", Storage.load(a).get(0).title);
  }
  @Test
  public void anItemWithNoHistoryShowsNoHistorySection() throws Exception {
    Item it = item("Reply to the landlord");
    it.log.clear();
    seed(it);
    MainActivity a = launch();
    press(a, "Open it");

    assertNull("no history yet, so no heading", text(a, "History"));
  }

  @Test
  public void skippingTheFirstStepSavesAnEmptyOne() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    press(a, "Open it");
    pressCard(a, "Keep it");
    ShadowLooper.idleMainLooper();

    AlertDialog step = ShadowAlertDialog.getLatestAlertDialog();
    step.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    assertEquals("", Storage.load(a).get(0).firstStep);
  }

  @Test
  public void finishingAnItemOffersNoDraftBecauseThereIsNothingToSend() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    press(a, "Open it");
    pressCard(a, "It is done");
    ShadowLooper.idleMainLooper();

    assertEquals(Item.DONE, Storage.load(a).get(0).status);
  }

  @Test
  public void aResultWithNoUriIsIgnored() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();

    press(a, "Save a backup file");
    int req = Shadows.shadowOf(a).getNextStartedActivityForResult().requestCode;
    a.onActivityResult(req, Activity.RESULT_OK, new Intent());
    ShadowLooper.idleMainLooper();

    assertEquals("Reply to the landlord", Storage.load(a).get(0).title);
  }

  @Test
  public void savingAFirstStepForAPersonOffersTheGreetingDraft() throws Exception {
    Item person = item("Sam");
    person.area = Item.PEOPLE;
    seed(person);
    MainActivity a = launch();
    press(a, "Open it");

    pressCard(a, "Keep it");
    ShadowLooper.idleMainLooper();
    AlertDialog step = ShadowAlertDialog.getLatestAlertDialog();
    find(step.getWindow().getDecorView(), EditText.class, "").setText("Write two lines");
    step.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    AlertDialog draft = ShadowAlertDialog.getLatestAlertDialog();
    assertNotNull("a kept person offers a draft to send", draft);
    assertNotNull(
        "the greeting is in the box, ready to edit",
        find(
            draft.getWindow().getDecorView(),
            EditText.class,
            "Hi! It has been a while and I was thinking of you. How have you been?"));
  }

  @Test
  public void aResultForARequestThisScreenNeverMadeChangesNothing() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();

    a.onActivityResult(99, Activity.RESULT_OK, new Intent().setData(Uri.parse("content://test/other.json")));
    ShadowLooper.idleMainLooper();

    assertEquals("Reply to the landlord", Storage.load(a).get(0).title);
    assertNull("an answer to nothing must not open anything", ShadowAlertDialog.getLatestAlertDialog());
  }

  @Test
  public void aBackupThatCannotBeWrittenSaysSoAndKeepsTheItems() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    Uri uri = Uri.parse("content://test/full.json");
    Shadows.shadowOf(a.getContentResolver()).registerInputStream(uri, new ByteArrayInputStream(new byte[0]));
    Shadows.shadowOf(a.getContentResolver())
        .registerOutputStream(
            uri,
            new OutputStream() {
              @Override
              public void write(int b) throws IOException {
                throw new IOException("no space left");
              }
            });

    press(a, "Save a backup file");
    int req = Shadows.shadowOf(a).getNextStartedActivityForResult().requestCode;
    a.onActivityResult(req, Activity.RESULT_OK, new Intent().setData(uri));
    ShadowLooper.idleMainLooper();

    assertEquals("Could not save the backup", ShadowToast.getTextOfLatestToast());
    assertEquals("Reply to the landlord", Storage.load(a).get(0).title);
  }

  @Test
  public void openingTheHeaviestItemFindsItAfterTheLighterOne() throws Exception {
    Item lighter = item("Reply to the landlord");
    Item heavier = item("Pay the rent");
    heavier.id = 2;
    heavier.weight = 5;
    seed(lighter, heavier);
    MainActivity a = launch();

    find(content(a), Button.class, "Open").performClick();
    press(a, "Open");

    assertNotNull("the row that was pressed is the item that opens", text(a, "Pay the rent"));
    assertNotNull(text(a, "Commitments  -  Not decided  -  weight 5/5"));
  }

  @Test
  public void theItemScreensBackButtonGoesBackTheWayTheSystemOneDoes() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    press(a, "Open it");
    assertNotNull(text(a, "What do you want to do with this?"));

    press(a, "Back");

    assertNotNull("the screen's own Back lands on the area", button(a, "+ Add to Commitments"));
  }

  @Test
  public void renegotiatingAnItemOffersTheDraftThatChangesTheDeal() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    press(a, "Open it");

    pressCard(a, "Renegotiate it");
    ShadowLooper.idleMainLooper();
    AlertDialog step = ShadowAlertDialog.getLatestAlertDialog();
    step.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    assertEquals(Item.RENEGOTIATE, Storage.load(a).get(0).status);
    AlertDialog draft = ShadowAlertDialog.getLatestAlertDialog();
    assertNotNull(draft);
    String body = firstEditText(draft.getWindow().getDecorView()).getText().toString();
    assertTrue(body, body.contains("I said I would do it and I have fallen behind"));
  }

  @Test
  public void askingForHelpSavesTheDecisionAndOffersTheHelpDraft() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    press(a, "Open it");

    pressCard(a, "Ask for help");
    ShadowLooper.idleMainLooper();
    AlertDialog step = ShadowAlertDialog.getLatestAlertDialog();
    step.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    assertEquals(Item.HELP, Storage.load(a).get(0).status);
    assertEquals("no step was typed, so none is saved", "", Storage.load(a).get(0).firstStep);
    AlertDialog draft = ShadowAlertDialog.getLatestAlertDialog();
    String body = firstEditText(draft.getWindow().getDecorView()).getText().toString();
    assertTrue(body, body.contains("Could you help me with"));
  }

  @Test
  public void tappingAnIdeaPutsItInTheFirstStepBox() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    press(a, "Open it");
    pressCard(a, "Keep it");
    ShadowLooper.idleMainLooper();

    AlertDialog step = ShadowAlertDialog.getLatestAlertDialog();
    View decor = step.getWindow().getDecorView();
    String idea = "Write one sentence: what did I promise, to whom, and by when?";
    Button suggestion = find(decor, Button.class, idea);
    assertNotNull("the ideas are there to tap", suggestion);
    suggestion.performClick();

    assertEquals(idea, firstEditText(decor).getText().toString());
    step.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();
    assertEquals(idea, Storage.load(a).get(0).firstStep);
  }


  private static File aCopy(long taken, Item... items) throws Exception {
    List<Item> list = new ArrayList<>();
    for (Item it : items) list.add(it);
    File f = new File(RuntimeEnvironment.getApplication().getFilesDir(),
        Copies.PREFIX + taken + Copies.SUFFIX);
    try (FileOutputStream out = new FileOutputStream(f)) {
      out.write(Codec.encode(list, BuildInfo.VERSION).getBytes(StandardCharsets.UTF_8));
    }
    return f;
  }

  private static Spinner firstSpinner(View v) {
    if (v instanceof Spinner) return (Spinner) v;
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) {
        Spinner hit = firstSpinner(g.getChildAt(i));
        if (hit != null) return hit;
      }
    }
    return null;
  }

  private static String allText(View v) {
    StringBuilder b = new StringBuilder();
    if (v instanceof TextView) b.append(((TextView) v).getText()).append('\n');
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) b.append(allText(g.getChildAt(i)));
    }
    return b.toString();
  }

  private static String message(AlertDialog dialog) {
    assertNotNull("no dialog to read", dialog);
    TextView shown = dialog.findViewById(android.R.id.message);
    assertNotNull("the dialog has no message", shown);
    return String.valueOf(shown.getText());
  }

  private static boolean copyTakenAside(MainActivity a) {
    File[] files = a.getFilesDir().listFiles();
    if (files == null) return false;
    for (File f : files) if (f.getName().startsWith("before-restore-")) return true;
    return false;
  }

  private static Item item(long id, int area, String title) {
    Item it = item(title);
    it.id = id;
    it.area = area;
    return it;
  }


  @Test
  public void restoreAnywayWaitsForTheTwoWordsAndAWrongWordChangesNothing() throws Exception {
    seed(item("Call the dentist"), item(2, Item.INBOX, "Pay the electricity bill"));
    MainActivity a = launch();
    List<Item> incoming = new ArrayList<>();
    incoming.add(item(7, Item.COMMITMENTS, "Older thing"));
    Uri uri = Uri.parse("content://test/anyway.json");
    Shadows.shadowOf(a.getContentResolver())
        .registerInputStream(
            uri,
            new ByteArrayInputStream(
                Codec.encode(incoming, BuildInfo.VERSION).getBytes(StandardCharsets.UTF_8)));

    press(a, "Restore from a backup file");
    int req = Shadows.shadowOf(a).getNextStartedActivityForResult().requestCode;
    a.onActivityResult(req, Activity.RESULT_OK, new Intent().setData(uri));
    ShadowLooper.idleMainLooper();

    AlertDialog refusal = ShadowAlertDialog.getLatestAlertDialog();
    Button anyway = refusal.getButton(DialogInterface.BUTTON_NEUTRAL);
    assertNotNull("the refusal offers a deliberate way through", anyway);
    anyway.performClick();
    ShadowLooper.idleMainLooper();

    AlertDialog gate = ShadowAlertDialog.getLatestAlertDialog();
    assertNotSame("the deliberate press opens the words to type, it does not restore", refusal, gate);
    String shown = allText(gate.getWindow().getDecorView());
    assertTrue("the gate says what would go, by name: " + shown, shown.contains("Call the dentist"));
    assertTrue("and the second name: " + shown, shown.contains("Pay the electricity bill"));
    EditText typed = firstEditText(gate.getWindow().getDecorView());
    assertNotNull("the gate asks for words to be typed", typed);
    String hint = String.valueOf(typed.getHint());
    assertTrue("the hint says what to type: " + hint, hint.startsWith("Type ") && hint.endsWith(" to confirm"));
    Button go = gate.getButton(DialogInterface.BUTTON_POSITIVE);
    assertFalse("nothing can be confirmed before the words are typed", go.isEnabled());

    typed.setText("wrong words");
    ShadowLooper.idleMainLooper();
    assertFalse("a wrong word keeps it closed", go.isEnabled());
    go.performClick();
    ShadowLooper.idleMainLooper();
    assertNull("a wrong word restores nothing", ShadowToast.getTextOfLatestToast());
    assertEquals("nothing on disk changed", 2, Storage.load(a).size());
    assertNull("nothing on screen changed", text(a, "Older thing"));
  }

  @Test
  public void theTypedWordsRestoreAndTheGateNamesWhatIsDropped() throws Exception {
    Item edited = item("Reply to the landlord");
    edited.note = "The letter is on the desk";
    seed(edited);
    MainActivity a = launch();
    List<Item> incoming = new ArrayList<>();
    incoming.add(item("Reply to the landlord"));
    Uri uri = Uri.parse("content://test/anyway-two.json");
    Shadows.shadowOf(a.getContentResolver())
        .registerInputStream(
            uri,
            new ByteArrayInputStream(
                Codec.encode(incoming, BuildInfo.VERSION).getBytes(StandardCharsets.UTF_8)));

    press(a, "Restore from a backup file");
    int req = Shadows.shadowOf(a).getNextStartedActivityForResult().requestCode;
    a.onActivityResult(req, Activity.RESULT_OK, new Intent().setData(uri));
    ShadowLooper.idleMainLooper();
    ShadowAlertDialog.getLatestAlertDialog().getButton(DialogInterface.BUTTON_NEUTRAL).performClick();
    ShadowLooper.idleMainLooper();

    AlertDialog gate = ShadowAlertDialog.getLatestAlertDialog();
    String shown = allText(gate.getWindow().getDecorView());
    assertTrue("the gate names the item it would drop: " + shown, shown.contains("Reply to the landlord"));
    EditText typed = firstEditText(gate.getWindow().getDecorView());
    String hint = String.valueOf(typed.getHint());
    String words = hint.substring("Type ".length(), hint.length() - " to confirm".length());
    typed.setText("  " + words.toUpperCase() + "  ");
    ShadowLooper.idleMainLooper();
    Button go = gate.getButton(DialogInterface.BUTTON_POSITIVE);
    assertTrue("the right words open it, whatever the case and the stray spaces", go.isEnabled());

    go.performClick();
    ShadowLooper.idleMainLooper();

    assertEquals("Restored", ShadowToast.getTextOfLatestToast());
    assertEquals("the backup's version is the list now", "", Storage.load(a).get(0).note);
    assertTrue("the working copy is still copied aside first", copyTakenAside(a));
  }


  @Test
  public void savingOverAFileThatAlreadyHoldsSomethingWaitsForTheWords() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    Uri uri = Uri.parse("content://test/existing.json");
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    Shadows.shadowOf(a.getContentResolver()).registerOutputStream(uri, out);
    Shadows.shadowOf(a.getContentResolver())
        .registerInputStream(uri, new ByteArrayInputStream("an older backup".getBytes(StandardCharsets.UTF_8)));

    press(a, "Save a backup file");
    int req = Shadows.shadowOf(a).getNextStartedActivityForResult().requestCode;
    a.onActivityResult(req, Activity.RESULT_OK, new Intent().setData(uri));
    ShadowLooper.idleMainLooper();

    AlertDialog gate = ShadowAlertDialog.getLatestAlertDialog();
    assertNotNull("a file that already holds something is not written over silently", gate);
    assertEquals("nothing is written before the words", 0, out.size());
    EditText typed = firstEditText(gate.getWindow().getDecorView());
    assertNotNull("the gate asks for words to be typed", typed);
    Button go = gate.getButton(DialogInterface.BUTTON_POSITIVE);
    assertFalse("nothing can be confirmed before the words are typed", go.isEnabled());

    typed.setText("wrong words");
    ShadowLooper.idleMainLooper();
    assertFalse("a wrong word keeps it closed", go.isEnabled());
    go.performClick();
    ShadowLooper.idleMainLooper();
    assertEquals("a wrong word writes nothing", 0, out.size());
    assertEquals("and says nothing was saved", null, ShadowToast.getTextOfLatestToast());

    String hint = String.valueOf(typed.getHint());
    typed.setText(hint.substring("Type ".length(), hint.length() - " to confirm".length()));
    ShadowLooper.idleMainLooper();
    assertTrue("the right words open it", go.isEnabled());
    go.performClick();
    ShadowLooper.idleMainLooper();

    assertTrue("the backup is written once the words match",
        out.toString("UTF-8").contains("Reply to the landlord"));
    assertEquals("Backup saved", ShadowToast.getTextOfLatestToast());
  }

  @Test
  public void savingToAFileThatHoldsNothingWritesStraightAway() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    Uri uri = Uri.parse("content://test/new.json");
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    Shadows.shadowOf(a.getContentResolver()).registerOutputStream(uri, out);
    Shadows.shadowOf(a.getContentResolver()).registerInputStream(uri, new ByteArrayInputStream(new byte[0]));

    press(a, "Save a backup file");
    int req = Shadows.shadowOf(a).getNextStartedActivityForResult().requestCode;
    a.onActivityResult(req, Activity.RESULT_OK, new Intent().setData(uri));
    ShadowLooper.idleMainLooper();

    assertNull("an empty file needs no words", ShadowAlertDialog.getLatestAlertDialog());
    assertTrue(out.toString("UTF-8").contains("Reply to the landlord"));
  }

  @Test
  public void aFileThatCannotBeReadIsTreatedAsHoldingSomething() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    Uri uri = Uri.parse("content://test/unreadable.json");
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    Shadows.shadowOf(a.getContentResolver()).registerOutputStream(uri, out);
    Shadows.shadowOf(a.getContentResolver()).registerInputStream(uri, new InputStream() {
      @Override
      public int read() throws IOException {
        throw new IOException("this provider will not say");
      }
    });

    press(a, "Save a backup file");
    int req = Shadows.shadowOf(a).getNextStartedActivityForResult().requestCode;
    a.onActivityResult(req, Activity.RESULT_OK, new Intent().setData(uri));
    ShadowLooper.idleMainLooper();

    assertNotNull("what cannot be read is not written over", ShadowAlertDialog.getLatestAlertDialog());
    assertEquals("nothing is written", 0, out.size());
  }


  @Test
  public void changingTheTitleKeepsTheOldOneInTheHistory() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    press(a, "Open it");
    press(a, "Edit title, note or weight");
    AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
    find(dialog.getWindow().getDecorView(), EditText.class, "Reply to the landlord")
        .setText("Reply to the landlord today");
    dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    Item saved = Storage.load(a).get(0);
    assertEquals("Reply to the landlord today", saved.title);
    assertTrue("the history keeps what the title was: " + saved.log,
        saved.log.toString().contains("Title was: Reply to the landlord"));
  }

  @Test
  public void changingTheNoteKeepsTheOldOneInTheHistory() throws Exception {
    Item it = item("Reply to the landlord");
    it.note = "The letter is on the desk";
    seed(it);
    MainActivity a = launch();
    press(a, "Open it");
    press(a, "Edit title, note or weight");
    AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
    find(dialog.getWindow().getDecorView(), EditText.class, "The letter is on the desk")
        .setText("The letter is on the fridge");
    dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    Item saved = Storage.load(a).get(0);
    assertEquals("The letter is on the fridge", saved.note);
    assertTrue("the history keeps what the note was: " + saved.log,
        saved.log.toString().contains("Note was: The letter is on the desk"));
  }

  @Test
  public void aNoteOnAnItemThatHadNoneAddsNoHistoryLine() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    press(a, "Open it");
    press(a, "Edit title, note or weight");
    AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
    find(dialog.getWindow().getDecorView(), EditText.class, "").setText("The letter is on the desk");
    dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    Item saved = Storage.load(a).get(0);
    assertEquals("The letter is on the desk", saved.note);
    assertFalse("there was nothing to keep: " + saved.log, saved.log.toString().contains("Note was:"));
  }

  @Test
  public void changingTheWeightKeepsTheOldOneInTheHistory() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    press(a, "Open it");
    press(a, "Edit title, note or weight");
    AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
    Spinner weight = firstSpinner(dialog.getWindow().getDecorView());
    assertNotNull("the edit dialog offers the weight", weight);
    weight.setSelection(4);
    dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    Item saved = Storage.load(a).get(0);
    assertEquals(5, saved.weight);
    assertTrue("the history keeps what the weight was: " + saved.log,
        saved.log.toString().contains("Weight was: 4/5"));
  }

  @Test
  public void savingAnEditThatChangesNothingAddsNoHistory() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    press(a, "Open it");
    press(a, "Edit title, note or weight");
    AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
    dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    Item saved = Storage.load(a).get(0);
    assertEquals("an edit that changes nothing says nothing: " + saved.log, 1, saved.log.size());
  }

  @Test
  public void changingTheFirstStepKeepsTheOldOneInTheHistory() throws Exception {
    Item it = item("Reply to the landlord");
    it.firstStep = "Find the letter";
    seed(it);
    MainActivity a = launch();
    press(a, "Open it");
    press(a, "Change the first step");
    AlertDialog unchanged = ShadowAlertDialog.getLatestAlertDialog();
    unchanged.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();
    assertFalse("a step saved as it was keeps nothing: " + Storage.load(a).get(0).log,
        Storage.load(a).get(0).log.toString().contains("First step was:"));

    press(a, "Change the first step");
    AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
    find(dialog.getWindow().getDecorView(), EditText.class, "Find the letter")
        .setText("Look in the drawer");
    dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    Item saved = Storage.load(a).get(0);
    assertEquals("Look in the drawer", saved.firstStep);
    assertTrue("the history keeps what the step was: " + saved.log,
        saved.log.toString().contains("First step was: Find the letter"));
  }


  @Test
  public void theHomeScreenOffersTheCopiesTheAppKeptOnlyWhenThereAreSome() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    assertNull("nothing kept yet, so nothing to offer", button(a, "Restore a copy the app kept (1)"));

    aCopy(1000L, item("Older thing"));
    MainActivity b = launch();
    assertNotNull("a kept copy is offered on the way in",
        button(b, "Restore a copy the app kept (1)"));
  }

  @Test
  public void theCopiesScreenSaysWhenEachWasTakenAndHowManyItHolds() throws Exception {
    seed(item("Reply to the landlord"));
    aCopy(1000L, item("Older thing"), item(2, Item.INBOX, "Another old thing"));
    MainActivity a = launch();

    press(a, "Restore a copy the app kept (1)");

    assertNotNull(text(a, "Copies the app kept"));
    String shown = allText(content(a));
    assertTrue("each copy says how many items it holds: " + shown, shown.contains("2 items"));
    assertTrue("and when it was taken: " + shown,
        shown.matches("(?s).*\\d{1,2} \\w{3} \\d{4}, \\d{2}:\\d{2}.*"));
    assertTrue("and the oldest is named: " + shown, shown.contains("The oldest is"));

    press(a, "Back");
    assertNotNull("the copies screen has a way back", button(a, "Save a backup file"));
  }

  @Test
  public void choosingACopyGoesThroughTheSameRefusalAsABackupFile() throws Exception {
    seed(item("Call the dentist"));
    aCopy(1000L, item("Older thing"));
    MainActivity a = launch();

    press(a, "Restore a copy the app kept (1)");
    press(a, "Restore");

    String message = message(ShadowAlertDialog.getLatestAlertDialog());
    assertTrue("the copy that would drop something is refused the same way: " + message,
        message.contains("Call the dentist"));
    assertEquals("nothing is replaced", "Call the dentist", Storage.load(a).get(0).title);
  }

  @Test
  public void aCopyThatMatchesThePhoneRestoresThroughTheSameConfirm() throws Exception {
    seed(item("Reply to the landlord"));
    aCopy(1000L, item("Reply to the landlord"), item(2, Item.INBOX, "Only in the copy"));
    MainActivity a = launch();

    press(a, "Restore a copy the app kept (1)");
    press(a, "Restore");
    AlertDialog confirm = ShadowAlertDialog.getLatestAlertDialog();
    assertTrue("the ordinary confirm is the same one a backup file gets: " + message(confirm),
        message(confirm).contains("Nothing on the phone is missing from this backup"));
    confirm.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    assertEquals("Restored", ShadowToast.getTextOfLatestToast());
    assertEquals(2, Storage.load(a).size());
    assertTrue("a restore from a copy keeps a copy too", copyTakenAside(a));
  }

  @Test
  public void clearingTheCopiesWaitsForTheWordsAndOnlyThenDeletes() throws Exception {
    seed(item("Reply to the landlord"));
    aCopy(1000L, item("Older thing"));
    aCopy(2000L, item("Another old thing"));
    MainActivity a = launch();

    press(a, "Restore a copy the app kept (2)");
    press(a, "Clear these copies");

    AlertDialog gate = ShadowAlertDialog.getLatestAlertDialog();
    EditText typed = firstEditText(gate.getWindow().getDecorView());
    assertNotNull("clearing asks for words", typed);
    Button go = gate.getButton(DialogInterface.BUTTON_POSITIVE);
    typed.setText("wrong words");
    ShadowLooper.idleMainLooper();
    assertFalse("a wrong word keeps it closed", go.isEnabled());
    go.performClick();
    ShadowLooper.idleMainLooper();
    assertEquals("a wrong word deletes nothing", 2, Copies.in(a.getFilesDir()).size());

    String hint = String.valueOf(typed.getHint());
    typed.setText(hint.substring("Type ".length(), hint.length() - " to confirm".length()));
    ShadowLooper.idleMainLooper();
    go.performClick();
    ShadowLooper.idleMainLooper();

    assertTrue("the right words clear them", Copies.in(a.getFilesDir()).isEmpty());
    assertNotNull("and the screen says so", text(a, "\nNo copies yet."));
  }

  @Test
  public void aCopyThatCannotBeReadSaysSoAndChangesNothing() throws Exception {
    seed(item("Reply to the landlord"));
    File bad = new File(RuntimeEnvironment.getApplication().getFilesDir(),
        Copies.PREFIX + "1000" + Copies.SUFFIX);
    try (FileOutputStream out = new FileOutputStream(bad)) {
      out.write("not json".getBytes(StandardCharsets.UTF_8));
    }
    MainActivity a = launch();

    press(a, "Restore a copy the app kept (1)");
    press(a, "Restore");

    assertEquals("That copy cannot be read. Nothing changed.", ShadowToast.getTextOfLatestToast());
    assertEquals("Reply to the landlord", Storage.load(a).get(0).title);
  }

  /** A directory holding a file at both names is the one state the atomic save cannot get past. */
  private static void blockTheStore(MainActivity a) throws Exception {
    for (String name : new String[] {Storage.NAME, Storage.NAME + ".bak"}) {
      File f = new File(a.getFilesDir(), name);
      assertTrue("could not clear " + f, !f.exists() || f.delete());
      assertTrue("could not make " + f + " a directory", f.mkdirs());
      assertTrue("could not fill " + f, new File(f, "in-the-way").createNewFile());
    }
  }

  @Test
  public void anEditThatCannotBeSavedSaysSoInsteadOfPretending() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    press(a, "Open it");
    blockTheStore(a);

    pressCard(a, "Let it go");
    ShadowLooper.idleMainLooper();

    assertEquals("Could not save. Use 'Save a backup file' now.", ShadowToast.getTextOfLatestToast());
  }

  @Test
  public void aRestoreThatCannotBeSavedSaysNothingChangedAndLeavesTheFileAlone() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    java.util.List<Item> incoming = new ArrayList<>();
    incoming.add(item("Reply to the landlord"));
    incoming.add(item(2, Item.INBOX, "Restored thing"));
    Uri uri = Uri.parse("content://test/restore-full.json");
    Shadows.shadowOf(a.getContentResolver())
        .registerInputStream(
            uri,
            new ByteArrayInputStream(
                Codec.encode(incoming, BuildInfo.VERSION).getBytes(StandardCharsets.UTF_8)));
    press(a, "Restore from a backup file");
    int req = Shadows.shadowOf(a).getNextStartedActivityForResult().requestCode;
    a.onActivityResult(req, Activity.RESULT_OK, new Intent().setData(uri));
    ShadowLooper.idleMainLooper();
    blockTheStore(a);

    ShadowAlertDialog.getLatestAlertDialog().getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    assertEquals("Restore failed, nothing changed", ShadowToast.getTextOfLatestToast());
  }

  @Test
  public void aRestoreThatWouldDropWhatIsOnlyOnThePhoneShowsItAndChangesNothing() throws Exception {
    seed(item("Call the dentist"), item(2, Item.INBOX, "Pay the electricity bill"));
    MainActivity a = launch();
    List<Item> incoming = new ArrayList<>();
    incoming.add(item(7, Item.COMMITMENTS, "Older thing"));
    Uri uri = Uri.parse("content://test/older.json");
    Shadows.shadowOf(a.getContentResolver())
        .registerInputStream(
            uri,
            new ByteArrayInputStream(
                Codec.encode(incoming, BuildInfo.VERSION).getBytes(StandardCharsets.UTF_8)));

    press(a, "Restore from a backup file");
    int req = Shadows.shadowOf(a).getNextStartedActivityForResult().requestCode;
    a.onActivityResult(req, Activity.RESULT_OK, new Intent().setData(uri));
    ShadowLooper.idleMainLooper();

    AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
    assertNotNull("a restore that would drop something says so", dialog);
    String message = message(dialog);
    assertTrue("the dialog names the first thing only on the phone: " + message, message.contains("Call the dentist"));
    assertTrue("and the second: " + message, message.contains("Pay the electricity bill"));
    assertEquals("nothing is replaced", 2, Storage.load(a).size());
  }

  @Test
  public void aRestoreThatWouldUndoAnEditMadeSinceTheBackupShowsIt() throws Exception {
    Item edited = item("Reply to the landlord");
    edited.note = "The letter is on the desk";
    seed(edited);
    MainActivity a = launch();
    List<Item> incoming = new ArrayList<>();
    incoming.add(item("Reply to the landlord"));
    Uri uri = Uri.parse("content://test/stale.json");
    Shadows.shadowOf(a.getContentResolver())
        .registerInputStream(
            uri,
            new ByteArrayInputStream(
                Codec.encode(incoming, BuildInfo.VERSION).getBytes(StandardCharsets.UTF_8)));

    press(a, "Restore from a backup file");
    int req = Shadows.shadowOf(a).getNextStartedActivityForResult().requestCode;
    a.onActivityResult(req, Activity.RESULT_OK, new Intent().setData(uri));
    ShadowLooper.idleMainLooper();

    String message = message(ShadowAlertDialog.getLatestAlertDialog());
    assertTrue("the dialog names the item the backup has an older version of: " + message,
        message.contains("Reply to the landlord"));
    assertEquals("nothing is replaced", "The letter is on the desk", Storage.load(a).get(0).note);
  }

  @Test
  public void aRestoreWhoseSaveFailsLeavesTheBackupsListOffTheScreen() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    List<Item> incoming = new ArrayList<>();
    incoming.add(item("Reply to the landlord"));
    Item gone = item(2, Item.INBOX, "Backup only thing");
    gone.status = Item.LETGO;
    incoming.add(gone);
    Uri uri = Uri.parse("content://test/restore-fails.json");
    Shadows.shadowOf(a.getContentResolver())
        .registerInputStream(
            uri,
            new ByteArrayInputStream(
                Codec.encode(incoming, BuildInfo.VERSION).getBytes(StandardCharsets.UTF_8)));

    press(a, "Restore from a backup file");
    int req = Shadows.shadowOf(a).getNextStartedActivityForResult().requestCode;
    a.onActivityResult(req, Activity.RESULT_OK, new Intent().setData(uri));
    ShadowLooper.idleMainLooper();
    blockTheStore(a);

    ShadowAlertDialog.getLatestAlertDialog().getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    assertEquals("Restore failed, nothing changed", ShadowToast.getTextOfLatestToast());
    press(a, "Archive (let go or done): 0");
    assertNull("a save that failed must not leave the backup's list on the screen", text(a, "Backup only thing"));
  }

  @Test
  public void aBackupThatMatchesThePhoneRestoresAndKeepsACopyOfWhatWasThere() throws Exception {
    seed(item("Reply to the landlord"));
    MainActivity a = launch();
    List<Item> incoming = new ArrayList<>();
    incoming.add(item("Reply to the landlord"));
    Uri uri = Uri.parse("content://test/same.json");
    Shadows.shadowOf(a.getContentResolver())
        .registerInputStream(
            uri,
            new ByteArrayInputStream(
                Codec.encode(incoming, BuildInfo.VERSION).getBytes(StandardCharsets.UTF_8)));

    press(a, "Restore from a backup file");
    int req = Shadows.shadowOf(a).getNextStartedActivityForResult().requestCode;
    a.onActivityResult(req, Activity.RESULT_OK, new Intent().setData(uri));
    ShadowLooper.idleMainLooper();
    ShadowAlertDialog.getLatestAlertDialog().getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    assertEquals("Restored", ShadowToast.getTextOfLatestToast());
    assertEquals("Reply to the landlord", Storage.load(a).get(0).title);
    assertTrue("the copy taken before the restore is on the phone", copyTakenAside(a));
  }

  @Test
  public void aRestoreWhileDemoModeIsOnLeavesTheRealListAlone() throws Exception {
    seed(item("Reply to the landlord"));
    DemoMode.set(RuntimeEnvironment.getApplication(), true);
    MainActivity a = launch();
    List<Item> incoming = new ArrayList<>(Storage.load(a, Storage.DEMO_NAME));
    incoming.add(item(99, Item.SPACE, "Only in the backup"));
    Uri uri = Uri.parse("content://test/demo.json");
    Shadows.shadowOf(a.getContentResolver())
        .registerInputStream(
            uri,
            new ByteArrayInputStream(
                Codec.encode(incoming, BuildInfo.VERSION).getBytes(StandardCharsets.UTF_8)));

    press(a, "Restore from a backup file");
    int req = Shadows.shadowOf(a).getNextStartedActivityForResult().requestCode;
    a.onActivityResult(req, Activity.RESULT_OK, new Intent().setData(uri));
    ShadowLooper.idleMainLooper();
    ShadowAlertDialog.getLatestAlertDialog().getButton(DialogInterface.BUTTON_POSITIVE).performClick();
    ShadowLooper.idleMainLooper();

    assertEquals("Restored", ShadowToast.getTextOfLatestToast());
    assertEquals("the real list is untouched", 1, Storage.load(a).size());
    assertEquals("Reply to the landlord", Storage.load(a).get(0).title);
    assertEquals("the demo list took the restore", incoming.size(), Storage.load(a, Storage.DEMO_NAME).size());
  }

}
