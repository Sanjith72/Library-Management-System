import exceptions.InvalidInputException;
import exceptions.InvalidLoginException;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import model.User;
import service.UserService;
import util.PasswordUtil;

/**
 * LoginScreen — JavaFX login and registration screen.
 *
 * Purpose  : First screen shown on application launch. Presents a styled
 *            dual-panel (Login | Register) interface. On successful login
 *            it hands off control to Main by switching the Stage's scene.
 *
 * Features :
 *   • Username + Password login with SHA-256 verification
 *   • Password strength indicator on the register form
 *   • Toggle between Login and Register panels
 *   • Clear error messages for invalid credentials or weak passwords
 *   • Default admin credentials displayed as a hint
 *
 * Role in System : Entry point of the application. Constructs UserService,
 *                  authenticates the user, then passes the User session to Main.
 */
public class LoginScreen {

    private final Stage       stage;
    private final UserService userService;

    // ── Login form fields ────────────────────────────────────────────────────
    private final TextField     loginUsername = styledField("Username", 280);
    private final PasswordField loginPassword = styledPwd("Password", 280);
    private final Label         loginError    = errorLabel();

    // ── Register form fields ─────────────────────────────────────────────────
    private final TextField     regUsername  = styledField("Username (min 3 chars)", 280);
    private final TextField     regEmail     = styledField("Email Address", 280);
    private final PasswordField regPassword  = styledPwd("Password", 280);
    private final PasswordField regConfirm   = styledPwd("Confirm Password", 280);
    private final ComboBox<String> regRole   = new ComboBox<>();
    private final Label         regStrength  = new Label("Strength: —");
    private final Label         regError     = errorLabel();

    /** Constructs the login screen bound to the given primary stage. */
    public LoginScreen(Stage stage) {
        this.stage       = stage;
        this.userService = new UserService();
    }

    /**
     * Builds and shows the login scene on the primary stage.
     * Called from Main.start() before the main dashboard is shown.
     */
    public void show() {
        // ── Left pane — branding ──────────────────────────────────────────────
        VBox brandPane = new VBox(16);
        brandPane.setAlignment(Pos.CENTER);
        brandPane.setPadding(new Insets(48));
        brandPane.setStyle("-fx-background-color:#0f172a;");
        brandPane.setPrefWidth(360);

        Label icon = new Label("📖");
        icon.setStyle("-fx-font-size:64px;");

        Label appName = new Label("Library\nManagement\nSystem");
        appName.setStyle("-fx-font-size:28px;-fx-font-weight:bold;"
                       + "-fx-text-fill:white;-fx-text-alignment:center;");
        appName.setAlignment(Pos.CENTER);

        Label tagline = new Label("Track · Manage · Issue · Return");
        tagline.setStyle("-fx-font-size:12px;-fx-text-fill:#64748b;");

        Label hint = new Label("🔑 Default: admin / Admin@123");
        hint.setStyle("-fx-font-size:11px;-fx-text-fill:#475569;"
                    + "-fx-background-color:#1e293b;-fx-padding:8 14;"
                    + "-fx-background-radius:6;");

        VBox features = new VBox(8,
                featureLabel("🔐 Secure Authentication"),
                featureLabel("🔒 AES Encrypted Data"),
                featureLabel("📜 Full Transaction History"),
                featureLabel("💰 Automatic Fine Calculation"));
        features.setAlignment(Pos.CENTER_LEFT);

        brandPane.getChildren().addAll(icon, appName, tagline,
                UIHelper.vSpacer(), features, UIHelper.vSpacer(), hint);

        // ── Right pane — forms (TabPane toggle) ───────────────────────────────
        TabPane formTabs = new TabPane();
        formTabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        formTabs.setStyle("-fx-tab-min-width:140px;-fx-font-size:13px;");
        formTabs.getTabs().addAll(
                makeTab("🔑  Login",    buildLoginForm()),
                makeTab("📝  Register", buildRegisterForm()));

        VBox rightPane = new VBox(formTabs);
        rightPane.setAlignment(Pos.CENTER);
        rightPane.setStyle("-fx-background-color:#f8fafc;");

        // ── Root layout ───────────────────────────────────────────────────────
        HBox root = new HBox(brandPane, rightPane);
        HBox.setHgrow(rightPane, Priority.ALWAYS);

        Scene scene = new Scene(root, 900, 620);
        stage.setTitle("Library Management System — Login");
        stage.setScene(scene);
        stage.setMinWidth(800);
        stage.setMinHeight(560);
        stage.show();
    }

    // ── Login Form ────────────────────────────────────────────────────────────

    private VBox buildLoginForm() {
        Label heading = new Label("Welcome Back");
        heading.setStyle("-fx-font-size:22px;-fx-font-weight:bold;-fx-text-fill:#0f172a;");

        Label sub = new Label("Sign in with your library credentials.");
        sub.setStyle("-fx-font-size:13px;-fx-text-fill:#64748b;");

        Button btnLogin = UIHelper.createButton("🔑  Sign In", "#3b82f6");
        btnLogin.setPrefWidth(280);
        btnLogin.setPrefHeight(40);
        btnLogin.setOnAction(e -> doLogin());

        // Allow Enter key to submit
        loginPassword.setOnAction(e -> doLogin());

        VBox form = new VBox(14,
                heading, sub,
                formRow("Username", loginUsername),
                formRow("Password", loginPassword),
                loginError,
                btnLogin);
        form.setPadding(new Insets(40, 50, 40, 50));
        form.setAlignment(Pos.CENTER_LEFT);
        return form;
    }

