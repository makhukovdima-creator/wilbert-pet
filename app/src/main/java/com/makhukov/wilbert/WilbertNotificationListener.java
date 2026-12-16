package com.makhukov.wilbert;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/**
 * Ловит уведомления и музыку, чтобы Wilbert мог комментировать.
 */
public class WilbertNotificationListener extends NotificationListenerService {

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        PetService.onSystemNotification(sbn);
    }
}
