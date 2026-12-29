package com.vanipy.tumbuh;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.RemoteViews;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * What the widget draws at each grid span it can be given: which of the three layouts the span
 * earns, the words in it, and the box those words have to fit inside. The PNG is kept as an
 * artifact for the eye, but nothing here passes on the size of a file.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WidgetRenderTest {
    // The made-up profile: twelve open items (3 commitments, 4 inbox, 2 space, 3 people) and its
    // heaviest one, which is what the widget names first.
    private static final String START = "Reply to Rani about the workshop";
    private static final String STEP = "First step: Write two honest sentences";
    private static final String COUNTS = "Commitments 3  \u00b7  Inbox 4  \u00b7  Space 2  \u00b7  People 3";
    private static final int OPEN = 12;

    private int w;
    private int h;

    /** Lays the widget out at this cell size, keeps the PNG, and hands back the view tree to check. */
    private View render(RemoteViews rv, Context c, String outName) throws Exception {
        View v = rv.apply(c, new FrameLayout(c));
        v.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, v.getMeasuredHeight());
        Bitmap bmp = Bitmap.createBitmap(w, v.getMeasuredHeight(), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        File out = new File("build/widget-snapshots", outName);
        out.getParentFile().mkdirs();
        try (FileOutputStream fos = new FileOutputStream(out)) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        }
        return v;
    }

    /** The words have to fit the view they are in: a line cut off at the cell edge is a bug, not a crop. */
    private void assertWordsFit(String where, TextView line) {
        if (line.getVisibility() != View.VISIBLE) return;
        android.text.Layout layout = line.getLayout();
        assertTrue(where + ": no text was laid out", layout != null);
        assertTrue(
            where + ": \"" + line.getText() + "\" is cut off",
            layout.getHeight() <= line.getMeasuredHeight());
    }

    private static TextView text(View root, int id) {
        return root.findViewById(id);
    }

    /** The cell is the whole box: the root fills it, and each line stays inside the box that holds it. */
    private void assertFits(String where, View root, TextView line) {
        assertEquals(where + ": the root does not fill the cell", w, root.getMeasuredWidth());
        assertEquals(where + ": the root does not fill the cell", h, root.getMeasuredHeight());
        String words = String.valueOf(line.getText());
        assertTrue(where + ": nothing was measured for \"" + words + "\"", line.getMeasuredWidth() > 0);
        assertTrue(where + ": nothing was measured for \"" + words + "\"", line.getMeasuredHeight() > 0);
        assertTrue(
            where + ": \"" + words + "\" is wider than the cell",
            line.getMeasuredWidth() <= root.getMeasuredWidth());
        View box = (View) line.getParent();
        assertTrue(
            where + ": \"" + words + "\" runs past the box that holds it",
            line.getBottom() <= box.getMeasuredHeight());
    }

    @Test
    @Config(qualifiers = "mdpi")
    public void everyGridSpanGetsTheLayoutItEarnsAndFitsInIt() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        DemoMode.set(c, true);
        for (int columns = 1; columns <= 5; columns++) {
            for (int rows = 1; rows <= 6; rows++) {
                String span = columns + "x" + rows;
                w = columns * 73 - 16;
                h = rows * 96 - 16;
                Bundle options = new Bundle();
                options.putInt(android.appwidget.AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, w);
                options.putInt(android.appwidget.AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, h);

                View v = render(TumbuhWidgetProvider.buildViews(c, options), c, "span-" + span + ".png");

                TextView title = text(v, R.id.widget_step_title);
                TextView detail = text(v, R.id.widget_step_detail);
                TextView counts = text(v, R.id.widget_counts);
                assertEquals(span + ": the demo badge is never shown", View.GONE, v.findViewById(R.id.widget_demo_badge).getVisibility());
                if (w < 100) {
                    // One cell wide: the counter, not the step.
                    assertEquals(span + ": the counter shows how many are open", String.valueOf(OPEN), title.getText());
                    assertEquals(span + ": the counter says what the number is", "open", detail.getText());
                    assertEquals(span + ": the counter has no room for the four areas", View.GONE, counts.getVisibility());
                } else {
                    assertEquals(span + ": the step is named", START, title.getText());
                    assertEquals(span + ": the step is named with its first step", STEP, detail.getText());
                    assertEquals(
                        span + ": the four area counts are written",
                        COUNTS,
                        counts.getText());
                    assertEquals(
                        span + ": the counts are only shown where there is height for them",
                        h < 110 ? View.GONE : View.VISIBLE,
                        counts.getVisibility());
                }
                assertFits(span + " title", v, title);
                assertFits(span + " detail", v, detail);
                assertWordsFit(span + " title", title);
                assertWordsFit(span + " detail", detail);
                // A view that is GONE is not measured, so there is no box to check.
                if (counts.getVisibility() == View.VISIBLE) assertFits(span + " counts", v, counts);
            }
        }
        DemoMode.set(c, false);
    }

    @Test
    @Config(qualifiers = "mdpi")
    public void theCounterAndTheStripAreDrawnAtTheirOwnSizes() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        DemoMode.set(c, true);
        Bundle options = new Bundle();
        options.putInt(android.appwidget.AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 64);
        options.putInt(android.appwidget.AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 64);

        w = 48; h = 48;
        View counter = render(TumbuhWidgetProvider.buildViews(c, options), c, "widget-counter-48dp.png");
        assertEquals("48dp: the counter shows the open total", String.valueOf(OPEN), text(counter, R.id.widget_step_title).getText());
        assertFits("48dp title", counter, text(counter, R.id.widget_step_title));

        w = 64; h = 64;
        View bigger = render(TumbuhWidgetProvider.buildViews(c, options), c, "widget-counter-64dp.png");
        assertEquals("64dp: still the counter", String.valueOf(OPEN), text(bigger, R.id.widget_step_title).getText());

        options.putInt(android.appwidget.AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 350);
        w = 350;
        View strip = render(TumbuhWidgetProvider.buildViews(c, options), c, "widget-strip-350x64dp.png");
        assertEquals("a wide, short cell names the step", START, text(strip, R.id.widget_step_title).getText());
        assertEquals("a wide, short cell hides the counts", View.GONE, text(strip, R.id.widget_counts).getVisibility());

        options.putInt(android.appwidget.AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 180);
        h = 180;
        View expanded = render(TumbuhWidgetProvider.buildViews(c, options), c, "widget-expanded-350x180dp.png");
        assertEquals("a tall cell names the step", START, text(expanded, R.id.widget_step_title).getText());
        assertEquals("a tall cell shows the counts", View.VISIBLE, text(expanded, R.id.widget_counts).getVisibility());
        assertFits("expanded counts", expanded, text(expanded, R.id.widget_counts));
        DemoMode.set(c, false);
    }

    @Test
    public void theWidgetNamesTheHeaviestMadeUpItemInDemoMode() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        DemoMode.set(c, true);
        w = 320; h = 220;
        View v = render(TumbuhWidgetProvider.buildViews(c), c, "widget-demo.png");

        assertEquals(START, text(v, R.id.widget_step_title).getText());
        List<Item> demo = Storage.load(c, Storage.DEMO_NAME);
        assertEquals(14, demo.size());
        assertEquals(START, Triage.startHere(demo).title);
        c.getSharedPreferences("tumbuh_prefs", Context.MODE_PRIVATE).edit().clear().commit();
        new File(c.getFilesDir(), Storage.DEMO_NAME).delete();
    }

    @Test
    public void withNothingAddedTheWidgetSaysSoRatherThanShowingAnEmptyCard() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        w = 320; h = 220;
        View v = render(TumbuhWidgetProvider.buildViews(c), c, "widget-empty.png");

        assertEquals("Nothing here yet", text(v, R.id.widget_step_title).getText());
        assertEquals(
            "Open tumbuh and add whatever is weighing on you.",
            text(v, R.id.widget_step_detail).getText());
        assertEquals("Commitments 0  \u00b7  Inbox 0  \u00b7  Space 0  \u00b7  People 0", text(v, R.id.widget_counts).getText());
    }

    @Test
    public void demoModeNeverTouchesRealStore() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        DemoMode.set(c, true);
        Item extra = new Item();
        extra.id = 99; extra.area = Item.SPACE; extra.title = "Edited in demo";
        List<Item> demo = Storage.load(c, Storage.DEMO_NAME);
        demo.add(extra);
        Storage.save(c, Storage.DEMO_NAME, demo);
        assertTrue(Storage.load(c, Storage.NAME).isEmpty());
        c.getSharedPreferences("tumbuh_prefs", Context.MODE_PRIVATE).edit().clear().commit();
        new File(c.getFilesDir(), Storage.DEMO_NAME).delete();
    }
}
