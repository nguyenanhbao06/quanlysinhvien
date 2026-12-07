package vn.edu.qlsv.controller;

import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.image.WritableImage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.edu.qlsv.config.DatabaseConfig;
import vn.edu.qlsv.dao.SchoolRepository;
import vn.edu.qlsv.model.*;
import vn.edu.qlsv.service.SchoolAccessService;
import static org.junit.jupiter.api.Assertions.*;

/** Opt-in: cần toolkit đồ họa của Windows; chạy riêng khi kiểm tra giao diện. */
@EnabledIfSystemProperty(named = "qlsv.uiTests", matches = "true")
class WorkspaceViewTest {
    private final DatabaseConfig config = new DatabaseConfig("localhost", 3306, "ui_test", "test", "");
    private static final String CSS = WorkspaceView.class.getResource("/vn/edu/qlsv/css/app.css").toExternalForm();

    @Test void loadsFxmlAndRendersEveryScreenWithWorkingFilters() throws Exception {
        CountDownLatch ready = new CountDownLatch(1);
        Platform.startup(() -> { Platform.setImplicitExit(false); ready.countDown(); });
        assertTrue(ready.await(10, TimeUnit.SECONDS));
        try {
            onFx(() -> {
                try {
                    Parent login = FXMLLoader.load(getClass().getResource("/vn/edu/qlsv/auth.fxml"));
                    scene(login, 1060, 780);
                    screenshot(login, "login.png");
                    assertNotNull(login.lookup("#passwordField"));
                    assertNull(login.lookup("#hostField"));
                    assertNull(login.lookup("#registerTab"));
                    assertNull(login.lookup("#confirmationGroup"));
                } catch (Exception exception) { throw new RuntimeException(exception); }
                return null;
            });
            var view = onFx(() -> {
                SchoolRepository fake = new SchoolRepository(config) {
                    @Override public void initialize() { }
                    @Override public Map<EntityType, List<DataRow>> snapshot() { return sampleData(); }
                };
                User admin = new User(1, "quantri", "Quản trị viên", Role.ADMIN, null);
                SchoolAccessService access = new SchoolAccessService(admin, null, fake) {
                    @Override public Map<EntityType, List<DataRow>> snapshot() { return sampleData(); }
                };
                WorkspaceView workspace = new WorkspaceView(admin, () -> { }, access, null);
                scene(workspace.root(), 1280, 800);
                workspace.initialize();
                return workspace;
            });
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
            while (!onFx(() -> {
                view.root().applyCss(); view.root().layout();
                return view.root().lookup(".stat-card") != null;
            })) {
                if (System.nanoTime() > deadline) fail("Không dựng được tổng quan.");
                Thread.sleep(50);
            }
            onFx(() -> { screenshot(view.root(), "overview.png"); return null; });
            for (EntityType type : EntityType.values()) {
                onFx(() -> {
                    view.root().lookupAll(".nav-button").stream().map(Button.class::cast)
                        .filter(button -> button.getText().endsWith(type.title)).findFirst().orElseThrow().fire();
                    view.root().applyCss(); view.root().layout();
                    TableView<?> table = (TableView<?>) view.root().lookup(".table-view");
                    assertEquals(1, table.getItems().size(), type.title);
                    screenshot(view.root(), type.table + ".png");
                    return null;
                });
            }
            onFx(() -> {
                TextField search = (TextField) view.root().lookup(".text-field");
                search.setText("nguyen an");
                TableView<?> table = (TableView<?>) view.root().lookup(".table-view");
                assertEquals(1, table.getItems().size());
                search.setText("khong ton tai");
                assertEquals(0, table.getItems().size());
                search.clear();
                assertEquals(1, table.getItems().size());
                for (Node node : view.root().lookupAll(".combo-box")) {
                    ComboBox<?> combo = (ComboBox<?>) node;
                    combo.getSelectionModel().selectLast();
                }
                assertEquals(1, table.getItems().size());
                assertTrue(view.root().lookupAll(".label").stream().map(Label.class::cast)
                    .anyMatch(label -> label.getText().contains("Tổng tín chỉ các dòng đang xem: 3")));
                return null;
            });
            var ownView = onFx(() -> {
                User student = new User(2, "sinhvien", "Nguyễn An", Role.USER, 1L);
                Map<String, Object> own = new HashMap<>(sampleData().get(EntityType.PLAN).getFirst().values());
                own.put("ma_mon", "JAVA"); own.put("ten_mon", "Lập trình Java");
                own.remove("sinh_vien_id_label");
                SchoolAccessService access = new SchoolAccessService(student, null, null) {
                    @Override public Map<EntityType, List<DataRow>> snapshot() {
                        return Map.of(EntityType.PLAN, List.of(new DataRow(1, own)));
                    }
                };
                WorkspaceView workspace = new WorkspaceView(student, () -> { }, access, null);
                scene(workspace.root(), 1280, 800); workspace.initialize(); return workspace;
            });
            long userDeadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
            while (onFx(() -> ownView.root().isDisabled())) {
                if (System.nanoTime() > userDeadline) fail("Không dựng được màn hình người dùng.");
                Thread.sleep(50);
            }
            onFx(() -> {
                ownView.root().applyCss(); ownView.root().layout();
                assertEquals(1, ownView.root().lookupAll(".nav-button").size());
                List<String> buttons = ownView.root().lookupAll(".button").stream().map(Button.class::cast).map(Button::getText).toList();
                assertFalse(buttons.contains("Xuất CSV")); assertFalse(buttons.contains("+  Thêm mới"));
                assertTrue(buttons.contains("Đăng xuất"));
                TableView<?> table = (TableView<?>) ownView.root().lookup(".table-view");
                assertEquals(1, table.getItems().size());
                screenshot(ownView.root(), "nguoi-dung.png"); return null;
            });
        } finally { Platform.exit(); }
    }

