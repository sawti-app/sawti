package com.mostafa.music;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Bundle;
import androidx.core.app.NotificationCompat;
import androidx.core.graphics.drawable.IconCompat;
import androidx.media3.session.CommandButton;
import androidx.media3.session.MediaNotification;
import androidx.media3.session.MediaSession;

/** An ActionFactory with the exact Java signatures, so the provider can build a real notification. */
public final class NotifHelper {
  public static MediaNotification.Provider.Callback callback() {
    return new MediaNotification.Provider.Callback() {
      @Override public void onNotificationChanged(MediaNotification n) { }
    };
  }

  public static MediaNotification.ActionFactory factory() {
    return new MediaNotification.ActionFactory() {
      @Override public NotificationCompat.Action createMediaAction(MediaSession session, IconCompat icon, CharSequence title, int command) {
        return new NotificationCompat.Action.Builder(0, title, null).build();
      }
      @Override public NotificationCompat.Action createCustomAction(MediaSession session, IconCompat icon, CharSequence title, String action, Bundle extras) {
        return new NotificationCompat.Action.Builder(0, title, null).build();
      }
      @Override public NotificationCompat.Action createCustomActionFromCustomCommandButton(MediaSession session, CommandButton button) {
        return new NotificationCompat.Action.Builder(0, "", null).build();
      }
      @Override public PendingIntent createMediaActionPendingIntent(MediaSession session, int command) {
        return PendingIntent.getActivity(session.getPlayer().getApplicationLooper() == null ? null : null,
            command, new Intent(), PendingIntent.FLAG_IMMUTABLE);
      }
    };
  }
}
