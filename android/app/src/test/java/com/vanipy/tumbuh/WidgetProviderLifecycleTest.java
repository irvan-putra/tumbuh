package com.vanipy.tumbuh;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowAppWidgetManager;

/** The widget's own lifecycle: the calls Android makes on it, and the empty case it draws. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WidgetProviderLifecycleTest {

  private final Context context = RuntimeEnvironment.getApplication();

  private static String findText(View v, int id) {
    TextView t = v.findViewById(id);
    return t == null ? null : t.getText().toString();
  }

  @Test
  public void withNothingAddedTheWidgetSaysSoRatherThanShowingAnEmptyCard() {
    Bundle tall = new Bundle();
    tall.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 220);
    tall.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320);
    android.widget.RemoteViews rv = TumbuhWidgetProvider.buildViews(context, tall);
    FrameLayout parent = new FrameLayout(context);
    View v = rv.apply(context, parent);

    assertEquals("Nothing here yet", findText(v, R.id.widget_step_title));
    assertEquals("Open tumbuh and add whatever is weighing on you.", findText(v, R.id.widget_step_detail));
  }

  @Test
  public void updatingAWidgetOnTheHomeScreenDrawsIt() {
    AppWidgetManager mgr = AppWidgetManager.getInstance(context);
    ShadowAppWidgetManager shadow = Shadows.shadowOf(mgr);
    int id = shadow.createWidget(TumbuhWidgetProvider.class, R.layout.widget_tumbuh);

    new TumbuhWidgetProvider().onUpdate(context, mgr, new int[] {id});
    new TumbuhWidgetProvider().onAppWidgetOptionsChanged(context, mgr, id, new Bundle());

    assertNotNull("the widget was given its views", shadow.getViewFor(id));
  }

  @Test
  public void updateAllRedrawsEveryPlacedWidget() {
    AppWidgetManager mgr = AppWidgetManager.getInstance(context);
    ShadowAppWidgetManager shadow = Shadows.shadowOf(mgr);
    int id = shadow.createWidget(TumbuhWidgetProvider.class, R.layout.widget_tumbuh);

    TumbuhWidgetProvider.updateAll(context);

    assertNotNull(shadow.getViewFor(id));
  }
  @Test
  public void withAnItemTheWidgetNamesItAndItsArea() throws Exception {
    Item it = new Item();
    it.id = 1;
    it.title = "Reply to the landlord";
    it.area = Item.COMMITMENTS;
    it.weight = 4;
    Storage.save(context, java.util.Collections.singletonList(it));

    Bundle tall = new Bundle();
    tall.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 220);
    tall.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320);
    android.widget.RemoteViews rv = TumbuhWidgetProvider.buildViews(context, tall);
    View v = rv.apply(context, new FrameLayout(context));

    assertEquals("Reply to the landlord", findText(v, R.id.widget_step_title));
    assertEquals("Commitments  -  weight 4/5", findText(v, R.id.widget_step_detail));
  }
}
