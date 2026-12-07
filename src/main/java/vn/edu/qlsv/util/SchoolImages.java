package vn.edu.qlsv.util;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

/** Nạp ảnh qua classpath để chạy được cả trong IDE và bản JAR. */
public final class SchoolImages {
    private static final Map<String, Image> CACHE = new HashMap<>();
    private SchoolImages() { }

    public static Image load(String name) {
        return CACHE.computeIfAbsent(name, key -> {
            String path = "/vn/edu/qlsv/images/" + key;
            Image image = new Image(Objects.requireNonNull(SchoolImages.class.getResource(path), "Thiếu ảnh: " + key).toExternalForm());
            if (image.isError()) throw new IllegalStateException("Không đọc được ảnh: " + key, image.getException());
            return image;
        });
    }

    public static ImageView logo(double size) {
        ImageView view = new ImageView(load("logo.jpg"));
        view.setFitWidth(size); view.setFitHeight(size);
        view.setPreserveRatio(true); view.setSmooth(true);
        view.setAccessibleText("Biểu trưng Đại học Điện lực");
        return view;
    }
}
