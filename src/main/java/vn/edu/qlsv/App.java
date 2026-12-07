package vn.edu.qlsv;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import vn.edu.qlsv.config.DatabaseConfig;
import vn.edu.qlsv.controller.AuthController;
import vn.edu.qlsv.controller.WorkspaceView;
import vn.edu.qlsv.model.User;
import vn.edu.qlsv.util.SchoolImages;

/** Điểm khởi chạy ứng dụng desktop. */
public class App extends Application {
    private Stage stage;

    @Override
    public void start(Stage stage) throws Exception {
        this.stage = stage;
        java.util.Locale.setDefault(java.util.Locale.forLanguageTag("vi-VN"));
        stage.getIcons().add(SchoolImages.load("logo.jpg"));
        showLogin();
        stage.show();
    }

    private void showLogin() {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("/vn/edu/qlsv/auth.fxml"));
            Scene scene = new Scene(loader.load(), 1060, 780);
            scene.getStylesheets().add(App.class.getResource("/vn/edu/qlsv/css/app.css").toExternalForm());
            AuthController controller = loader.getController();
            controller.setOnAuthenticated(this::showWorkspace);
            stage.setMinWidth(1000);
            stage.setMinHeight(760);
            stage.setScene(scene);
            stage.setTitle("Quản lý sinh viên · Đăng nhập");
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("Không tải được giao diện đăng nhập.", exception);
        }
    }

    private void showWorkspace(DatabaseConfig config, User user) {
        WorkspaceView workspace = new WorkspaceView(config, user, this::showLogin);
        Scene scene = new Scene(workspace.root(), 1280, 800);
        scene.getStylesheets().add(App.class.getResource("/vn/edu/qlsv/css/app.css").toExternalForm());
        stage.setScene(scene);
        stage.setMinWidth(1100);
        stage.setMinHeight(720);
        stage.setTitle("Quản lý sinh viên và môn học theo học kỳ");
        workspace.initialize();
    }

}
