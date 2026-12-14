package com.example.app.components;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;

/** EmptyState's variants. Listed in META-INF/services; a new component's variants go beside it, listed there too. */
public final class EmptyStateVariants implements VariantSet {

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec empty = catalog.component("Views", "EmptyState")
                .description("What a view shows when it has nothing yet: a title, and a line that says what to do.");

        empty.variant("Title alone", () -> new EmptyState("No notes yet", ""))
                .description("Without the line, the title stands alone.");

        empty.variant("With a line", () -> new EmptyState("No notes yet", "Press New to write the first one."))
                .description("The line says what to do next.");

        empty.variantWith("Any text", ctx -> {
            EmptyState node = new EmptyState();
            node.titleProperty().bind(ctx.text("Title", "Nothing to show"));
            node.detailProperty().bind(ctx.text("Line",
                    "A longer line wraps within the width the view gives it, and stays centred under the title."));
            return node;
        }).description("A title and a line of your own: the line wraps, the title does not.");
    }
}
