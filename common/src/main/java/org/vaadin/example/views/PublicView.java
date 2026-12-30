package org.vaadin.example.views;

import java.io.ByteArrayInputStream;
import java.util.concurrent.atomic.AtomicInteger;

import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import com.vaadin.flow.server.streams.DownloadHandler;
import com.vaadin.flow.server.streams.DownloadResponse;
import com.vaadin.flow.server.streams.UploadHandler;

/** Public view with a download, an upload and a server push. */
@Route("")
@AnonymousAllowed
public class PublicView extends VerticalLayout {

    public static final int DOWNLOAD_SIZE = 5_000_000;

    public PublicView() {
        setId("public-view");

        Anchor download = new Anchor(DownloadHandler.fromInputStream(event -> {
            byte[] content = new byte[DOWNLOAD_SIZE];
            for (int i = 0; i < content.length; i++) {
                content[i] = (byte) ('a' + i % 26);
            }
            return new DownloadResponse(new ByteArrayInputStream(content),
                    "big.txt", "text/plain", content.length);
        }), "Download 5 MB");

        Paragraph uploaded = new Paragraph("Nothing uploaded");
        uploaded.setId("uploaded");
        Upload upload = new Upload(UploadHandler.inMemory(
                (metadata, content) -> uploaded.setText("Uploaded "
                        + metadata.fileName() + " " + content.length)));

        Paragraph pushed = new Paragraph("Nothing pushed");
        pushed.setId("pushed");
        // Not a button, so that the test does not need the data of a click event
        Paragraph start = new Paragraph("Click to start a server push");
        start.setId("start-push");
        AtomicInteger count = new AtomicInteger();
        start.getElement().addEventListener("click",
                event -> getUI().ifPresent(ui -> Thread.ofVirtual().start(() -> {
                    sleep();
                    ui.access(() -> pushed.setText(
                            "Pushed " + count.incrementAndGet()));
                })));

        add(new H1("Public view"), download, upload, uploaded, start, pushed,
                new Anchor("private", "Private view"),
                new Anchor("admin", "Admin view"));
    }

    private static void sleep() {
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
