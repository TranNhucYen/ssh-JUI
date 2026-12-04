package com.sshjui.terminal;

import com.jediterm.terminal.CursorShape;
import com.jediterm.terminal.TerminalColor;
import com.jediterm.terminal.TextStyle;
import com.jediterm.terminal.model.StyleState;
import com.jediterm.terminal.model.TerminalTextBuffer;
import com.jediterm.terminal.ui.JediTermWidget;
import com.jediterm.terminal.ui.TerminalPanel;
import com.jediterm.terminal.ui.settings.DefaultSettingsProvider;
import com.jediterm.terminal.ui.settings.SettingsProvider;
import com.sshjui.connection.SshShell;
import com.sshjui.terminal.TerminalCommand.Suggestion;
import java.awt.Font;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import javafx.application.Platform;
import javafx.embed.swing.SwingNode;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javax.swing.JScrollBar;
import javax.swing.SwingUtilities;

public final class TerminalView extends VBox {
  private static final int ROW_HEIGHT = 30;
  private static final int MAX_VISIBLE_ROWS = 6;

  private final CommandSuggestions commandSuggestions = new CommandSuggestions(new TerminalCommand().commands());
  private final Label status = new Label();
  private final SwingNode terminalNode = new SwingNode();
  private final StackPane terminalContainer = new StackPane(terminalNode);
  private final TextField input = new TextField();
  private final ListView<Suggestion> suggestions = new ListView<>();
  private final TerminalSettings terminalSettings = new TerminalSettings();
  private final KeyEventDispatcher terminalShortcut = this::handleSwingShortcut;
  private CommandSuggestions.Result currentResult;
  private volatile SshTtyConnector connector;
  private volatile JediTermWidget widget;
  private volatile SshShell shell;
  private volatile boolean inputEnabled;

