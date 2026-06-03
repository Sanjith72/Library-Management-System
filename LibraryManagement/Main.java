import javafx.application.Application;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import model.Transaction;
import model.User;
import service.UserService;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Main — JavaFX entry point and primary UI orchestrator.
 *
 * Contains 6 tabs (role-gated): Manage Books, Issue/Return, Dashboard,
 * Auth/Users (admin only), Transactions, Reports.
 *
 * Tab building is split into dedicated methods (one per tab) for SRP.
 */
public class Main extends Application {

    // ── Session ───────────────────────────────────────────────────────────────
    private User currentUser;

    // ── Service Layer ─────────────────────────────────────────────────────────
    private LibraryService libraryService;
    private UserService    userService;

    // ── Observable book list ──────────────────────────────────────────────────
    private final ObservableList<Book> bookList = FXCollections.observableArrayList();

    // ── Dashboard labels ──────────────────────────────────────────────────────
    private final Label lblTotal      = new Label("0");
    private final Label lblAvailable  = new Label("0");
    private final Label lblIssued     = new Label("0");
    private final Label lblLowStock   = new Label("0");
    private final Label lblOutOfStock = new Label("0");
    private final Label lblMostIssued = new Label("—");
    private final Label lblUtilPct    = new Label("0 %");
    private final Label lblSummary    = new Label("");

    // ── Tab 1 fields ──────────────────────────────────────────────────────────
    private final TextField fldId     = UIHelper.createField("e.g. B001", 200);
    private final TextField fldTitle  = UIHelper.createField("Book Title", 200);
    private final TextField fldAuthor = UIHelper.createField("Author Name", 200);
    private final TextField fldGenre  = UIHelper.createField("Genre (optional)", 150);
    private final TextField fldQty    = UIHelper.createField("Quantity", 120);
    private final TextField fldSearch = UIHelper.createField("Search by ID, title, author, or genre…", 300);
    private final TableView<Book> tblManage = new TableView<>();

    // ── Tab 2 fields ──────────────────────────────────────────────────────────
    private final TextField fldIssueId    = UIHelper.createField("Book ID to issue", 240);
    private final TextField fldReturnId   = UIHelper.createField("Book ID to return", 240);
    private final TextField fldReturnUser = UIHelper.createField("Borrower username", 200);
    private       TableView<Book> tblIssued;
    private       Label lblOverdueNotice; // overdue notification label

    // ── Tab 3 fields ──────────────────────────────────────────────────────────
    private final ComboBox<String> cmbFilter   = new ComboBox<>(
            FXCollections.observableArrayList("All Books", "Available Books", "Issued Books"));
    private final TableView<Book>  tblDashView = new TableView<>();
    private final TableView<Book>  tblLowStock = new TableView<>();

    // ── Tab 4 (Auth) ──────────────────────────────────────────────────────────
    private TableView<User> tblUsersRef; // reference for refresh

    // ── Tab 5 (Transactions) ──────────────────────────────────────────────────
    private TableView<Transaction> tblTransactions;
    private final ComboBox<String> cmbTxnFilter = new ComboBox<>(
            FXCollections.observableArrayList("All Transactions", "Issued", "Returned", "Overdue"));

    // ── Tab 6 (Reports) ───────────────────────────────────────────────────────
    private TableView<Transaction> tblReportTxn;
    private TableView<Transaction> tblReportOverdue;
    private final Label lblRptTotal     = new Label("0");
    private final Label lblRptIssued    = new Label("0");
    private final Label lblRptOverdue   = new Label("0");
    private final Label lblRptFineTotal = new Label("₹0.00");

    // =========================================================================
    //  CONSTRUCTORS
    // =========================================================================

    public Main() { this.currentUser = null; }
    public Main(User user) { this.currentUser = user; }

    // =========================================================================
    //  ENTRY POINTS
    // =========================================================================

    public static void main(String[] args) { launch(args); }

    @Override
    public void start(Stage stage) {
        new LoginScreen(stage).show();
    }

    /**
     * Builds the full dashboard. Called by LoginScreen after login.
     * Enforces role-based tab visibility: Members cannot see Admin tabs.
     */
    public void buildAndShow(Stage stage) {
        libraryService = new LibraryService();
        userService    = new UserService();
        libraryService.refreshOverdueStatus();

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color:#f0f4f8;");
        root.setTop(buildAppBar(stage));

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.setStyle("-fx-tab-min-width:150px;");

        // Core tabs (visible to all)
        tabs.getTabs().addAll(
                makeTab("📚  Manage Books",   buildManageTab()),
                makeTab("🔄  Issue / Return", buildIssueTab()),
                makeTab("📊  Dashboard",      buildDashboardTab()));

        // Admin-only tabs (Librarian role)
        boolean isAdmin = currentUser != null
                && currentUser.getRole() == User.Role.LIBRARIAN;

        Tab authTab = makeTab("🔐  Auth / Users", buildAuthTab());
        if (!isAdmin) authTab.setDisable(true);
        tabs.getTabs().add(authTab);

        tabs.getTabs().addAll(
                makeTab("📜  Transactions", buildTransactionsTab()),
                makeTab("📈  Reports",      buildReportsTab()));

        tabs.getSelectionModel().selectedIndexProperty().addListener((obs, ov, nv) -> {
            int idx = nv.intValue();
            if (idx == 1) refreshOverdueNotice();
            if (idx == 2) refreshDashboard();
            if (idx == 4) refreshTransactionsTab();
            if (idx == 5) refreshReportsTab();
        });

        root.setCenter(tabs);
        refreshAll();

        Scene scene = new Scene(root, 1150, 780);
        stage.setTitle("Library Management System — " + sessionLabel());
        stage.setMinWidth(960);
        stage.setMinHeight(660);
        stage.setScene(scene);
        stage.show();
    }

