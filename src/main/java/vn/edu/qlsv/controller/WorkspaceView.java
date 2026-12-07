package vn.edu.qlsv.controller;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.*;
import javafx.stage.Window;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;
import vn.edu.qlsv.config.DatabaseConfig;
import vn.edu.qlsv.dao.SchoolRepository;
import vn.edu.qlsv.dao.AuthRepository;
import vn.edu.qlsv.model.*;
import vn.edu.qlsv.service.SchoolService;
import vn.edu.qlsv.service.AuthService;
import vn.edu.qlsv.service.SchoolAccessService;
import vn.edu.qlsv.util.CampusPhoto;
import vn.edu.qlsv.util.SchoolImages;

/** Điều phối giao diện desktop: danh mục, biểu mẫu, bộ lọc và tác vụ nền. */
public final class WorkspaceView {
    private final BorderPane root = new BorderPane();
    private final SchoolAccessService access;
    private final AuthService auth;
    private final User user;
    private final Label status = new Label("Đang chuẩn bị dữ liệu...");
    private final ProgressIndicator progress = new ProgressIndicator();
    private final Map<EntityType, Button> navigation = new EnumMap<>(EntityType.class);
    private final Button overviewButton = new Button("◈   Tổng quan");
    private final Button accountsButton = new Button("◎   Tài khoản");
    private final Button profileButton = new Button("◎   Hồ sơ");
    private Map<EntityType, List<DataRow>> data = new EnumMap<>(EntityType.class);
    private EntityType current;
    private TableView<DataRow> table;
    private TextField search;
    private ComboBox<Choice> filterOne;
    private ComboBox<Choice> filterTwo;
    private Label summary;
    private boolean busy;
    private final Runnable disconnect;

    private record Choice(Long id, String label) {
        @Override public String toString() { return label; }
    }

    public WorkspaceView(DatabaseConfig config, User user, Runnable logout) {
        this(user, logout, new SchoolAccessService(user, new AuthService(new AuthRepository(config)), new SchoolRepository(config)),
            new AuthService(new AuthRepository(config)));
    }

    WorkspaceView(User user, Runnable disconnect, SchoolAccessService access, AuthService auth) {
        this.user = user;
        this.access = access;
        this.auth = auth;
        this.disconnect = disconnect;
        root.getStyleClass().add("workspace");
        root.setLeft(sidebar());
        progress.setPrefSize(16, 16);
        progress.setVisible(false);
        HBox footer = new HBox(10, progress, status);
        footer.getStyleClass().add("status-bar");
        footer.setAlignment(Pos.CENTER_LEFT);
        root.setBottom(footer);
        root.setCenter(new StackPane(new Label("Đang khởi tạo các bảng dữ liệu...")));
    }

    public BorderPane root() { return root; }

    public void initialize() {
        background(access::snapshot, snapshot -> {
            data = snapshot;
            if (user.isAdmin()) showOverview(); else showMyCourses();
        }, error -> {
            VBox panel = new VBox(18, title("Chưa mở được dữ liệu"),
                    text(SchoolService.errorMessage(error), "muted"));
            panel.setPadding(new Insets(40));
            Button retry = new Button("Thử lại");
            retry.getStyleClass().add("primary");
            retry.setOnAction(event -> initialize());
            Button back = new Button("Về đăng nhập");
            back.setOnAction(event -> disconnect.run());
            panel.getChildren().add(new HBox(12, retry, back));
            root.setCenter(panel);
        });
    }

