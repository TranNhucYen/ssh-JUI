package com.sshjui.terminal;

import com.sshjui.terminal.TerminalCommand.Suggestion;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public final class TerminalView extends VBox {
  private static final int ROW_HEIGHT = 30;
  private static final int MAX_VISIBLE_ROWS = 6;

  private final CommandSuggestions commandSuggestions = new CommandSuggestions(new TerminalCommand().commands());
  private final Label status = new Label();
  private final TextField input = new TextField();
  private final ListView<Suggestion> suggestions = new ListView<>();
  private CommandSuggestions.Result currentResult;

  public TerminalView() {
    super(4);
    getStyleClass().add("terminal");
    status.getStyleClass().add("terminal-status");
    status.setWrapText(true);

    // Command input
    Label prompt = new Label("$");
    prompt.getStyleClass().add("terminal-prompt");
    input.setPromptText("Type a Linux command");
    input.setAccessibleText("Terminal command");
    input.getStyleClass().add("terminal-input");
    input.textProperty().addListener((observable, previous, text) -> updateSuggestions());
    input.caretPositionProperty().addListener((observable, previous, position) -> updateSuggestions());
    input.addEventFilter(KeyEvent.KEY_PRESSED, this::handleKey);
    input.focusedProperty().addListener((observable, previous, focused) -> {
      if (!focused) {
        suggestions.setVisible(false);
      }
    });

    HBox promptLine = new HBox(8, prompt, input);
    promptLine.setAlignment(Pos.CENTER_LEFT);
    HBox.setHgrow(input, Priority.ALWAYS);

    // Command suggestions
    suggestions.setAccessibleText("Linux command suggestions");
    suggestions.setVisible(false);
    suggestions.getStyleClass().add("terminal-suggestions");
    suggestions.setFocusTraversable(false);
    suggestions.setFixedCellSize(ROW_HEIGHT);
    suggestions.setMaxWidth(350);
    suggestions.setMinHeight(Region.USE_PREF_SIZE);
    suggestions.setMaxHeight(Region.USE_PREF_SIZE);
    suggestions.managedProperty().bind(suggestions.visibleProperty());
    suggestions.setCellFactory(list -> createSuggestionCell());
    VBox.setMargin(suggestions, new Insets(0, 0, 0, 17));

    getChildren().addAll(status, promptLine, suggestions);
  }

  public void setStatus(String message) {
    status.setText(message);
    suggestions.setVisible(false);
  }

  public void setAppearance(String fontFamily, int fontSize) {
    setStyle("-fx-font-family: \"" + fontFamily + "\"; -fx-font-size: " + fontSize + "px;");
    suggestions.setFixedCellSize(Math.max(ROW_HEIGHT, Math.ceil(fontSize * 1.5)));
    updateSuggestionHeight();
  }

  public void focusInput() {
    input.requestFocus();
  }

  private void updateSuggestions() {
    currentResult = commandSuggestions.suggest(input.getText(), input.getCaretPosition());
    suggestions.getItems().setAll(currentResult.suggestions());
    suggestions.setVisible(!currentResult.suggestions().isEmpty() && input.isFocused());
    if (!currentResult.suggestions().isEmpty()) {
      updateSuggestionHeight();
      suggestions.getSelectionModel().selectFirst();
      suggestions.scrollTo(0);
    }
  }

  private void updateSuggestionHeight() {
    int rows = Math.min(suggestions.getItems().size(), MAX_VISIBLE_ROWS);
    suggestions.setPrefHeight(rows * suggestions.getFixedCellSize() + 2);
  }

  private void handleKey(KeyEvent event) {
    if (!suggestions.isVisible()) {
      return;
    }

    var selection = suggestions.getSelectionModel();
    switch (event.getCode()) {
      case DOWN -> {
        selection.selectNext();
        suggestions.scrollTo(selection.getSelectedIndex());
      }
      case UP -> {
        selection.selectPrevious();
        suggestions.scrollTo(selection.getSelectedIndex());
      }
      case TAB -> {
        if (event.isShiftDown()) {
          return;
        }
        complete(selection.getSelectedItem());
      }
      case ENTER -> complete(selection.getSelectedItem());
      case ESCAPE -> suggestions.setVisible(false);
      default -> {
        return;
      }
    }
    event.consume();
  }

  private void complete(Suggestion suggestion) {
    if (suggestion == null) {
      return;
    }
    if (currentResult == null) {
      return;
    }
    String text = input.getText();
    int start = currentResult.start();
    int end = currentResult.end();
    boolean needsSpace = end == text.length() || !Character.isWhitespace(text.charAt(end));
    String replacement = suggestion.name() + (needsSpace ? " " : "");
    input.replaceText(start, end, replacement);
    input.positionCaret(start + replacement.length());
    input.requestFocus();
  }

  private ListCell<Suggestion> createSuggestionCell() {
    return new ListCell<>() {
      private final Label name = new Label();
      private final Label description = new Label();
      private final HBox content = new HBox(10, name, description);

      {
        name.getStyleClass().add("suggestion-name");
        name.setMinWidth(54);
        description.getStyleClass().add("suggestion-description");
        description.setMinWidth(0);
        description.setMaxWidth(Double.MAX_VALUE);
        description.setTextOverrun(OverrunStyle.ELLIPSIS);
        HBox.setHgrow(description, Priority.ALWAYS);
        content.prefWidthProperty().bind(suggestions.widthProperty().subtract(48));
        content.setAlignment(Pos.CENTER_LEFT);
        addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
          if (event.getButton() == MouseButton.PRIMARY && !isEmpty()) {
            complete(getItem());
            event.consume();
          }
        });
      }

      @Override
      protected void updateItem(Suggestion suggestion, boolean empty) {
        super.updateItem(suggestion, empty);
        if (empty) {
          setGraphic(null);
          setTooltip(null);
          return;
        }
        name.setText(suggestion.name());
        description.setText(suggestion.description());
        setTooltip(new Tooltip(suggestion.description()));
        setGraphic(content);
      }
    };
  }
}
