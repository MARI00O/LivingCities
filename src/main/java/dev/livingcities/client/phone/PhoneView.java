package dev.livingcities.client.phone;

import dev.livingcities.phone.PhoneApp;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.Map;

/** One page of the phone: the home screen, an app or a page inside an app (Stage 11). */
public abstract class PhoneView {
    /** Scroll position of a list of this view. */
    public static final class Scroll {
        float pos;
        float target;
        int content;
        int height;
        int max;
        int x1;
        boolean stick;
    }

    protected final PhoneScreen screen;
    private final Map<String, Scroll> scrolls = new HashMap<>();
    private final Map<String, EditBox> fields = new HashMap<>();

    protected PhoneView(PhoneScreen screen) {
        this.screen = screen;
    }

    /** The app this view belongs to (the server refreshes that app's data while it is shown). */
    public abstract PhoneApp app();

    public abstract void render(PhoneUi ui);

    /** Called when the view becomes the top page. */
    public void shown() {
    }

    /** Back inside the view (closing a panel); {@code true} if handled. */
    public boolean back() {
        return false;
    }

    public int background() {
        return PhoneUi.BG;
    }

    /** Light status bar text (dark backgrounds). */
    public boolean darkBackground() {
        return false;
    }

    Scroll scroll(String id) {
        return scrolls.computeIfAbsent(id, key -> new Scroll());
    }

    protected void resetScroll(String id) {
        scrolls.remove(id);
    }

    EditBox field(String id, Font font, int maxLength) {
        return fields.computeIfAbsent(id, key -> {
            EditBox box = new EditBox(font, 0, 0, 100, 10, Component.empty());
            box.setBordered(false);
            box.setMaxLength(maxLength);
            box.setTextColor(PhoneUi.TEXT);
            box.setTextColorUneditable(PhoneUi.SUB);
            return box;
        });
    }

    protected String fieldValue(String id) {
        EditBox box = fields.get(id);
        return box == null ? "" : box.getValue();
    }

    protected void setField(String id, String value) {
        field(id, net.minecraft.client.Minecraft.getInstance().font, 256).setValue(value);
    }
}