    private Node sidebar() {
        Label brand = text("QUẢN LÝ SINH VIÊN", "brand");
        Label school = text("Đại học Điện lực", "school-caption");
        VBox identity = new VBox(4, brand, school);
        HBox schoolBrand = new HBox(10, SchoolImages.logo(45), identity);
        schoolBrand.setAlignment(Pos.CENTER_LEFT);
        Label subtitle = text("Quản lý sinh viên\nvà kế hoạch học tập", "sidebar-subtitle");
        VBox box = new VBox(10, schoolBrand, subtitle);
        box.setPrefWidth(238);
        box.getStyleClass().add("sidebar");
        Label group = text("KHÔNG GIAN LÀM VIỆC", "nav-caption");
        VBox.setMargin(group, new Insets(28, 0, 4, 0));
        box.getChildren().add(group);
        overviewButton.getStyleClass().add("nav-button");
        overviewButton.setMaxWidth(Double.MAX_VALUE);
        overviewButton.setOnAction(event -> showOverview());
        if (user.isAdmin()) box.getChildren().add(overviewButton);
        String[] icons = {"▤", "◎", "▧", "▦", "◇"};
        int index = 0;
        for (EntityType type : EntityType.values()) {
            if (!user.isAdmin() && type != EntityType.PLAN) continue;
            Button button = new Button(icons[index++] + "   " + type.title);
            if (!user.isAdmin()) button.setText("◇   Môn học của tôi");
            button.getStyleClass().add("nav-button");
            button.setMaxWidth(Double.MAX_VALUE);
            button.setOnAction(event -> { if (user.isAdmin()) showEntity(type); else showMyCourses(); });
            navigation.put(type, button);
            box.getChildren().add(button);
        }
        if (user.isAdmin()) {
            accountsButton.getStyleClass().add("nav-button");
            accountsButton.setMaxWidth(Double.MAX_VALUE);
            accountsButton.setOnAction(event -> showAccounts());
            box.getChildren().add(accountsButton);
        }
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        profileButton.getStyleClass().add("profile-tab");
        profileButton.setMaxWidth(Double.MAX_VALUE);
        profileButton.setOnAction(event -> showProfile());
        Button logout = new Button("Đăng xuất");
        logout.getStyleClass().add("profile-tab");
        logout.setMaxWidth(Double.MAX_VALUE);
        logout.setOnAction(event -> {
            if (confirm("Đăng xuất?", "Bạn sẽ quay lại màn hình đăng nhập. Dữ liệu đã lưu vẫn được giữ.")) disconnect.run();
        });
        box.getChildren().addAll(spacer, profileButton, logout);
        return box;
    }

    private void active(EntityType type) {
        current = type;
        overviewButton.getStyleClass().remove("selected");
        accountsButton.getStyleClass().remove("selected");
        profileButton.getStyleClass().remove("selected");
        navigation.values().forEach(button -> button.getStyleClass().remove("selected"));
        Button selected = type == null ? overviewButton : navigation.get(type);
        if (selected != null) selected.getStyleClass().add("selected");
    }

    private void showOverview() {
        if (!user.isAdmin()) { showMyCourses(); return; }
        active(null);
        VBox page = new VBox(24);
        page.setPadding(new Insets(30));
        page.getChildren().addAll(text("KHÔNG GIAN HỌC TẬP", "eyebrow"), title("Mọi kế hoạch, một nơi quản lý."),
                text("Theo dõi sinh viên và sắp xếp môn học theo từng học kỳ.", "muted"));
        HBox cards = new HBox(14);
        String[] colors = {"blue", "indigo", "peach", "pink", "purple"};
        int index = 0;
        for (EntityType type : EntityType.values()) {
            Label count = text(String.valueOf(data.getOrDefault(type, List.of()).size()), "stat-number");
            VBox card = new VBox(10, text(type.title, "stat-label"), count);
            card.getStyleClass().addAll("stat-card", colors[index++]);
            card.setMinWidth(0);
            card.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(card, Priority.ALWAYS);
            card.setOnMouseClicked(event -> showEntity(type));
            cards.getChildren().add(card);
        }
        page.getChildren().add(cards);
        VBox guide = new VBox(14, text("Bắt đầu một kế hoạch mới", "section-title"),
            text("01   Tạo lớp và thêm thông tin sinh viên.", "body-text"),
            text("02   Khai báo môn học, tín chỉ và học kỳ.", "body-text"),
            text("03   Chọn sinh viên và học kỳ, thêm các môn cần học.", "body-text"));
        guide.getStyleClass().add("surface");
        Button plan = new Button("Mở kế hoạch học tập  →");
        plan.getStyleClass().add("primary");
        plan.setOnAction(event -> showEntity(EntityType.PLAN));
        guide.getChildren().add(plan);
        CampusPhoto campus = new CampusPhoto();
        campus.setImageName("san_truong.jpg");
        campus.setAccessibleText("Sân trường và khuôn viên Đại học Điện lực");
        campus.setMinHeight(200);
        campus.setPrefHeight(210);
        VBox photoCard = new VBox(10, campus, text("Khuôn viên Đại học Điện lực", "school-caption"));
        photoCard.getStyleClass().add("campus-card");
        photoCard.setPrefWidth(350);
        photoCard.setMinWidth(280);
        HBox welcome = new HBox(18, guide, photoCard);
        HBox.setHgrow(guide, Priority.ALWAYS);
        HBox.setHgrow(photoCard, Priority.SOMETIMES);
        guide.setMinWidth(0);
        page.getChildren().add(welcome);
        HBox recentHeading = new HBox(text("Sinh viên mới thêm", "section-title"));
        Region stretch = new Region(); HBox.setHgrow(stretch, Priority.ALWAYS);
        Button refresh = new Button("Làm mới dữ liệu");
        refresh.setOnAction(event -> reload(null));
        recentHeading.getChildren().addAll(stretch, refresh);
        page.getChildren().add(recentHeading);
        TableView<DataRow> recent = new TableView<>();
        recent.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        addColumn(recent, "Mã sinh viên", "ma_sinh_vien");
        addColumn(recent, "Họ và tên", "ho_ten");
        addColumn(recent, "Lớp", "lop_id_label");
        recent.setItems(FXCollections.observableArrayList(data.getOrDefault(EntityType.STUDENT, List.of()).stream().limit(6).toList()));
        recent.setPlaceholder(new Label("Chưa có sinh viên. Hãy tạo lớp rồi thêm sinh viên đầu tiên."));
        recent.setPrefHeight(250);
        page.getChildren().add(recent);
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        root.setCenter(scroll);
    }

