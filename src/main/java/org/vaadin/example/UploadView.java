package org.vaadin.example;

import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import com.vaadin.flow.server.streams.UploadHandler;

/** Public view, so no login is needed. */
@Route("")
@AnonymousAllowed
public class UploadView extends VerticalLayout {

    public UploadView() {
        Paragraph result = new Paragraph("Nothing uploaded");
        result.setId("uploaded");
        Upload upload = new Upload(UploadHandler.inMemory(
                (metadata, content) -> result.setText("Uploaded "
                        + metadata.fileName() + ", " + content.length
                        + " bytes")));
        add(new H1("Upload"), upload, result);
    }
}
