import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.Optional;

/**
 * UIHelper — static factory for every reusable UI component.
 *
 * Centralising these helpers eliminates copy-paste across tabs and gives
 * the whole app a consistent look from a single place.
 */
public class UIHelper {

    // ── Shared style constants ────────────────────────────────────────────────

    static final String CARD_STYLE =
            "-fx-background-color:white;"
          + "-fx-background-radius:10;"
          + "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.09),10,0,0,3);";

    static final String FIELD_STYLE =
            "-fx-background-radius:7;"
          + "-fx-border-color:#d1d5db;"
          + "-fx-border-radius:7;"
          + "-fx-padding:7 10;"
          + "-fx-font-size:13px;";

    // =========================================================================
    //  BUTTONS
    // =========================================================================

    /**
     * Creates a coloured, rounded button with a subtle hover-darken effect.
     *
     * @param text     label shown on the button (emojis welcome)
     * @param hexColor base background colour, e.g. {@code "#10b981"}
     */
    public static Button createButton(String text, String hexColor) {
        Button btn   = new Button(text);
        String base  = btnCss(hexColor, false);
        String hover = btnCss(hexColor, true);
        btn.setStyle(base);
        btn.setOnMouseEntered(e -> btn.setStyle(hover));
        btn.setOnMouseExited (e -> btn.setStyle(base));
        return btn;
    }

    private static String btnCss(String hex, boolean hovered) {
        String bg = hovered ? "derive(" + hex + ",-20%)" : hex;
        return "-fx-background-color:" + bg + ";"
             + "-fx-text-fill:white;"
             + "-fx-font-weight:bold;"
             + "-fx-padding:8 16;"
             + "-fx-background-radius:7;"
             + "-fx-cursor:hand;"
             + "-fx-font-size:13px;";
    }

    // =========================================================================
    //  ALERT DIALOGS
    // =========================================================================

    /** Shows a green-themed information dialog. */
    public static void showInfo(String title, String msg) {
        showAlert(Alert.AlertType.INFORMATION, title, msg);
    }

    /** Shows a red-themed error dialog. */
    public static void showError(String title, String msg) {
        showAlert(Alert.AlertType.ERROR, title, msg);
    }

    /** Shows a yellow-themed warning dialog. */
    public static void showWarning(String title, String msg) {
        showAlert(Alert.AlertType.WARNING, title, msg);
    }

    /**
     * Shows a YES / NO confirmation dialog.
     *
     * @return {@code true} if the user clicked YES
     */
    public static boolean showConfirm(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, msg,
                            ButtonType.YES, ButtonType.NO);
        a.setTitle(title);
        a.setHeaderText(null);
        Optional<ButtonType> r = a.showAndWait();
        return r.isPresent() && r.get() == ButtonType.YES;
    }

    private static void showAlert(Alert.AlertType type, String title, String msg) {
        Alert a = new Alert(type);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }

    // =========================================================================
    //  TEXT FIELDS
    // =========================================================================

    /** Creates a styled TextField with a hint-text prompt. */
    public static TextField createField(String prompt) {
        return createField(prompt, 200);
    }

    /** Creates a styled TextField with a hint-text prompt and explicit width. */
    public static TextField createField(String prompt, double prefWidth) {
        TextField tf = new TextField();
        tf.setPromptText(prompt);
        tf.setPrefWidth(prefWidth);
        tf.setStyle(FIELD_STYLE);
        return tf;
    }

    /**
     * Creates a styled PasswordField (characters masked) with hint text.
     *
     * @param prompt   placeholder text shown when the field is empty
     * @param prefWidth preferred width in pixels
     * @return a styled PasswordField ready to embed in a form
     */
    public static PasswordField createPasswordField(String prompt, double prefWidth) {
        PasswordField pf = new PasswordField();
        pf.setPromptText(prompt);
        pf.setPrefWidth(prefWidth);
        pf.setStyle(FIELD_STYLE);
        return pf;
    }

    // =========================================================================
    //  LABELS
    // =========================================================================

    /** Large, bold section heading. */
    public static Label createSectionLabel(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size:15px;-fx-font-weight:bold;-fx-text-fill:#1e293b;");
        return l;
    }

    /** Compact bold label used beside form fields. */
    public static Label createFormLabel(String text) {
        Label l = new Label(text + ":");
        l.setStyle("-fx-font-weight:bold;-fx-text-fill:#374151;-fx-font-size:13px;");
        l.setMinWidth(80);
        return l;
    }

    /**
     * Coloured heading used inside a panel card (e.g. "📤 Issue a Book").
     *
     * @param hexColor text colour
     */
    public static Label createPanelHeading(String text, String hexColor) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size:15px;-fx-font-weight:bold;-fx-text-fill:" + hexColor + ";");
        return l;
    }

    // =========================================================================
    //  DASHBOARD CARDS
    // =========================================================================

    /**
     * Coloured stat card shown at the top of the Dashboard tab.
     *
     * @param title      small subtitle below the number
     * @param valueLbl   the live-updating number label (injected from Main)
     * @param hexColor   card background colour
     * @param icon       emoji to show above the number
     */
    public static VBox createStatCard(String title, Label valueLbl,
                                      String hexColor, String icon) {
        Label iconLbl = new Label(icon);
        iconLbl.setStyle("-fx-font-size:24px;");

        valueLbl.setStyle("-fx-font-size:30px;-fx-font-weight:bold;-fx-text-fill:white;");

        Label titleLbl = new Label(title);
        titleLbl.setStyle("-fx-font-size:11px;-fx-text-fill:rgba(255,255,255,0.85);"
                        + "-fx-font-weight:bold;");

        VBox card = new VBox(4, iconLbl, valueLbl, titleLbl);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(16, 22, 16, 22));
        card.setMinWidth(148);
        card.setStyle("-fx-background-color:" + hexColor + ";"
                    + "-fx-background-radius:12;"
                    + "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.18),10,0,0,4);");
        return card;
    }

    /**
     * Wide info card with a left accent border (used for "Most Issued" etc.).
     *
     * @param title      small header
     * @param valueLbl   live-updating value label
     * @param accentHex  left-border and title colour
     */
    public static VBox createAccentCard(String title, Label valueLbl, String accentHex) {
        Label titleLbl = new Label(title);
        titleLbl.setStyle("-fx-font-size:12px;-fx-font-weight:bold;"
                        + "-fx-text-fill:" + accentHex + ";");

        valueLbl.setStyle("-fx-font-size:15px;-fx-text-fill:#1e293b;-fx-wrap-text:true;");

        VBox card = new VBox(6, titleLbl, valueLbl);
        card.setPadding(new Insets(14, 18, 14, 18));
        card.setStyle(CARD_STYLE
                    + "-fx-border-color:" + accentHex + ";"
                    + "-fx-border-width:0 0 0 4;"
                    + "-fx-border-insets:0;");
        return card;
    }

    // =========================================================================
    //  LAYOUT HELPERS
    // =========================================================================

    /**
     * Wraps the given nodes in a white rounded-corner card panel.
     * Uses 12 px spacing between children.
     */
    public static VBox panel(Node... nodes) {
        VBox box = new VBox(12);
        box.setPadding(new Insets(16));
        box.setStyle(CARD_STYLE);
        box.getChildren().addAll(nodes);
        return box;
    }

    /** Greedy horizontal spacer — pushes siblings to opposite ends in an HBox. */
    public static Region hSpacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    /** Greedy vertical spacer — pushes siblings to opposite ends in a VBox. */
    public static Region vSpacer() {
        Region r = new Region();
        VBox.setVgrow(r, Priority.ALWAYS);
        return r;
    }
}