    private void showProfile() {
        background(access::profile, profile -> {
            active(null);
            overviewButton.getStyleClass().remove("selected");
            profileButton.getStyleClass().add("selected");
            VBox page = new VBox(22, text("THÔNG TIN CÁ NHÂN", "eyebrow"), title("Hồ sơ"),
                text("Thông tin tài khoản và hồ sơ sinh viên được liên kết của bạn.", "muted"));
            page.setPadding(new Insets(30));
            VBox account = new VBox(18, text("Thông tin tài khoản", "section-title"));
            account.getStyleClass().add("surface");
            GridPane identity = formGrid();
            profileField(identity, 0, "Tên đăng nhập", profile.text("ten_dang_nhap"));
            profileField(identity, 1, "Họ và tên", profile.text("ten_hien_thi"));
            account.getChildren().add(identity);
            page.getChildren().add(account);
            if (!profile.text("ma_sinh_vien").isBlank()) {
                VBox student = new VBox(18, text("Hồ sơ sinh viên", "section-title"));
                student.getStyleClass().add("surface");
                GridPane fields = formGrid();
                String[][] columns = {{"Mã sinh viên", "ma_sinh_vien"}, {"Họ và tên", "ho_ten"},
                    {"Lớp", "lop_label"}, {"Ngày sinh", "ngay_sinh"}, {"Giới tính", "gioi_tinh"},
                    {"Thư điện tử", "email"}, {"Số điện thoại", "so_dien_thoai"}, {"Địa chỉ", "dia_chi"}};
                for (int i = 0; i < columns.length; i++) profileField(fields, i, columns[i][0], profile.text(columns[i][1]));
                student.getChildren().add(fields); page.getChildren().add(student);
            } else if (!user.isAdmin()) {
                page.getChildren().add(text("Tài khoản chưa liên kết hồ sơ sinh viên. Vui lòng liên hệ quản trị viên.", "muted"));
            }
            Button refresh = new Button("Làm mới hồ sơ");
            refresh.setOnAction(event -> showProfile());
            page.getChildren().add(refresh);
            ScrollPane scroll = new ScrollPane(page); scroll.setFitToWidth(true);
            root.setCenter(scroll);
        }, error -> alert("Không tải được hồ sơ", SchoolService.errorMessage(error)));
    }

    private static void profileField(GridPane grid, int row, String label, String value) {
        Label content = new Label(value.isBlank() ? "Chưa cập nhật" : value);
        content.setWrapText(true); content.setMaxWidth(650);
        grid.addRow(row, text(label, "muted"), content);
    }

