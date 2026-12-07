package vn.edu.qlsv.util;

import javafx.geometry.Rectangle2D;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.shape.Rectangle;

/** Khung ảnh bo góc, cắt theo tâm và giữ đúng tỷ lệ khi thay đổi kích thước. */
public final class CampusPhoto extends Region {
    private final ImageView view = new ImageView();
    private final Rectangle clip = new Rectangle();
    private String imageName;

    public CampusPhoto() {
        setMinWidth(0);
        setPrefSize(360, 210);
        view.setSmooth(true);
        clip.setArcWidth(22); clip.setArcHeight(22);
        setClip(clip);
        getChildren().add(view);
    }

    public String getImageName() { return imageName; }
    public void setImageName(String name) {
        imageName = name;
        view.setImage(SchoolImages.load(name));
        requestLayout();
    }

    @Override protected void layoutChildren() {
        double width = getWidth(), height = getHeight();
        Image image = view.getImage();
        if (image == null || width <= 0 || height <= 0) return;
        double scale = Math.max(width / image.getWidth(), height / image.getHeight());
        double sourceWidth = width / scale, sourceHeight = height / scale;
        view.setViewport(new Rectangle2D((image.getWidth() - sourceWidth) / 2,
            (image.getHeight() - sourceHeight) / 2, sourceWidth, sourceHeight));
        view.setFitWidth(width); view.setFitHeight(height);
        clip.setWidth(width); clip.setHeight(height);
    }
}
