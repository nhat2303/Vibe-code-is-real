package com.quanan.util;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/** Các đường dẫn của ứng dụng (DB, thư mục ảnh) - nằm cạnh nơi chạy ứng dụng. */
public final class AppPaths {
    private static final File BASE = new File(System.getProperty("user.dir"));

    private AppPaths() {
    }

    public static File baseDir() {
        return BASE;
    }

    public static File dataDir() {
        File d = new File(BASE, "data");
        d.mkdirs();
        return d;
    }

    public static File imagesDir() {
        File d = new File(BASE, "images");
        d.mkdirs();
        return d;
    }

    /** Đổi đường dẫn lưu trong DB (tương đối hoặc tuyệt đối) thành File. Trả về null nếu rỗng. */
    public static File resolve(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        File f = new File(path);
        return f.isAbsolute() ? f : new File(BASE, path);
    }

    /** Copy ảnh vào thư mục images/ của ứng dụng, trả về đường dẫn tương đối để lưu DB. */
    public static String copyImage(File src, String prefix) throws IOException {
        String name = src.getName();
        int dot = name.lastIndexOf('.');
        String ext = dot >= 0 ? name.substring(dot).toLowerCase() : ".png";
        String newName = prefix + "_" + System.currentTimeMillis() + ext;
        Files.copy(src.toPath(), new File(imagesDir(), newName).toPath(), StandardCopyOption.REPLACE_EXISTING);
        return "images/" + newName;
    }
}