    private void showMyCourses() {
        active(EntityType.PLAN);
        VBox page = new VBox(18);
        page.setPadding(new Insets(30));
        page.getChildren().addAll(text("KHÔNG GIAN HỌC TẬP CỦA BẠN", "eyebrow"), title("Môn học của tôi"),
            text("Danh sách môn cần học trong từng học kỳ của " + user.displayName() + ".", "muted"));
        search = new TextField();
        search.setPromptText("Tìm mã môn, tên môn hoặc học kỳ...");
        search.setPrefWidth(330);
        search.textProperty().addListener((o, old, value) -> applyFilters());
        filterOne = null;
        filterTwo = new ComboBox<>();
        filterTwo.getItems().add(new Choice(null, "Tất cả học kỳ"));
        Map<Long, String> semesters = new LinkedHashMap<>();
        for (DataRow row : data.getOrDefault(EntityType.PLAN, List.of()))
            semesters.put(((Number) row.value("hoc_ky_id")).longValue(), row.text("hoc_ky_id_label"));
        semesters.forEach((id, label) -> filterTwo.getItems().add(new Choice(id, label)));
        filterTwo.getSelectionModel().selectFirst();
        filterTwo.setPrefWidth(260);
        filterTwo.setOnAction(event -> applyFilters());
        Button refresh = new Button("Làm mới");
        refresh.setOnAction(event -> reload(null));
        FlowPane filters = new FlowPane(12, 10, search, filterTwo, refresh);
        table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        addColumn(table, "Mã môn", "ma_mon");
        addColumn(table, "Tên môn học", "ten_mon");
        addColumn(table, "Số tín chỉ", "so_tin_chi");
        addColumn(table, "Học kỳ", "hoc_ky_id_label");
        addColumn(table, "Ngày bắt đầu", "ngay_bat_dau");
        addColumn(table, "Ngày kết thúc", "ngay_ket_thuc");
        addColumn(table, "Ghi chú", "ghi_chu");
        table.setPlaceholder(new Label(user.studentId() == null
            ? "Tài khoản chưa liên kết với sinh viên. Vui lòng liên hệ quản trị viên."
            : "Chưa có môn học được phân trong học kỳ này."));
        VBox.setVgrow(table, Priority.ALWAYS);
        summary = text("", "muted");
        page.getChildren().addAll(filters, table, summary);
        root.setCenter(page);
        applyFilters();
    }

