package com.panamamatrix.app;

import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.panamamatrix.app.ui.MainActivity;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;

@RunWith(AndroidJUnit4.class)
public class MainActivitySmokeTest {

    @Rule
    public ActivityScenarioRule<MainActivity> activityRule =
            new ActivityScenarioRule<>(MainActivity.class);

    @Test
    public void bottomNavigationSwitchesToBlackScholesAndCalculates() {
        onView(withId(R.id.nav_black_scholes)).perform(click());
        onView(withId(R.id.btnExampleBs)).perform(click());
        onView(withId(R.id.btnCalculateBs)).perform(click());
        onView(withId(R.id.tvCallPrice)).check(matches(isDisplayed()));
    }
}
