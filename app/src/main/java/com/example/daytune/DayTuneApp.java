package com.example.daytune;

import android.app.Application;

import androidx.emoji2.bundled.BundledEmojiCompatConfig;
import androidx.emoji2.text.EmojiCompat;

/**
 * Application entry point.
 *
 * Initializes EmojiCompat with the bundled emoji font so emoji characters render correctly
 * even on emulators/devices that don't ship with a full emoji font.
 */
public class DayTuneApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        // Bundled config ships a known-good emoji font (Noto Color Emoji)
        // so we are not dependent on the system font support.
        EmojiCompat.Config config = new BundledEmojiCompatConfig(this)
                .setReplaceAll(true);

        EmojiCompat.init(config);
    }
}