    private void exportCsv(EntityType type) {
        if (!user.isAdmin()) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Lưu danh sách " + type.title.toLowerCase());
        chooser.setInitialFileName(type.table + ".csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Tệp dữ liệu CSV", "*.csv"));
        java.io.File destination = chooser.showSaveDialog(owner());
        if (destination == null) return;
        List<DataRow> rows = List.copyOf(table.getItems());
        background(() -> { access.exportCsv(type, rows, destination.toPath()); return true; },
            ignored -> status.setText("Đã xuất " + rows.size() + " bản ghi vào tệp CSV."),
            error -> alert("Không xuất được tệp", SchoolService.errorMessage(error)));
    }

    private void showAccounts() {
        if (!user.isAdmin()) return;
        background(() -> auth.accounts(user), accounts -> {
            active(null);
            overviewButton.getStyleClass().remove("selected");
            accountsButton.getStyleClass().add("selected");
            VBox page = new VBox(18, text("QUẢN TRỊ HỆ THỐNG", "eyebrow"), title("Tài khoản"),
                text("Cấp tài khoản và liên kết người dùng với hồ sơ sinh viên để xem đúng môn học của mình.", "muted"));
            page.setPadding(new Insets(30));
            TableView<AuthRepository.ManagedAccount> accountsTable = new TableView<>();
            accountsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
            accountColumn(accountsTable, "Tên đăng nhập", a -> a.user().username());
            accountColumn(accountsTable, "Họ và tên", a -> a.user().displayName());
            accountColumn(accountsTable, "Vai trò", a -> a.user().role().toString());
            accountColumn(accountsTable, "Sinh viên liên kết", AuthRepository.ManagedAccount::studentLabel);
            accountsTable.setItems(FXCollections.observableArrayList(accounts));
            accountsTable.setPlaceholder(new Label("Chưa có tài khoản."));
            VBox.setVgrow(accountsTable, Priority.ALWAYS);
            Button add = new Button("+  Cấp tài khoản"); add.getStyleClass().add("primary");
            add.setOnAction(event -> AccountEditor.show(owner(), user, auth, null, data.getOrDefault(EntityType.STUDENT, List.of()), this::showAccounts));
            Button edit = new Button("Sửa tài khoản");
            edit.disableProperty().bind(accountsTable.getSelectionModel().selectedItemProperty().isNull());
            edit.setOnAction(event -> AccountEditor.show(owner(), user, auth, accountsTable.getSelectionModel().getSelectedItem().user(),
                data.getOrDefault(EntityType.STUDENT, List.of()), this::showAccounts));
            Button delete = new Button("Xóa tài khoản"); delete.getStyleClass().add("danger");
            delete.disableProperty().bind(accountsTable.getSelectionModel().selectedItemProperty().isNull());
            delete.setOnAction(event -> {
                User selected = accountsTable.getSelectionModel().getSelectedItem().user();
                if (!confirm("Xóa tài khoản?", selected.username())) return;
                background(() -> { auth.deleteAccount(user, selected.id()); return true; }, ignored -> showAccounts(),
                    error -> alert("Không xóa được tài khoản", SchoolService.errorMessage(error)));
            });
            Button refresh = new Button("Làm mới"); refresh.setOnAction(event -> showAccounts());
            page.getChildren().addAll(new HBox(10, add, edit, delete, refresh), accountsTable);
            root.setCenter(page);
        }, error -> alert("Không mở được danh sách tài khoản", SchoolService.errorMessage(error)));
    }

    private static void accountColumn(TableView<AuthRepository.ManagedAccount> table, String label,
                                       java.util.function.Function<AuthRepository.ManagedAccount, String> value) {
        TableColumn<AuthRepository.ManagedAccount, String> column = new TableColumn<>(label);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        column.setPrefWidth(220); table.getColumns().add(column);
    }

    private void showEntity(EntityType type) {
        if (!user.isAdmin()) { showMyCourses(); return; }
        active(type);
        VBox page = new VBox(18);
        page.setPadding(new Insets(30));
        page.getChildren().addAll(text("DANH MỤC / " + type.title.toUpperCase(Locale.ROOT), "eyebrow"),
                title(type.title), text(type.description, "muted"));
        search = new TextField();
        search.setPromptText("Tìm theo mã, tên hoặc thông tin hiển thị...");
        search.setPrefWidth(330);
        search.textProperty().addListener((observable, old, value) -> applyFilters());
        FlowPane filters = new FlowPane(12, 10);
        filters.getChildren().add(search);
        filterOne = null; filterTwo = null;
        if (type == EntityType.STUDENT) {
            filterOne = filter(EntityType.CLASS, "Tất cả lớp");
            filters.getChildren().add(filterOne);
        } else if (type == EntityType.PLAN) {
            filterOne = filter(EntityType.STUDENT, "Tất cả sinh viên");
            filterTwo = filter(EntityType.SEMESTER, "Tất cả học kỳ");
            filters.getChildren().addAll(filterOne, filterTwo);
        }
        page.getChildren().add(filters);

        table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        for (Field field : type.fields) {
            if (type == EntityType.STUDENT && List.of("dia_chi", "gioi_tinh").contains(field.name())) continue;
            addColumn(table, field.label(), field.name() + (field.kind() == Field.Kind.REFERENCE ? "_label" : ""));
        }
        if (type == EntityType.PLAN) addColumn(table, "Tín chỉ", "so_tin_chi");
        table.setPlaceholder(new Label("Chưa có dữ liệu hoặc không có kết quả phù hợp."));
        table.setRowFactory(view -> {
            TableRow<DataRow> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2 && !row.isEmpty()) details(type, row.getItem());
            });
            return row;
        });
        VBox.setVgrow(table, Priority.ALWAYS);
        Button add = new Button("+  Thêm mới");
        add.getStyleClass().add("primary");
        add.setOnAction(event -> edit(type, null));
        Button edit = new Button("Sửa");
        edit.setOnAction(event -> edit(type, table.getSelectionModel().getSelectedItem()));
        Button detail = new Button("Chi tiết");
        detail.setOnAction(event -> details(type, table.getSelectionModel().getSelectedItem()));
        Button delete = new Button("Xóa");
        delete.getStyleClass().add("danger");
        delete.setOnAction(event -> delete(type));
        for (Button button : List.of(edit, detail, delete)) button.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        Button refresh = new Button("Làm mới");
        refresh.setOnAction(event -> reload(null));
        HBox actions = new HBox(10, add, edit, detail, delete, refresh);
        Button export = new Button("Xuất CSV");
        export.setOnAction(event -> exportCsv(type));
        actions.getChildren().add(export);
        actions.setAlignment(Pos.CENTER_LEFT);
        summary = text("", "muted");
        page.getChildren().addAll(actions, table, summary);
        root.setCenter(page);
        applyFilters();
    }

    private ComboBox<Choice> filter(EntityType reference, String allLabel) {
        ComboBox<Choice> box = new ComboBox<>();
        box.getItems().add(new Choice(null, allLabel));
        data.getOrDefault(reference, List.of()).forEach(row -> box.getItems().add(new Choice(row.id(), reference.label(row))));
        box.getSelectionModel().selectFirst();
        box.setPrefWidth(225);
        box.setOnAction(event -> applyFilters());
        return box;
    }

    private void applyFilters() {
        if (current == null || table == null || search == null) return;
        String query = normalize(search.getText());
        List<DataRow> filtered = data.getOrDefault(current, List.of()).stream().filter(row -> {
            String content = row.values().keySet().stream().map(row::text).reduce("", (a, b) -> a + " " + b);
            if (!normalize(content).contains(query)) return false;
            if (current == EntityType.STUDENT) return matches(row, "lop_id", filterOne);
            if (current == EntityType.PLAN) return matches(row, "sinh_vien_id", filterOne) && matches(row, "hoc_ky_id", filterTwo);
            return true;
        }).toList();
        table.setItems(FXCollections.observableArrayList(filtered));
        String result = "Hiển thị " + filtered.size() + " / " + data.getOrDefault(current, List.of()).size() + " bản ghi";
        if (current == EntityType.PLAN) {
            long credits = filtered.stream().mapToLong(row -> ((Number) row.value("so_tin_chi")).longValue()).sum();
            result += "   •   Tổng tín chỉ các dòng đang xem: " + credits;
            if (user.isAdmin() && (filterOne == null || filterOne.getValue() == null || filterOne.getValue().id() == null))
                result += "   •   Chọn sinh viên để xem tín chỉ cá nhân";
        }
        summary.setText(result);
    }

    private static boolean matches(DataRow row, String key, ComboBox<Choice> filter) {
        if (filter == null || filter.getValue() == null || filter.getValue().id() == null) return true;
        return ((Number) row.value(key)).longValue() == filter.getValue().id();
    }

    private static String normalize(String value) {
        return Normalizer.normalize(value.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace('đ', 'd').trim();
    }

    private static void addColumn(TableView<DataRow> view, String label, String key) {
        TableColumn<DataRow, String> column = new TableColumn<>(label);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().text(key)));
        column.setPrefWidth(key.contains("label") || key.equals("ho_ten") ? 220 : 145);
        column.setMinWidth(100);
        view.getColumns().add(column);
    }

    private void details(EntityType type, DataRow row) {
        if (row == null) return;
        Dialog<Void> dialog = new Dialog<>();
        prepareDialog(dialog, "Chi tiết · " + type.title);
        GridPane grid = formGrid();
        int index = 0;
        for (Field field : type.fields) {
            Label value = new Label(row.text(field.name() + (field.kind() == Field.Kind.REFERENCE ? "_label" : "")));
            value.setWrapText(true); value.setMaxWidth(420);
            grid.addRow(index++, text(field.label(), "muted"), value);
        }
        if (type == EntityType.PLAN) grid.addRow(index, text("Số tín chỉ", "muted"), new Label(row.text("so_tin_chi")));
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().add(new ButtonType("Đóng", ButtonBar.ButtonData.CANCEL_CLOSE));
        dialog.showAndWait();
    }

    private void edit(EntityType type, DataRow row) {
        if (!user.isAdmin()) return;
        for (Field field : type.fields) {
            if (field.kind() == Field.Kind.REFERENCE && data.getOrDefault(field.reference(), List.of()).isEmpty()) {
                alert("Cần bổ sung danh mục", "Hãy thêm dữ liệu " + field.reference().title.toLowerCase() + " trước khi tạo " + type.title.toLowerCase() + ".");
                return;
            }
        }
        Dialog<Void> dialog = new Dialog<>();
        prepareDialog(dialog, (row == null ? "Thêm mới · " : "Chỉnh sửa · ") + type.title);
        GridPane grid = formGrid();
        Map<Field, Control> controls = new LinkedHashMap<>();
        int index = 0;
        for (Field field : type.fields) {
            Control control = input(field, row);
            controls.put(field, control);
            grid.addRow(index++, new Label(field.label() + (field.required() ? " *" : "")), control);
        }
        Label validation = text("* Thông tin bắt buộc. Ngày nhập theo dd/MM/yyyy.", "form-hint");
        validation.setWrapText(true);
        validation.setMaxWidth(520);
        ScrollPane scroll = new ScrollPane(grid);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(Math.min(480, type.fields.size() * 58));
        VBox content = new VBox(12, scroll, validation);
        dialog.getDialogPane().setContent(content);
        ButtonType save = new ButtonType("Lưu thông tin", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(save, new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE));
        Button saveButton = (Button) dialog.getDialogPane().lookupButton(save);
        saveButton.getStyleClass().add("primary");
        final boolean[] saving = {false};
        dialog.setOnCloseRequest(event -> { if (saving[0]) event.consume(); });
        saveButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            event.consume();
            if (saving[0]) return;
            try {
                Map<String, Object> values = new LinkedHashMap<>();
                for (var entry : controls.entrySet()) values.put(entry.getKey().name(), read(entry.getValue()));
                Map<String, Object> validated = SchoolService.validate(type, values);
                saving[0] = true;
                dialog.getDialogPane().setDisable(true);
                validation.setText("Đang lưu dữ liệu...");
                background(() -> { access.save(type, row == null ? null : row.id(), validated); return true; }, ignored -> {
                    saving[0] = false;
                    dialog.close();
                    reload("Đã lưu " + type.title.toLowerCase() + ".");
                }, error -> {
                    saving[0] = false;
                    dialog.getDialogPane().setDisable(false);
                    validation.setText(SchoolService.errorMessage(error));
                    validation.getStyleClass().add("validation-error");
                });
            } catch (IllegalArgumentException exception) {
                validation.setText(exception.getMessage());
                if (!validation.getStyleClass().contains("validation-error")) validation.getStyleClass().add("validation-error");
            }
        });
        dialog.showAndWait();
    }

    private Control input(Field field, DataRow row) {
        Object value = row == null ? null : row.value(field.name());
        if (field.kind() == Field.Kind.DATE) {
            DatePicker picker = new DatePicker(value instanceof LocalDate date ? date : null);
            DateTimeFormatter format = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(java.time.format.ResolverStyle.STRICT);
            picker.setConverter(new StringConverter<>() {
                @Override public String toString(LocalDate date) { return date == null ? "" : date.format(format); }
                @Override public LocalDate fromString(String text) { return text == null || text.isBlank() ? null : LocalDate.parse(text.trim(), format); }
            });
            picker.setPromptText("dd/MM/yyyy");
            picker.setMaxWidth(Double.MAX_VALUE);
            return picker;
        }
        if (field.kind() == Field.Kind.REFERENCE) {
            ComboBox<Choice> combo = new ComboBox<>();
            combo.setPromptText("Chọn " + field.label().toLowerCase());
            combo.setMaxWidth(Double.MAX_VALUE);
            for (DataRow reference : data.get(field.reference())) {
                Choice choice = new Choice(reference.id(), field.reference().label(reference));
                combo.getItems().add(choice);
                if (value instanceof Number number && number.longValue() == reference.id()) combo.setValue(choice);
            }
            if (row == null && current == EntityType.PLAN) {
                ComboBox<Choice> filter = field.name().equals("sinh_vien_id") ? filterOne : field.name().equals("hoc_ky_id") ? filterTwo : null;
                if (filter != null && filter.getValue() != null && filter.getValue().id() != null)
                    combo.getItems().stream().filter(c -> c.id().equals(filter.getValue().id())).findFirst().ifPresent(combo::setValue);
            }
            return combo;
        }
        if (field.kind() == Field.Kind.CHOICE) {
            ComboBox<String> combo = new ComboBox<>(FXCollections.observableArrayList("Nam", "Nữ", "Khác"));
            combo.setValue(value == null ? null : value.toString());
            combo.setPromptText("Chọn giới tính");
            combo.setMaxWidth(Double.MAX_VALUE);
            return combo;
        }
        TextField text = new TextField(value == null ? "" : value.toString());
        text.setPromptText(field.label());
        return text;
    }

    private Object read(Control control) {
        if (control instanceof DatePicker picker) {
            try { return picker.getConverter().fromString(picker.getEditor().getText()); }
            catch (DateTimeParseException exception) { throw new IllegalArgumentException("Ngày không hợp lệ. Hãy nhập dd/MM/yyyy, ví dụ 25/09/2005."); }
        }
        if (control instanceof ComboBox<?> combo) return combo.getValue() instanceof Choice choice ? choice.id() : combo.getValue();
        return ((TextField) control).getText();
    }

    private void delete(EntityType type) {
        if (!user.isAdmin()) return;
        DataRow row = table.getSelectionModel().getSelectedItem();
        if (row == null) return;
        String name = type == EntityType.PLAN ? row.text("sinh_vien_id_label") + " / " + row.text("mon_hoc_id_label") : type.label(row);
        if (!confirm("Xóa " + type.title.toLowerCase() + "?", name + "\nThao tác này không thể hoàn tác.")) return;
        background(() -> { access.delete(type, row.id()); return true; }, ignored -> reload("Đã xóa bản ghi."),
                error -> alert("Không xóa được", SchoolService.errorMessage(error)));
    }

    private void reload(String message) {
        EntityType page = current;
        String query = search == null ? "" : search.getText();
        Long one = filterOne == null || filterOne.getValue() == null ? null : filterOne.getValue().id();
        Long two = filterTwo == null || filterTwo.getValue() == null ? null : filterTwo.getValue().id();
        background(access::snapshot, snapshot -> {
            data = snapshot;
            if (page == null) showOverview();
            else {
                if (user.isAdmin()) showEntity(page); else showMyCourses();
                select(filterOne, one); select(filterTwo, two);
                search.setText(query);
                applyFilters();
            }
            if (message != null) status.setText(message);
        }, error -> alert("Không tải được dữ liệu", SchoolService.errorMessage(error)));
    }

    private static void select(ComboBox<Choice> box, Long id) {
        if (box != null && id != null) box.getItems().stream().filter(c -> id.equals(c.id())).findFirst().ifPresent(box::setValue);
    }

    private <T> void background(Callable<T> work, Consumer<T> success, Consumer<Throwable> failure) {
        if (busy) return;
        busy = true;
        root.setDisable(true);
        progress.setVisible(true);
        status.setText("Đang xử lý dữ liệu...");
        Task<T> task = new Task<>() { @Override protected T call() throws Exception { return work.call(); } };
        task.setOnSucceeded(event -> { finish(); success.accept(task.getValue()); });
        task.setOnFailed(event -> { finish(); status.setText("Thao tác chưa hoàn tất."); failure.accept(task.getException()); });
        Thread thread = new Thread(task, "school-data-worker");
        thread.setDaemon(true);
        thread.start();
    }

    private void finish() {
        busy = false;
        root.setDisable(false);
        progress.setVisible(false);
        status.setText("Đã cập nhật dữ liệu.");
    }

    private Window owner() { return root.getScene().getWindow(); }
    private void prepareDialog(Dialog<?> dialog, String heading) {
        dialog.initOwner(owner());
        dialog.setTitle(heading);
        dialog.setHeaderText(heading);
        dialog.setResizable(true);
        dialog.getDialogPane().setPrefWidth(620);
        dialog.getDialogPane().getStylesheets().add(WorkspaceView.class.getResource("/vn/edu/qlsv/css/app.css").toExternalForm());
    }
    private void alert(String heading, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        prepareDialog(alert, heading);
        alert.setContentText(message);
        alert.getButtonTypes().setAll(new ButtonType("Đóng", ButtonBar.ButtonData.CANCEL_CLOSE));
        alert.showAndWait();
    }
    private boolean confirm(String heading, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        prepareDialog(alert, heading);
        alert.setContentText(message);
        ButtonType yes = new ButtonType("Xác nhận", ButtonBar.ButtonData.OK_DONE);
        ButtonType no = new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().setAll(yes, no);
        return alert.showAndWait().orElse(no) == yes;
    }
    private static GridPane formGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(18); grid.setVgap(16); grid.setPadding(new Insets(12));
        ColumnConstraints labels = new ColumnConstraints(145);
        ColumnConstraints fields = new ColumnConstraints(); fields.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(labels, fields);
        return grid;
    }
    private static Label title(String value) { return text(value, "page-title"); }
    private static Label text(String value, String style) {
        Label label = new Label(value); label.getStyleClass().add(style); label.setWrapText(true); return label;
    }
}
