package com.quanan.model;

/** Món ăn. Giá lưu bằng số nguyên (VNĐ). */
public class Product {
    private int id;
    private String name;
    private long price;
    private String imagePath; // đường dẫn tương đối (images/xxx.png) hoặc null

    public Product() {
    }

    public Product(int id, String name, long price, String imagePath) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.imagePath = imagePath;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public long getPrice() { return price; }
    public void setPrice(long price) { this.price = price; }
    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
}
