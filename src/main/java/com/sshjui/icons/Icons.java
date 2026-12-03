package com.sshjui.icons;

import java.io.IOException;
import java.util.Objects;
import javafx.scene.Group;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Element;
import org.xml.sax.SAXException;

public final class Icons {
    private Icons() {
    }

    public static StackPane load(String fileName) {
        String resource = "/icons/" + fileName;
        Group strokes = new Group();
        try (var input = Objects.requireNonNull(
                Icons.class.getResourceAsStream(resource), "Missing icon: " + resource)) {
            var factory = DocumentBuilderFactory.newDefaultInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            var paths = factory.newDocumentBuilder().parse(input).getElementsByTagName("path");
            for (int index = 0; index < paths.getLength(); index++) {
                var element = (Element) paths.item(index);
                if ("none".equals(element.getAttribute("stroke"))) {
                    continue;
                }
                SVGPath stroke = new SVGPath();
                stroke.setContent(element.getAttribute("d"));
                stroke.setFill(Color.TRANSPARENT);
                stroke.getStyleClass().add("glyph");
                strokes.getChildren().add(stroke);
            }
        } catch (IOException | ParserConfigurationException | SAXException exception) {
            throw new IllegalStateException("Could not load icon: " + resource, exception);
        }

        strokes.setScaleX(0.8);
        strokes.setScaleY(0.8);
        StackPane icon = new StackPane(strokes);
        icon.setPrefSize(18, 18);
        icon.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        icon.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        icon.setMouseTransparent(true);
        return icon;
    }
}