    private void doLogin() {
        loginError.setText("");
        String uname = loginUsername.getText().trim();
        String pwd   = loginPassword.getText();
        try {
            User user = userService.login(uname, pwd);
            launchMain(user);
        } catch (InvalidLoginException ex) {
            loginError.setText("⚠  " + ex.getMessage());
        }
    }

    // ── Register Form ─────────────────────────────────────────────────────────

    private VBox buildRegisterForm() {
        Label heading = new Label("Create Account");
        heading.setStyle("-fx-font-size:22px;-fx-font-weight:bold;-fx-text-fill:#0f172a;");

        Label sub = new Label("Register a new library user.");
        sub.setStyle("-fx-font-size:13px;-fx-text-fill:#64748b;");

        regRole.getItems().addAll("Librarian", "Member");
        regRole.setValue("Member");
        regRole.setPrefWidth(280);
        regRole.setStyle(UIHelper.FIELD_STYLE);

        // Live password strength indicator
        regPassword.textProperty().addListener((obs, o, n) -> {
            String strength = PasswordUtil.getStrength(n);
            String color    = strengthColor(strength);
            regStrength.setText("Strength: " + strength);
            regStrength.setStyle("-fx-font-size:11px;-fx-font-weight:bold;-fx-text-fill:" + color + ";");
        });

        Button btnRegister = UIHelper.createButton("📝  Register", "#10b981");
        btnRegister.setPrefWidth(280);
        btnRegister.setPrefHeight(40);
        btnRegister.setOnAction(e -> doRegister());

        VBox form = new VBox(10,
                heading, sub,
                formRow("Username", regUsername),
                formRow("Email",    regEmail),
                formRow("Password", regPassword),
                regStrength,
                formRow("Confirm",  regConfirm),
                formRow("Role",     regRole),
                regError,
                btnRegister);
        form.setPadding(new Insets(28, 50, 28, 50));
        form.setAlignment(Pos.CENTER_LEFT);
        return form;
    }

    private void doRegister() {
        regError.setText("");
        String uname   = regUsername.getText().trim();
        String email   = regEmail.getText().trim();
        String pwd     = regPassword.getText();
        String confirm = regConfirm.getText();
        User.Role role = "Librarian".equals(regRole.getValue())
                ? User.Role.LIBRARIAN : User.Role.MEMBER;
        try {
            userService.register(uname, email, pwd, confirm, role);
            regError.setStyle("-fx-font-size:12px;-fx-text-fill:#059669;");
            regError.setText("✅  Registered successfully! You can now log in.");
            regUsername.clear(); regEmail.clear();
            regPassword.clear(); regConfirm.clear();
        } catch (InvalidInputException ex) {
            regError.setStyle("-fx-font-size:12px;-fx-text-fill:#ef4444;");
            regError.setText("⚠  " + ex.getMessage());
        }
    }

    // ── Launch Main Dashboard ─────────────────────────────────────────────────

    /**
     * Switches the stage's scene to the main library dashboard.
     * Passes the authenticated User object to Main for session tracking.
     *
     * @param user the successfully authenticated User
     */
    private void launchMain(User user) {
        try {
            Main mainApp = new Main(user);
            mainApp.buildAndShow(stage);
        } catch (Exception e) {
            loginError.setText("⚠  Failed to load dashboard: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ── Builder Helpers ───────────────────────────────────────────────────────

    private static VBox formRow(String labelText, javafx.scene.Node field) {
        Label lbl = new Label(labelText + ":");
        lbl.setStyle("-fx-font-weight:bold;-fx-text-fill:#374151;-fx-font-size:12px;");
        lbl.setMinWidth(72);
        VBox row = new VBox(4, lbl, field);
        return row;
    }

    private static TextField styledField(String prompt, double w) {
        TextField tf = new TextField();
        tf.setPromptText(prompt);
        tf.setPrefWidth(w);
        tf.setStyle(UIHelper.FIELD_STYLE);
        return tf;
    }

    private static PasswordField styledPwd(String prompt, double w) {
        PasswordField pf = new PasswordField();
        pf.setPromptText(prompt);
        pf.setPrefWidth(w);
        pf.setStyle(UIHelper.FIELD_STYLE);
        return pf;
    }

    private static Label errorLabel() {
        Label l = new Label();
        l.setStyle("-fx-font-size:12px;-fx-text-fill:#ef4444;-fx-wrap-text:true;");
        l.setWrapText(true);
        l.setMaxWidth(280);
        return l;
    }

    private static Label featureLabel(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size:12px;-fx-text-fill:#94a3b8;");
        return l;
    }

    private static String strengthColor(String strength) {
        switch (strength) {
            case "Weak":       return "#ef4444";
            case "Fair":       return "#f59e0b";
            case "Strong":     return "#3b82f6";
            case "Very Strong":return "#10b981";
            default:           return "#6b7280";
        }
    }

    private static Tab makeTab(String label, VBox content) {
        Tab t = new Tab(label, content);
        t.setClosable(false);
        return t;
    }
}
