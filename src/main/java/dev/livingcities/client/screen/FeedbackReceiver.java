package dev.livingcities.client.screen;

import net.minecraft.network.chat.Component;

/** A screen that shows server feedback (operation results) in its own status line. */
public interface FeedbackReceiver {
    void showFeedback(Component message, boolean success);
}
