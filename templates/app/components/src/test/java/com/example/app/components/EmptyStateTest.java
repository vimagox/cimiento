package com.example.app.components;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.BeforeClass;
import org.junit.Test;
import org.testfx.api.FxToolkit;

public class EmptyStateTest {

    @BeforeClass
    public static void javafx() throws Exception {
        FxToolkit.registerPrimaryStage();
    }

    @Test
    public void withoutALineTheTitleStandsAlone() {
        EmptyState empty = new EmptyState("Nothing yet", "");
        assertEquals("Nothing yet", empty.getTitle());
        assertFalse(empty.getChildren().get(1).isManaged());
        empty.setDetail("Add the first one.");
        assertTrue(empty.getChildren().get(1).isManaged());
    }
}
