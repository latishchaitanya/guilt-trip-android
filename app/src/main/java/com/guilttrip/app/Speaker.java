package com.guilttrip.app;

import android.content.Context;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

/**
 * "Roast out loud": reads a roast with the phone's own text-to-speech voice (no internet).
 * All roasts are in English letters, so an Indian-English voice reads every language best.
 */
public final class Speaker {
    private static TextToSpeech tts;
    private static boolean ready;
    private static String pending;

    private Speaker() {}

    public static synchronized void say(Context c, String text) {
        if (text == null || text.isEmpty()) return;
        if (tts == null) {
            pending = text;
            tts = new TextToSpeech(c.getApplicationContext(), status -> {
                synchronized (Speaker.class) {
                    ready = status == TextToSpeech.SUCCESS;
                    if (ready) {
                        int r = tts.setLanguage(new Locale("en", "IN"));
                        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                            tts.setLanguage(Locale.ENGLISH);
                        }
                        tts.setSpeechRate(1.05f);
                        if (pending != null) speak(pending);
                    }
                    pending = null;
                }
            });
            return;
        }
        if (ready) speak(text);
        else pending = text;
    }

    private static void speak(String text) {
        tts.speak(text.replace("“", "").replace("”", ""), TextToSpeech.QUEUE_FLUSH, null, "roast");
    }

    public static synchronized void shutdown() {
        if (tts != null) tts.shutdown();
        tts = null;
        ready = false;
    }
}