    private static Map<EntityType, List<DataRow>> sampleData() {
        Map<EntityType, List<DataRow>> data = new EnumMap<>(EntityType.class);
        data.put(EntityType.CLASS, List.of(new DataRow(1, Map.of("ma_lop", "CNTT01", "ten_lop", "Công nghệ thông tin"))));
        data.put(EntityType.STUDENT, List.of(new DataRow(1, Map.of("ma_sinh_vien", "SV001", "ho_ten", "Nguyễn An", "lop_id", 1L, "lop_id_label", "CNTT01 · Công nghệ thông tin"))));
        data.put(EntityType.COURSE, List.of(new DataRow(1, Map.of("ma_mon", "JAVA", "ten_mon", "Lập trình Java", "so_tin_chi", 3))));
        data.put(EntityType.SEMESTER, List.of(new DataRow(1, Map.of("ten_hoc_ky", "Học kỳ 1", "nam_bat_dau", 2026, "nam_ket_thuc", 2027))));
        data.put(EntityType.PLAN, List.of(new DataRow(1, Map.of("sinh_vien_id", 1L, "mon_hoc_id", 1L, "hoc_ky_id", 1L,
            "sinh_vien_id_label", "SV001 · Nguyễn An", "mon_hoc_id_label", "JAVA · Lập trình Java", "hoc_ky_id_label", "Học kỳ 1 · 2026–2027", "so_tin_chi", 3))));
        return data;
    }
    private static void scene(Parent root, int width, int height) {
        Scene scene = new Scene(root, width, height);
        scene.getStylesheets().add(CSS);
        root.resize(width, height); root.applyCss(); root.layout();
    }
    private static void screenshot(Parent root, String name) {
        try {
            root.applyCss(); root.layout();
            WritableImage image = root.snapshot(null, null);
            int width = (int) image.getWidth(), height = (int) image.getHeight();
            int[] pixels = new int[width * height];
            image.getPixelReader().getPixels(0, 0, width, height, javafx.scene.image.PixelFormat.getIntArgbInstance(), pixels, 0, width);
            BufferedImage output = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            output.setRGB(0, 0, width, height, pixels, 0, width);
            Path path = Path.of("target/ui-preview", name);
            Files.createDirectories(path.getParent());
            ImageIO.write(output, "png", path.toFile());
        } catch (Exception exception) { throw new RuntimeException(exception); }
    }
    private static <T> T onFx(Supplier<T> action) throws Exception {
        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> { try { result.complete(action.get()); } catch (Throwable error) { result.completeExceptionally(error); } });
        return result.get(15, TimeUnit.SECONDS);
    }
}
