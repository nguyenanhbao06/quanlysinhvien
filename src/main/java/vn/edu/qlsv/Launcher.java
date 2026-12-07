package vn.edu.qlsv;

import javafx.application.Application;

/**
 * Điểm chạy cho Maven và VS Code.
 * Lớp main không kế thừa Application để chạy được với JavaFX trên classpath.
 */
public final class Launcher {
    private Launcher() { }

    public static void main(String[] args) {
        Application.launch(App.class, args);
    }
}