  public TerminalView() {
    super(4);
    getStyleClass().add("terminal");
    status.getStyleClass().add("terminal-status");
    status.setWrapText(true);
    status.visibleProperty().bind(status.textProperty().isNotEmpty());
    status.managedProperty().bind(status.visibleProperty());

    terminalContainer.getStyleClass().add("terminal-screen");
    terminalContainer.setMinHeight(0);
    VBox.setVgrow(terminalContainer, Priority.ALWAYS);

    Label prompt = new Label("$");
    prompt.getStyleClass().add("terminal-prompt");
    input.setPromptText("Compose a command; Enter inserts it in the terminal");
    input.setAccessibleText("Compose command to insert in terminal");
    input.getStyleClass().add("terminal-input");
    input.textProperty().addListener((observable, previous, text) -> updateSuggestions());
    input.caretPositionProperty().addListener((observable, previous, position) -> updateSuggestions());
    input.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, this::handleKey);
    terminalNode.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, this::handleTerminalShortcut);
    KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(terminalShortcut);
    input.focusedProperty().addListener((observable, previous, focused) -> {
      if (!focused) {
        suggestions.setVisible(false);
      }
    });

    HBox promptLine = new HBox(8, prompt, input);
    promptLine.setAlignment(Pos.CENTER_LEFT);
    HBox.setHgrow(input, Priority.ALWAYS);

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

    getChildren().addAll(status, terminalContainer, suggestions, promptLine);
  }

  public void attachShell(SshShell shell) {
    this.shell = shell;
    SshTtyConnector active = new SshTtyConnector(shell::send,
        size -> shell.resize(size.getColumns(), size.getRows()));
    connector = active;
    SwingUtilities.invokeLater(() -> {
      JediTermWidget created = new StyledWidget(terminalSettings);
      Platform.runLater(() -> {
        if (connector != active) {
          SwingUtilities.invokeLater(created::close);
          return;
        }
        widget = created;
        terminalNode.setContent(created);
        SwingUtilities.invokeLater(() -> {
          created.createTerminalSession(active);
          created.start();
          if (inputEnabled) {
            created.requestFocusInWindow();
          }
        });
      });
    });
  }

  public void setInputEnabled(boolean enabled) {
    inputEnabled = enabled;
    input.setDisable(!enabled);
    terminalContainer.setDisable(!enabled);
  }

  public void clearOutput() {
    SshTtyConnector oldConnector = connector;
    connector = null;
    if (oldConnector != null) {
      oldConnector.close();
    }
    JediTermWidget oldWidget = widget;
    widget = null;
    shell = null;
    terminalNode.setContent(null);
    if (oldWidget != null) {
      SwingUtilities.invokeLater(oldWidget::close);
    }
  }

  public void appendOutput(SshShell source, String text) {
    SshTtyConnector active = connector;
    if (shell == source && active != null) {
      active.accept(text);
    }
  }

  public void finishOutput() {
    SshTtyConnector active = connector;
    if (active != null) {
      active.close();
    }
  }

  public void dispose() {
    KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(terminalShortcut);
    clearOutput();
  }

  public void setStatus(String message) {
    status.setText(message);
    suggestions.setVisible(false);
  }

  public void setAppearance(String fontFamily, int fontSize) {
    setStyle("-fx-font-family: \"" + fontFamily + "\"; -fx-font-size: " + fontSize + "px;");
    terminalSettings.fontFamily = fontFamily;
    terminalSettings.fontSize = fontSize;
    JediTermWidget active = widget;
    if (active instanceof StyledWidget styled) {
      SwingUtilities.invokeLater(styled::refreshAppearance);
    }
    suggestions.setFixedCellSize(Math.max(ROW_HEIGHT, Math.ceil(fontSize * 1.5)));
    updateSuggestionHeight();
  }

  public void setLightTheme(boolean light) {
    terminalSettings.light = light;
    JediTermWidget active = widget;
    if (active instanceof StyledWidget styled) {
      SwingUtilities.invokeLater(styled::refreshAppearance);
    }
  }

  public void focusInput() {
    input.requestFocus();
  }

  public void focusTerminal() {
    terminalNode.requestFocus();
    JediTermWidget active = widget;
    if (active != null) {
      SwingUtilities.invokeLater(active::requestFocusInWindow);
    }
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

  private void handleKey(javafx.scene.input.KeyEvent event) {
    if (isFocusShortcut(event)) {
      if (inputEnabled) {
        focusTerminal();
      }
      event.consume();
      return;
    }
    if (event.getCode() == KeyCode.ENTER) {
      String command = input.getText();
      if (command.indexOf('\n') >= 0 || command.indexOf('\r') >= 0) {
        status.setText("Only one line can be inserted at a time.");
      } else if (!command.isEmpty() && shell != null) {
        shell.send(command);
        input.clear();
        suggestions.setVisible(false);
        focusTerminal();
      }
      event.consume();
      return;
    }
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
      case ESCAPE -> suggestions.setVisible(false);
      default -> {
        return;
      }
    }
    event.consume();
  }

  private void handleTerminalShortcut(javafx.scene.input.KeyEvent event) {
    if (inputEnabled && isFocusShortcut(event)) {
      focusInput();
      event.consume();
    }
  }

  private static boolean isFocusShortcut(javafx.scene.input.KeyEvent event) {
    return event.getCode() == KeyCode.BACK_QUOTE && event.isControlDown()
        && !event.isAltDown() && !event.isMetaDown() && !event.isShiftDown();
  }

  private boolean handleSwingShortcut(KeyEvent event) {
    // Swing receives terminal keystrokes before JavaFX can handle them.
    JediTermWidget active = widget;
    if (!inputEnabled || active == null || event.getID() != KeyEvent.KEY_PRESSED
        || event.getKeyCode() != KeyEvent.VK_BACK_QUOTE || !event.isControlDown()
        || event.isAltDown() || event.isMetaDown() || event.isShiftDown()
        || (event.getComponent() != active
            && !SwingUtilities.isDescendingFrom(event.getComponent(), active))) {
      return false;
    }
    Platform.runLater(this::focusInput);
    event.consume();
    return true;
  }

  private void complete(Suggestion suggestion) {
    if (suggestion == null || currentResult == null) {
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

  private static final class TerminalSettings extends DefaultSettingsProvider {
    private volatile String fontFamily = "Consolas";
    private volatile int fontSize = 15;
    private volatile boolean light;

    @Override
    public Font getTerminalFont() {
      return new Font(fontFamily, Font.PLAIN, fontSize);
    }

    @Override
    public float getTerminalFontSize() {
      return fontSize;
    }

    @Override
    public TerminalColor getDefaultForeground() {
      return light ? TerminalColor.rgb(31, 41, 55) : TerminalColor.rgb(230, 231, 235);
    }

    @Override
    public TerminalColor getDefaultBackground() {
      return light ? TerminalColor.WHITE : TerminalColor.rgb(21, 23, 27);
    }

    @Override
    public TextStyle getDefaultStyle() {
      return new TextStyle(getDefaultForeground(), getDefaultBackground());
    }
  }

  private static final class StyledWidget extends JediTermWidget {
    private final TerminalSettings settings;
    private TerminalScrollBar scrollBar;

    StyledWidget(TerminalSettings settings) {
      super(settings);
      this.settings = settings;
    }

    @Override
    protected TerminalPanel createTerminalPanel(SettingsProvider provider, StyleState style,
        TerminalTextBuffer buffer) {
      return new StyledPanel(provider, buffer, style);
    }

    @Override
    protected JScrollBar createScrollBar() {
      scrollBar = new TerminalScrollBar(() -> ((TerminalSettings) mySettingsProvider).light);
      return scrollBar;
    }

    void refreshAppearance() {
      myTerminal.getStyleState().setDefaultStyle(settings.getDefaultStyle());
      ((StyledPanel) getTerminalPanel()).refreshFont();
      scrollBar.refreshTheme();
    }
  }

  private static final class StyledPanel extends TerminalPanel {
    StyledPanel(SettingsProvider provider, TerminalTextBuffer buffer, StyleState style) {
      super(provider, buffer, style);
      setDefaultCursorShape(CursorShape.BLINK_VERTICAL_BAR);
    }

    @Override
    public void setCursorShape(CursorShape shape) {
      super.setCursorShape(shape != null && !shape.isBlinking()
          ? CursorShape.STEADY_VERTICAL_BAR : CursorShape.BLINK_VERTICAL_BAR);
    }

    void refreshFont() {
      reinitFontAndResize();
      repaint();
    }
  }
}
