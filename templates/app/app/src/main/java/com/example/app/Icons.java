package com.example.app;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javafx.scene.image.Image;

/** The app's icon at each size the build makes from brand/icon.png, for windows. */
public final class Icons {

    private static final int[] SIZES = {16, 32, 48, 64, 128, 256};

    private Icons() {
    }

    public static List<Image> all() {
        List<Image> icons = new ArrayList<>();
        for (int size : SIZES) {
            Image icon = sized(size);
            if (icon != null) icons.add(icon);
        }
        return icons;
    }

    /** The icon at {@code size} pixels, or null when the build did not make it. */
    public static Image sized(int size) {
        InputStream in = Icons.class.getResourceAsStream("/icons/app-" + size + ".png");
        return in == null ? null : new Image(in);
    }
}
