package org.vaadin.example.gridvisibility;

import java.util.ArrayList;
import java.util.List;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.messages.MessageList;
import com.vaadin.flow.component.messages.MessageListItem;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

/**
 * MessageList sends its items and their text to its connector
 * ({@code MessageListJs}: setItems, addItems, setItemText, appendItemText).
 * This is component data that can be confidential, so it must not reach the
 * browser while the list is hidden. In 25.4.0-rc4 these are element calls,
 * which Flow holds while the element is hidden. A connector call with data
 * through the page would be sent at once (see vaadin/flow-components#10891,
 * which keeps MessageList on element calls for this reason).
 * <p>
 * The strings SECRET-ML* are markers: the test looks for them in the server
 * responses.
 */
@AnonymousAllowed @Route("message-list-visibility")
public class MessageListVisibilityView extends VerticalLayout {

    public MessageListVisibilityView() {
        add(new H2("MessageList data while hidden"));
        add(new Paragraph("Runs with vaadin.contentSecurityPolicy=strict. "
                + "No SECRET-ML marker may be sent while its list is "
                + "hidden."));
        hiddenFromStart();
        setItemsWhileHidden();
        streamWhileHidden();
        hiddenParent();
        removedWhileHidden();
        markdownWhileHidden();
        streamAfterShown();
        add(new Paragraph("End of cases"));
    }

    // ML1: hidden from the start with items
    private void hiddenFromStart() {
        MessageList list = list("ml1-list",
                new MessageListItem("SECRET-ML1 first", null, "Ada"));
        list.setVisible(false);
        section("ML1. Hidden from the start", list,
                button("ml1-show", "Show", () -> list.setVisible(true)));
    }

    // ML2: hide, then setItems
    private void setItemsWhileHidden() {
        MessageList list = list("ml2-list",
                new MessageListItem("ml2 public", null, "Ada"));
        section("ML2. Hide, then setItems", list,
                button("ml2-hide-set", "Hide and set items", () -> {
                    list.setVisible(false);
                    list.setItems(new MessageListItem("SECRET-ML2 new", null,
                            "Bob"));
                }), button("ml2-show", "Show", () -> list.setVisible(true)));
    }

    // ML3: hide, then stream text into an item (appendText, in two
    // requests) and add an item (addItem)
    private void streamWhileHidden() {
        MessageListItem item = new MessageListItem("ml3 start", null, "Ada");
        MessageList list = list("ml3-list", item);
        section("ML3. Hide, stream text and add an item", list,
                button("ml3-hide", "Hide", () -> list.setVisible(false)),
                button("ml3-append", "Append text (hidden)",
                        () -> item.appendText(" SECRET-ML3a")),
                button("ml3-add", "Add an item (hidden)",
                        () -> list.addItem(new MessageListItem(
                                "SECRET-ML3b added", null, "Bob"))),
                button("ml3-show", "Show", () -> list.setVisible(true)));
    }

    // ML4: the list is visible, its parent is hidden
    private void hiddenParent() {
        MessageList list = list("ml4-list",
                new MessageListItem("ml4 public", null, "Ada"));
        Div parent = new Div(list);
        parent.setId("ml4-parent");
        section("ML4. Hidden parent", parent,
                button("ml4-hide-set", "Hide the parent and set items", () -> {
                    parent.setVisible(false);
                    list.setItems(new MessageListItem("SECRET-ML4 new", null,
                            "Bob"));
                }),
                button("ml4-show", "Show the parent",
                        () -> parent.setVisible(true)));
    }

    // ML5: hide, set items, remove; add back and show
    private void removedWhileHidden() {
        MessageList list = list("ml5-list",
                new MessageListItem("ml5 public", null, "Ada"));
        Div holder = new Div(list);
        holder.setId("ml5-holder");
        section("ML5. Hide, set items, remove; add back", holder,
                button("ml5-hide-set-remove", "Hide, set items, remove",
                        () -> {
                            list.setVisible(false);
                            list.setItems(new MessageListItem(
                                    "SECRET-ML5 new", null, "Bob"));
                            holder.remove(list);
                        }),
                button("ml5-add-show", "Add back and show", () -> {
                    holder.add(list);
                    list.setVisible(true);
                }));
    }

    // ML6: markdown turned on and items set while hidden
    private void markdownWhileHidden() {
        MessageList list = list("ml6-list",
                new MessageListItem("ml6 public", null, "Ada"));
        section("ML6. Markdown while hidden", list,
                button("ml6-hide-markdown", "Hide, markdown, set items",
                        () -> {
                            list.setVisible(false);
                            list.setMarkdown(true);
                            list.setItems(new MessageListItem(
                                    "**SECRET-ML6 bold**", null, "Bob"));
                        }),
                button("ml6-show", "Show", () -> list.setVisible(true)));
    }

    // ML7: hidden and shown again, then streaming must still work
    private void streamAfterShown() {
        MessageListItem item = new MessageListItem("ml7 start", null, "Ada");
        MessageList list = list("ml7-list", item);
        section("ML7. Hide and show, then stream", list,
                button("ml7-hide-show", "Hide, then show", () -> {
                    list.setVisible(false);
                    list.setVisible(true);
                }), button("ml7-hide", "Hide", () -> list.setVisible(false)),
                button("ml7-show", "Show", () -> list.setVisible(true)),
                button("ml7-append", "Append text",
                        () -> item.appendText(" ml7-more")));
    }

    private static MessageList list(String id, MessageListItem... items) {
        MessageList list = new MessageList(new ArrayList<>(List.of(items)));
        list.setId(id);
        list.setWidth("400px");
        return list;
    }

    private static NativeButton button(String id, String text,
            Runnable action) {
        NativeButton button = new NativeButton(text, e -> action.run());
        button.setId(id);
        return button;
    }

    private void section(String title, Component... content) {
        add(new H4(title), new HorizontalLayout(content));
    }
}