    // =========================================================================
    //  APP BAR (with Logout + Change Password)
    // =========================================================================

    private HBox buildAppBar(Stage stage) {
        Label icon = new Label("📖");
        icon.setStyle("-fx-font-size:30px;");

        Label title = new Label("Library Management System");
        title.setStyle("-fx-font-size:20px;-fx-font-weight:bold;-fx-text-fill:white;");

        Label sub = new Label("Track · Manage · Issue · Return");
        sub.setStyle("-fx-font-size:11px;-fx-text-fill:#94a3b8;");
        lblSummary.setStyle("-fx-font-size:11px;-fx-text-fill:#64748b;");

        VBox titleBox = new VBox(3, title, sub);
        titleBox.setAlignment(Pos.CENTER_LEFT);

        Label sessionBadge = new Label(sessionLabel());
        sessionBadge.setStyle(
                "-fx-font-size:12px;-fx-text-fill:#e2e8f0;"
              + "-fx-background-color:#1e3a5f;-fx-padding:6 14;"
              + "-fx-background-radius:20;");

        Button btnChangePwd = UIHelper.createButton("🔑 Password", "#475569");
        btnChangePwd.setOnAction(e -> showChangePasswordDialog());

        Button btnLogout = UIHelper.createButton("🚪 Logout", "#334155");
        btnLogout.setOnAction(e -> {
            stage.setScene(null);
            new LoginScreen(stage).show();
        });

        HBox bar = new HBox(14, icon, titleBox, UIHelper.hSpacer(),
                lblSummary, sessionBadge, btnChangePwd, btnLogout);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(14, 24, 14, 24));
        bar.setStyle("-fx-background-color:#0f172a;");
        return bar;
    }

    private String sessionLabel() {
        if (currentUser == null) return "Guest";
        return "👤 " + currentUser.getUsername() + "  |  " + currentUser.getRoleDisplay();
    }

    /** Shows a dialog for changing the logged-in user's password. */
    private void showChangePasswordDialog() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Change Password");
        dialog.setHeaderText("Change password for: " + currentUser.getUsername());

        PasswordField oldPwd  = UIHelper.createPasswordField("Current password", 260);
        PasswordField newPwd  = UIHelper.createPasswordField("New password", 260);
        PasswordField cfmPwd  = UIHelper.createPasswordField("Confirm new password", 260);
        Label status = new Label();
        status.setWrapText(true); status.setMaxWidth(280);

        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(10);
        grid.add(UIHelper.createFormLabel("Current"), 0, 0); grid.add(oldPwd, 1, 0);
        grid.add(UIHelper.createFormLabel("New"),     0, 1); grid.add(newPwd, 1, 1);
        grid.add(UIHelper.createFormLabel("Confirm"), 0, 2); grid.add(cfmPwd, 1, 2);
        grid.add(status, 0, 3, 2, 1);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.APPLY, ButtonType.CANCEL);

        Button applyBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.APPLY);
        applyBtn.setOnAction(e -> {
            try {
                userService.changePassword(currentUser.getUsername(),
                        oldPwd.getText(), newPwd.getText(), cfmPwd.getText());
                status.setStyle("-fx-text-fill:#059669;-fx-font-size:12px;");
                status.setText("✅  Password changed successfully!");
            } catch (exceptions.InvalidInputException ex) {
                status.setStyle("-fx-text-fill:#ef4444;-fx-font-size:12px;");
                status.setText("⚠  " + ex.getMessage());
            }
            e.consume(); // keep dialog open
        });

        dialog.showAndWait();
    }

    // =========================================================================
    //  TAB 1 — MANAGE BOOKS (ManageTabController)
    // =========================================================================

    private VBox buildManageTab() {
        GridPane grid = new GridPane();
        grid.setHgap(18); grid.setVgap(12);
        grid.add(UIHelper.createFormLabel("Book ID"),  0, 0); grid.add(fldId,     1, 0);
        grid.add(UIHelper.createFormLabel("Title"),    2, 0); grid.add(fldTitle,  3, 0);
        grid.add(UIHelper.createFormLabel("Author"),   0, 1); grid.add(fldAuthor, 1, 1);
        grid.add(UIHelper.createFormLabel("Genre"),    2, 1); grid.add(fldGenre,  3, 1);
        grid.add(UIHelper.createFormLabel("Quantity"), 0, 2); grid.add(fldQty,    1, 2);

        VBox formCard = UIHelper.panel(UIHelper.createSectionLabel("📋  Book Details"), grid);

        Button btnAdd    = UIHelper.createButton("➕  Add Book", "#10b981");
        Button btnUpdate = UIHelper.createButton("✏️  Update",   "#3b82f6");
        Button btnDelete = UIHelper.createButton("🗑️  Delete",   "#ef4444");
        Button btnClear  = UIHelper.createButton("🔄  Clear",    "#6b7280");
        btnAdd.setOnAction(e    -> onAdd());
        btnUpdate.setOnAction(e -> onUpdate());
        btnDelete.setOnAction(e -> onDelete());
        btnClear.setOnAction(e  -> clearForm());

        HBox actionRow = new HBox(10, btnAdd, btnUpdate, btnDelete, btnClear);
        actionRow.setAlignment(Pos.CENTER_LEFT);

        Button btnSearch  = UIHelper.createButton("🔍  Search",   "#8b5cf6");
        Button btnShowAll = UIHelper.createButton("📋  Show All", "#475569");
        btnSearch.setOnAction(e  -> onSearch());
        btnShowAll.setOnAction(e -> { fldSearch.clear(); refreshManageTable(); });

        HBox searchRow = new HBox(10,
                UIHelper.createFormLabel("Search"), fldSearch, btnSearch, btnShowAll);
        searchRow.setAlignment(Pos.CENTER_LEFT);

        tblManage.setItems(bookList);
        tblManage.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tblManage.setPlaceholder(new Label("No books yet — add one above!"));
        configureBookColumns(tblManage);
        configureRowHighlighting(tblManage);
        tblManage.setOnMouseClicked(e -> {
            Book sel = tblManage.getSelectionModel().getSelectedItem();
            if (sel != null) fillForm(sel);
        });

        VBox tab = new VBox(12, formCard, actionRow, searchRow, tblManage);
        tab.setPadding(new Insets(16));
        VBox.setVgrow(tblManage, Priority.ALWAYS);
        return tab;
    }

    private void onAdd() {
        try {
            Book b = parseBookForm();
            libraryService.getLibraryManager().addBook(b);
            UIHelper.showInfo("Book Added", "\"" + b.getTitle() + "\" added.");
            clearForm(); refreshAll();
        } catch (Exception ex) { UIHelper.showError("Cannot Add", ex.getMessage()); }
    }

    private void onUpdate() {
        try {
            libraryService.getLibraryManager().updateBook(parseBookForm());
            UIHelper.showInfo("Updated", "Book details updated.");
            clearForm(); refreshAll();
        } catch (Exception ex) { UIHelper.showError("Cannot Update", ex.getMessage()); }
    }

    private void onDelete() {
        String id = fldId.getText().trim();
        if (id.isEmpty()) { UIHelper.showWarning("No ID", "Enter a Book ID first."); return; }
        if (UIHelper.showConfirm("Confirm Delete", "Remove book \"" + id + "\"?")) {
            try {
                libraryService.getLibraryManager().deleteBook(id);
                UIHelper.showInfo("Deleted", "Book removed.");
                clearForm(); refreshAll();
            } catch (Exception ex) { UIHelper.showError("Cannot Delete", ex.getMessage()); }
        }
    }

    private void onSearch() {
        String q = fldSearch.getText().trim();
        if (q.isEmpty()) { refreshManageTable(); return; }
        List<Book> results = libraryService.getLibraryManager().searchBooks(q);
        tblManage.setItems(FXCollections.observableArrayList(results));
        if (results.isEmpty()) UIHelper.showInfo("No Results", "No books match \"" + q + "\".");
    }

    private Book parseBookForm() throws Exception {
        String id = fldId.getText().trim(), ttl = fldTitle.getText().trim();
        String au = fldAuthor.getText().trim(), gen = fldGenre.getText().trim();
        String qs = fldQty.getText().trim();
        if (id.isEmpty())  throw new Exception("Book ID is required.");
        if (ttl.isEmpty()) throw new Exception("Title is required.");
        if (au.isEmpty())  throw new Exception("Author is required.");
        if (qs.isEmpty())  throw new Exception("Quantity is required.");
        try {
            return new Book(id, ttl, au, gen.isEmpty() ? "General" : gen, Integer.parseInt(qs));
        } catch (NumberFormatException e) { throw new Exception("Quantity must be a number."); }
    }

    private void fillForm(Book b) {
        fldId.setText(b.getId()); fldTitle.setText(b.getTitle());
        fldAuthor.setText(b.getAuthor()); fldGenre.setText(b.getGenre());
        fldQty.setText(String.valueOf(b.getQuantity()));
    }

    private void clearForm() {
        fldId.clear(); fldTitle.clear(); fldAuthor.clear();
        fldGenre.clear(); fldQty.clear();
        tblManage.getSelectionModel().clearSelection();
    }

    // =========================================================================
    //  TAB 2 — ISSUE / RETURN (IssueReturnTabController)
    // =========================================================================

    private VBox buildIssueTab() {
        String defaultUser = currentUser != null ? currentUser.getUsername() : "";

        // ── Overdue notification banner ───────────────────────────────────────
        lblOverdueNotice = new Label();
        lblOverdueNotice.setWrapText(true);
        lblOverdueNotice.setMaxWidth(Double.MAX_VALUE);
        lblOverdueNotice.setStyle(
                "-fx-background-color:#fef2f2;-fx-text-fill:#dc2626;"
              + "-fx-padding:10 16;-fx-background-radius:8;"
              + "-fx-font-size:12px;-fx-font-weight:bold;");
        refreshOverdueNotice();

        // ── Issue panel ───────────────────────────────────────────────────────
        TextField fldIssueUser = UIHelper.createField("Borrower username", 200);
        fldIssueUser.setText(defaultUser);

        Button btnIssue = UIHelper.createButton("📤  Issue Book", "#ef4444");
        btnIssue.setMinWidth(140);
        btnIssue.setOnAction(e -> {
            String id   = fldIssueId.getText().trim();
            String user = fldIssueUser.getText().trim();
            if (id.isEmpty() || user.isEmpty()) {
                UIHelper.showWarning("Input Required", "Enter both Book ID and Borrower username.");
                return;
            }
            try {
                Transaction txn = libraryService.issueBook(id, user);
                UIHelper.showInfo("Issued",
                        "\"" + txn.getBookTitle() + "\" issued to " + user
                      + ".\nDue: " + txn.getExpectedReturnDate());
                fldIssueId.clear(); refreshAll(); refreshOverdueNotice();
            } catch (Exception ex) { UIHelper.showError("Cannot Issue", ex.getMessage()); }
        });

        GridPane issueGrid = new GridPane();
        issueGrid.setHgap(12); issueGrid.setVgap(10);
        issueGrid.add(UIHelper.createFormLabel("Book ID"),  0, 0); issueGrid.add(fldIssueId,   1, 0);
        issueGrid.add(UIHelper.createFormLabel("Borrower"), 0, 1); issueGrid.add(fldIssueUser, 1, 1);
        issueGrid.add(btnIssue, 1, 2);
        VBox issuePanel = UIHelper.panel(
                UIHelper.createPanelHeading("📤  Issue a Book", "#ef4444"), issueGrid);

        // ── Return panel ──────────────────────────────────────────────────────
        fldReturnUser.setText(defaultUser);
        Button btnReturn = UIHelper.createButton("📥  Return Book", "#10b981");
        btnReturn.setMinWidth(140);
        btnReturn.setOnAction(e -> {
            String id   = fldReturnId.getText().trim();
            String user = fldReturnUser.getText().trim();
            if (id.isEmpty()) { UIHelper.showWarning("Required", "Enter a Book ID."); return; }
            try {
                Transaction txn = libraryService.returnBook(id, user.isEmpty() ? "unknown" : user);
                String msg = "Book returned successfully.";
                if (txn != null && txn.getFine() > 0) msg += "\n⚠  Overdue Fine: " + txn.getFineDisplay();
                UIHelper.showInfo("Returned", msg);
                fldReturnId.clear(); refreshAll(); refreshOverdueNotice();
            } catch (Exception ex) { UIHelper.showError("Cannot Return", ex.getMessage()); }
        });

        GridPane returnGrid = new GridPane();
        returnGrid.setHgap(12); returnGrid.setVgap(10);
        returnGrid.add(UIHelper.createFormLabel("Book ID"),  0, 0); returnGrid.add(fldReturnId,   1, 0);
        returnGrid.add(UIHelper.createFormLabel("Borrower"), 0, 1); returnGrid.add(fldReturnUser, 1, 1);
        returnGrid.add(btnReturn, 1, 2);
        VBox returnPanel = UIHelper.panel(
                UIHelper.createPanelHeading("📥  Return a Book", "#10b981"), returnGrid);

        HBox panels = new HBox(16, issuePanel, returnPanel);
        HBox.setHgrow(issuePanel, Priority.ALWAYS);
        HBox.setHgrow(returnPanel, Priority.ALWAYS);

        tblIssued = new TableView<>();
        tblIssued.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tblIssued.setPlaceholder(new Label("No books are currently issued."));
        configureBookColumns(tblIssued);
        configureRowHighlighting(tblIssued);

        VBox tab = new VBox(14, lblOverdueNotice, panels,
                UIHelper.createSectionLabel("📋  Currently Issued Books"), tblIssued);
        tab.setPadding(new Insets(16));
        VBox.setVgrow(tblIssued, Priority.ALWAYS);
        return tab;
    }

    /** Refreshes the overdue notification banner on the Issue/Return tab. */
    private void refreshOverdueNotice() {
        if (lblOverdueNotice == null) return;
        List<Transaction> overdue = libraryService.getOverdueTransactions();
        if (overdue.isEmpty()) {
            lblOverdueNotice.setText("");
            lblOverdueNotice.setVisible(false);
            lblOverdueNotice.setManaged(false);
        } else {
            StringBuilder sb = new StringBuilder("⚠ OVERDUE BOOKS (" + overdue.size() + "): ");
            int shown = 0;
            for (Transaction t : overdue) {
                if (shown++ > 0) sb.append("  |  ");
                if (shown > 4) { sb.append("… and more"); break; }
                sb.append(t.getBookTitle()).append(" (").append(t.getBorrowerUsername()).append(")");
            }
            lblOverdueNotice.setText(sb.toString());
            lblOverdueNotice.setVisible(true);
            lblOverdueNotice.setManaged(true);
        }
    }

    // =========================================================================
    //  TAB 3 — DASHBOARD (DashboardTabController)
    // =========================================================================

    private ScrollPane buildDashboardTab() {
        HBox statCards = new HBox(14,
                UIHelper.createStatCard("Total Books",   lblTotal,      "#3b82f6", "📚"),
                UIHelper.createStatCard("Available",     lblAvailable,  "#10b981", "✅"),
                UIHelper.createStatCard("Issued Copies", lblIssued,     "#ef4444", "📤"),
                UIHelper.createStatCard("Low Stock",     lblLowStock,   "#f59e0b", "⚠️"),
                UIHelper.createStatCard("Out of Stock",  lblOutOfStock, "#64748b", "❌"));
        statCards.setAlignment(Pos.CENTER);

        VBox most    = UIHelper.createAccentCard("🏆  Most Issued",      lblMostIssued, "#6366f1");
        VBox utilPct = UIHelper.createAccentCard("📈  Stock Utilization", lblUtilPct,    "#0ea5e9");
        HBox infoRow = new HBox(16, most, utilPct);
        HBox.setHgrow(most, Priority.ALWAYS);
        HBox.setHgrow(utilPct, Priority.ALWAYS);

        tblLowStock.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tblLowStock.setPlaceholder(new Label("✅  All books are well-stocked!"));
        tblLowStock.setPrefHeight(180);
        tblLowStock.setMaxHeight(200);
        configureBookColumns(tblLowStock);
        configureRowHighlighting(tblLowStock);

        cmbFilter.setValue("All Books"); cmbFilter.setPrefWidth(200);
        Button btnFilter  = UIHelper.createButton("🔍  Filter",            "#8b5cf6");
        Button btnRefresh = UIHelper.createButton("🔄  Refresh Dashboard", "#3b82f6");
        btnFilter.setOnAction(e  -> applyViewFilter());
        btnRefresh.setOnAction(e -> refreshDashboard());

        HBox viewRow = new HBox(12,
                UIHelper.createFormLabel("Show"), cmbFilter, btnFilter,
                UIHelper.hSpacer(), btnRefresh);
        viewRow.setAlignment(Pos.CENTER_LEFT);

        tblDashView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tblDashView.setPlaceholder(new Label("No records to display."));
        tblDashView.setPrefHeight(280);
        configureBookColumns(tblDashView);
        configureRowHighlighting(tblDashView);

        VBox content = new VBox(18,
                UIHelper.createSectionLabel("📊  Library Overview"),
                statCards, infoRow,
                UIHelper.createSectionLabel("⚠️  Low Stock Alerts"), tblLowStock,
                UIHelper.createSectionLabel("📋  View Records"), viewRow, tblDashView);
        content.setPadding(new Insets(16));

        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.setStyle("-fx-background-color:#f0f4f8;-fx-background:#f0f4f8;");
        return sp;
    }

    private void applyViewFilter() {
        List<Book> filtered;
        switch (cmbFilter.getValue()) {
            case "Available Books": filtered = libraryService.getLibraryManager().getAvailableBooks(); break;
            case "Issued Books":    filtered = libraryService.getLibraryManager().getIssuedBooks();    break;
            default:                filtered = libraryService.getLibraryManager().getAllBooks();        break;
        }
        tblDashView.setItems(FXCollections.observableArrayList(filtered));
    }

    // =========================================================================
    //  TAB 4 — AUTH / USERS (AuthTabController) — Admin only
    // =========================================================================

    private ScrollPane buildAuthTab() {
        // ── Register panel ────────────────────────────────────────────────────
        TextField     regUser  = UIHelper.createField("Username", 220);
        TextField     regEmail = UIHelper.createField("Email address", 220);
        PasswordField regPwd   = UIHelper.createPasswordField("Password (min 8)", 220);
        PasswordField regCfm   = UIHelper.createPasswordField("Confirm password", 220);
        ComboBox<String> regRole = new ComboBox<>(
                FXCollections.observableArrayList("Librarian", "Member"));
        regRole.setValue("Member"); regRole.setPrefWidth(220);
        regRole.setStyle(UIHelper.FIELD_STYLE);

        Label strengthLbl = new Label("Strength: —");
        strengthLbl.setStyle("-fx-font-size:11px;-fx-font-weight:bold;-fx-text-fill:#6b7280;");
        regPwd.textProperty().addListener((obs, o, n) -> {
            String s = util.PasswordUtil.getStrength(n);
            strengthLbl.setText("Strength: " + s);
            strengthLbl.setStyle("-fx-font-size:11px;-fx-font-weight:bold;-fx-text-fill:" + strengthColorCss(s) + ";");
        });

        Label regStatus = new Label();
        regStatus.setWrapText(true); regStatus.setMaxWidth(460);

        Button btnReg = UIHelper.createButton("➕  Register User", "#10b981");
        btnReg.setOnAction(e -> {
            regStatus.setText("");
            User.Role role = "Librarian".equals(regRole.getValue())
                    ? User.Role.LIBRARIAN : User.Role.MEMBER;
            try {
                userService.register(regUser.getText().trim(),
                        regEmail.getText().trim(), regPwd.getText(), regCfm.getText(), role);
                regStatus.setStyle("-fx-text-fill:#059669;-fx-font-size:12px;");
                regStatus.setText("✅  User registered.");
                regUser.clear(); regEmail.clear(); regPwd.clear(); regCfm.clear();
                refreshUsersTable();
            } catch (exceptions.InvalidInputException ex) {
                regStatus.setStyle("-fx-text-fill:#ef4444;-fx-font-size:12px;");
                regStatus.setText("⚠  " + ex.getMessage());
            }
        });

        GridPane regGrid = new GridPane();
        regGrid.setHgap(14); regGrid.setVgap(10);
        regGrid.add(UIHelper.createFormLabel("Username"), 0, 0); regGrid.add(regUser,  1, 0);
        regGrid.add(UIHelper.createFormLabel("Email"),    0, 1); regGrid.add(regEmail, 1, 1);
        regGrid.add(UIHelper.createFormLabel("Password"), 0, 2); regGrid.add(regPwd,   1, 2);
        regGrid.add(strengthLbl,                          1, 3);
        regGrid.add(UIHelper.createFormLabel("Confirm"),  0, 4); regGrid.add(regCfm,   1, 4);
        regGrid.add(UIHelper.createFormLabel("Role"),     0, 5); regGrid.add(regRole,  1, 5);

        VBox regPanel = UIHelper.panel(
                UIHelper.createSectionLabel("➕  Register New User"),
                regGrid, regStatus, btnReg);

        // ── Users table + delete / unlock ─────────────────────────────────────
        tblUsersRef = buildUserTable();

        Button btnDeleteUser = UIHelper.createButton("🗑  Delete User", "#ef4444");
        btnDeleteUser.setOnAction(e -> {
            User sel = tblUsersRef.getSelectionModel().getSelectedItem();
            if (sel == null) { UIHelper.showWarning("Select", "Select a user first."); return; }
            if (UIHelper.showConfirm("Delete User", "Remove \"" + sel.getUsername() + "\"?")) {
                try {
                    userService.deleteUser(sel.getUsername(), currentUser.getUsername());
                    UIHelper.showInfo("Deleted", "User removed.");
                    refreshUsersTable();
                } catch (exceptions.InvalidInputException ex) {
                    UIHelper.showError("Cannot Delete", ex.getMessage());
                }
            }
        });

        Button btnUnlock = UIHelper.createButton("🔓  Unlock", "#3b82f6");
        btnUnlock.setOnAction(e -> {
            User sel = tblUsersRef.getSelectionModel().getSelectedItem();
            if (sel == null) { UIHelper.showWarning("Select", "Select a user first."); return; }
            try {
                userService.unlockUser(sel.getUsername());
                UIHelper.showInfo("Unlocked", "Account unlocked.");
                refreshUsersTable();
            } catch (exceptions.InvalidInputException ex) {
                UIHelper.showError("Error", ex.getMessage());
            }
        });

        HBox userActions = new HBox(10, btnDeleteUser, btnUnlock);
        userActions.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(16,
                UIHelper.createSectionLabel("🔐  Authentication & User Management"),
                regPanel,
                UIHelper.createSectionLabel("👥  Registered Users"),
                tblUsersRef, userActions);
        content.setPadding(new Insets(16));
        VBox.setVgrow(tblUsersRef, Priority.ALWAYS);

        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.setStyle("-fx-background-color:#f0f4f8;-fx-background:#f0f4f8;");
        return sp;
    }

    private TableView<User> buildUserTable() {
        TableView<User> tbl = new TableView<>();
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tbl.setPlaceholder(new Label("No users registered."));
        tbl.setPrefHeight(280);

        TableColumn<User, String> colUser  = strCol("Username", 130,
                d -> new SimpleStringProperty(d.getValue().getUsername()));
        TableColumn<User, String> colEmail = strCol("Email (Decrypted)", 200,
                d -> new SimpleStringProperty(userService.getDecryptedEmail(d.getValue())));
        TableColumn<User, String> colRole  = strCol("Role", 90,
                d -> new SimpleStringProperty(d.getValue().getRoleDisplay()));
        TableColumn<User, String> colPwd   = strCol("Password", 90,
                d -> new SimpleStringProperty("●●●●●●●●"));
        TableColumn<User, String> colLock  = strCol("Locked", 70,
                d -> new SimpleStringProperty(d.getValue().isLocked() ? "🔒 Yes" : ""));
        TableColumn<User, String> colDate  = strCol("Registered", 150,
                d -> new SimpleStringProperty(
                        d.getValue().getCreatedAt() != null
                        ? d.getValue().getCreatedAt().toString().substring(0, 19).replace("T", " ")
                        : "—"));

        tbl.getColumns().addAll(colUser, colEmail, colRole, colPwd, colLock, colDate);
        tbl.setItems(FXCollections.observableArrayList(userService.getAllUsers()));
        return tbl;
    }

    private void refreshUsersTable() {
        if (tblUsersRef != null)
            tblUsersRef.setItems(FXCollections.observableArrayList(userService.getAllUsers()));
    }

    // =========================================================================
    //  TAB 5 — TRANSACTIONS (TransactionTabController)
    // =========================================================================

    private VBox buildTransactionsTab() {
        cmbTxnFilter.setValue("All Transactions"); cmbTxnFilter.setPrefWidth(200);
        Button btnFilter  = UIHelper.createButton("🔍  Filter",  "#8b5cf6");
        Button btnRefresh = UIHelper.createButton("🔄  Refresh", "#3b82f6");
        btnFilter.setOnAction(e  -> applyTxnFilter());
        btnRefresh.setOnAction(e -> refreshTransactionsTab());

        HBox filterRow = new HBox(12,
                UIHelper.createFormLabel("Show"), cmbTxnFilter, btnFilter,
                UIHelper.hSpacer(), btnRefresh);
        filterRow.setAlignment(Pos.CENTER_LEFT);

        tblTransactions = buildTransactionTable();

        VBox tab = new VBox(14,
                UIHelper.createSectionLabel("📜  Transaction History"),
                filterRow, tblTransactions);
        tab.setPadding(new Insets(16));
        VBox.setVgrow(tblTransactions, Priority.ALWAYS);
        return tab;
    }

    private TableView<Transaction> buildTransactionTable() {
        TableView<Transaction> tbl = new TableView<>();
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tbl.setPlaceholder(new Label("No transactions yet."));

        TableColumn<Transaction, String> colId   = strCol("Txn ID",   90,  d -> new SimpleStringProperty(d.getValue().getTransactionId()));
        TableColumn<Transaction, String> colBook = strCol("Book",    170,  d -> new SimpleStringProperty(d.getValue().getBookTitle()));
        TableColumn<Transaction, String> colBid  = strCol("Book ID",  80,  d -> new SimpleStringProperty(d.getValue().getBookId()));
        TableColumn<Transaction, String> colUser = strCol("Borrower",120,  d -> new SimpleStringProperty(d.getValue().getBorrowerUsername()));
        TableColumn<Transaction, String> colIss  = strCol("Issued",  100,  d -> new SimpleStringProperty(fmt(d.getValue().getIssueDate())));
        TableColumn<Transaction, String> colDue  = strCol("Due",     100,  d -> new SimpleStringProperty(fmt(d.getValue().getExpectedReturnDate())));
        TableColumn<Transaction, String> colRet  = strCol("Returned",100,  d -> new SimpleStringProperty(fmt(d.getValue().getActualReturnDate())));
        TableColumn<Transaction, String> colFine = strCol("Fine",     80,  d -> new SimpleStringProperty(d.getValue().getFineDisplay()));
        TableColumn<Transaction, String> colStat = strCol("Status",   90,  d -> new SimpleStringProperty(d.getValue().getStatusDisplay()));

        colStat.setCellFactory(tc -> new TableCell<Transaction, String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                setText(v);
                String fg = "Overdue".equals(v) ? "#ef4444" : "Returned".equals(v) ? "#059669" : "#3b82f6";
                setStyle("-fx-text-fill:" + fg + ";-fx-font-weight:bold;");
            }
        });
        colFine.setCellFactory(tc -> new TableCell<Transaction, String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                setText(v);
                setStyle("—".equals(v) ? "" : "-fx-text-fill:#ef4444;-fx-font-weight:bold;");
            }
        });

        tbl.getColumns().addAll(colId, colBook, colBid, colUser, colIss, colDue, colRet, colFine, colStat);
        return tbl;
    }

    private void applyTxnFilter() {
        List<Transaction> list;
        switch (cmbTxnFilter.getValue()) {
            case "Issued":   list = libraryService.getIssuedTransactions();  break;
            case "Returned": list = libraryService.getAllTransactions().stream()
                    .filter(t -> t.getStatus() == Transaction.Status.RETURNED)
                    .collect(java.util.stream.Collectors.toList());          break;
            case "Overdue":  list = libraryService.getOverdueTransactions(); break;
            default:         list = libraryService.getAllTransactions();     break;
        }
        tblTransactions.setItems(FXCollections.observableArrayList(list));
    }

    private void refreshTransactionsTab() { applyTxnFilter(); }

    // =========================================================================
    //  TAB 6 — REPORTS (ReportsTabController)
    // =========================================================================

    private ScrollPane buildReportsTab() {
        HBox reportCards = new HBox(14,
                UIHelper.createStatCard("Total Txns",   lblRptTotal,     "#3b82f6", "📜"),
                UIHelper.createStatCard("Issued Now",   lblRptIssued,    "#ef4444", "📤"),
                UIHelper.createStatCard("Overdue",      lblRptOverdue,   "#f59e0b", "⏰"),
                UIHelper.createStatCard("Total Fines",  lblRptFineTotal, "#10b981", "💰"));
        reportCards.setAlignment(Pos.CENTER);

        tblReportOverdue = buildTransactionTable();
        tblReportOverdue.setPrefHeight(220);
        tblReportOverdue.setPlaceholder(new Label("✅  No overdue books!"));

        tblReportTxn = buildTransactionTable();
        tblReportTxn.setPrefHeight(300);

        // ── CSV Export button ────────────────────────────────────────────────
        Button btnExport = UIHelper.createButton("📥  Export CSV", "#059669");
        btnExport.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Save Transactions CSV");
            fc.setInitialFileName("transactions_report.csv");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
            File file = fc.showSaveDialog(btnExport.getScene().getWindow());
            if (file != null) {
                try {
                    libraryService.exportTransactionsCsv(file.getAbsolutePath());
                    UIHelper.showInfo("Exported", "CSV saved to:\n" + file.getAbsolutePath());
                } catch (Exception ex) {
                    UIHelper.showError("Export Failed", ex.getMessage());
                }
            }
        });

        Button btnRefresh = UIHelper.createButton("🔄  Refresh Reports", "#3b82f6");
        btnRefresh.setOnAction(e -> {
            refreshReportsTab();
            tblReportOverdue.setItems(FXCollections.observableArrayList(
                    libraryService.getOverdueTransactions()));
        });

        HBox btnRow = new HBox(12, btnRefresh, UIHelper.hSpacer(), btnExport);
        btnRow.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(18,
                UIHelper.createSectionLabel("📊  Library Reports"),
                reportCards, btnRow,
                UIHelper.createSectionLabel("⏰  Overdue Books Report"), tblReportOverdue,
                UIHelper.createSectionLabel("📋  Complete Transaction History"), tblReportTxn);
        content.setPadding(new Insets(16));

        tblReportOverdue.setItems(FXCollections.observableArrayList(
                libraryService.getOverdueTransactions()));

        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.setStyle("-fx-background-color:#f0f4f8;-fx-background:#f0f4f8;");
        return sp;
    }

    private void refreshReportsTab() {
        List<Transaction> all     = libraryService.getAllTransactions();
        List<Transaction> issued  = libraryService.getIssuedTransactions();
        List<Transaction> overdue = libraryService.getOverdueTransactions();
        double totalFines = all.stream().mapToDouble(Transaction::getFine).sum();

        lblRptTotal.setText(String.valueOf(all.size()));
        lblRptIssued.setText(String.valueOf(issued.size()));
        lblRptOverdue.setText(String.valueOf(overdue.size()));
        lblRptFineTotal.setText(String.format("₹%.2f", totalFines));

        if (tblReportTxn != null) tblReportTxn.setItems(FXCollections.observableArrayList(all));
    }

    // =========================================================================
    //  TABLE CONFIGURATION
    // =========================================================================

    private void configureBookColumns(TableView<Book> table) {
        TableColumn<Book, String>  colId     = strCol("ID",     90, d -> new SimpleStringProperty(d.getValue().getId()));
        TableColumn<Book, String>  colTitle  = strCol("Title", 200, d -> new SimpleStringProperty(d.getValue().getTitle()));
        TableColumn<Book, String>  colAuthor = strCol("Author",160, d -> new SimpleStringProperty(d.getValue().getAuthor()));
        TableColumn<Book, String>  colGenre  = strCol("Genre", 120, d -> new SimpleStringProperty(d.getValue().getGenre()));
        TableColumn<Book, Integer> colQty    = intCol("Qty",    65, d -> new SimpleIntegerProperty(d.getValue().getQuantity()).asObject());
        TableColumn<Book, Integer> colIssued = intCol("Issued", 65, d -> new SimpleIntegerProperty(d.getValue().getIssuedCount()).asObject());
        TableColumn<Book, String>  colStatus = strCol("Status",110, d -> new SimpleStringProperty(d.getValue().getStatus()));

        colStatus.setCellFactory(tc -> new TableCell<Book, String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                setText(v);
                String fg = "Out of Stock".equals(v) ? "#ef4444" : "Low Stock".equals(v) ? "#d97706" : "#059669";
                setStyle("-fx-text-fill:" + fg + ";-fx-font-weight:bold;");
            }
        });
        centreInts(colQty, colIssued);
        table.getColumns().clear();
        table.getColumns().addAll(colId, colTitle, colAuthor, colGenre, colQty, colIssued, colStatus);
    }

    private void configureRowHighlighting(TableView<Book> table) {
        table.setRowFactory(tv -> new TableRow<Book>() {
            @Override protected void updateItem(Book b, boolean empty) {
                super.updateItem(b, empty);
                if (b == null || empty)       setStyle("");
                else if (b.isOutOfStock())    setStyle("-fx-background-color:#fee2e2;");
                else if (b.isLowStock())      setStyle("-fx-background-color:#fef3c7;");
                else if (getIndex() % 2 == 0) setStyle("-fx-background-color:#f8fafc;");
                else                          setStyle("");
            }
        });
    }

    // ── Column helpers ────────────────────────────────────────────────────────

    private static <S> TableColumn<S, String> strCol(String header, double w,
            javafx.util.Callback<TableColumn.CellDataFeatures<S, String>,
                    javafx.beans.value.ObservableValue<String>> f) {
        TableColumn<S, String> c = new TableColumn<>(header);
        c.setCellValueFactory(f); c.setPrefWidth(w); c.setSortable(true); return c;
    }

    private static <S> TableColumn<S, Integer> intCol(String header, double w,
            javafx.util.Callback<TableColumn.CellDataFeatures<S, Integer>,
                    javafx.beans.value.ObservableValue<Integer>> f) {
        TableColumn<S, Integer> c = new TableColumn<>(header);
        c.setCellValueFactory(f); c.setPrefWidth(w); c.setSortable(true); return c;
    }

    @SafeVarargs
    private static <S> void centreInts(TableColumn<S, Integer>... cols) {
        for (TableColumn<S, Integer> col : cols) {
            col.setCellFactory(tc -> new TableCell<S, Integer>() {
                @Override protected void updateItem(Integer v, boolean empty) {
                    super.updateItem(v, empty); setText(empty || v == null ? null : v.toString()); setAlignment(Pos.CENTER);
                }
            });
        }
    }

    // =========================================================================
    //  REFRESH HELPERS
    // =========================================================================

    private void refreshManageTable() {
        bookList.setAll(libraryService.getLibraryManager().getAllBooks());
    }

    private void refreshDashboard() {
        ArrayList<Book> books = libraryService.getLibraryManager().getAllBooks();
        lblTotal.setText(String.valueOf(DashboardUtil.getTotalBooks(books)));
        lblAvailable.setText(String.valueOf(DashboardUtil.getAvailableCount(books)));
        lblIssued.setText(String.valueOf(DashboardUtil.getTotalIssuedCopies(books)));
        lblLowStock.setText(String.valueOf(DashboardUtil.getLowStockCount(books)));
        lblOutOfStock.setText(String.valueOf(DashboardUtil.getOutOfStockCount(books)));
        lblMostIssued.setText(DashboardUtil.getMostIssuedTitle(books));
        lblUtilPct.setText(String.format("%.1f %%", DashboardUtil.getStockUtilization(books)));
        tblLowStock.setItems(FXCollections.observableArrayList(DashboardUtil.getLowStockBooks(books)));
        applyViewFilter();
        lblSummary.setText(DashboardUtil.buildSummary(books));
    }

    private void refreshAll() {
        refreshManageTable();
        refreshDashboard();
        refreshReportsTab();
        if (tblIssued != null)
            tblIssued.setItems(FXCollections.observableArrayList(
                    libraryService.getLibraryManager().getIssuedBooks()));
    }

    // =========================================================================
    //  TINY HELPERS
    // =========================================================================

    private static Tab makeTab(String label, javafx.scene.Node content) {
        Tab t = new Tab(label, content); t.setClosable(false); return t;
    }

    private static String fmt(Object date) {
        return date != null ? date.toString() : "—";
    }

    private static String strengthColorCss(String s) {
        switch (s) {
            case "Weak":        return "#ef4444";
            case "Fair":        return "#f59e0b";
            case "Strong":      return "#3b82f6";
            case "Very Strong": return "#10b981";
            default:            return "#6b7280";
        }
    }
}
