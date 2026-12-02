package com.quanan.model;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Giỏ hàng hiện tại ở Trang Bán hàng. Thay đổi sẽ báo cho các listener để UI cập nhật realtime. */
public class Cart {
    private final Map<Integer, OrderItem> items = new LinkedHashMap<>();
    private final List<Runnable> listeners = new ArrayList<>();

    public void addListener(Runnable listener) {
        listeners.add(listener);
    }

    private void fire() {
        for (Runnable r : listeners) {
            r.run();
        }
    }

    /** Thêm 1 phần của món vào giỏ. */
    public void add(Product p) {
        OrderItem it = items.get(p.getId());
        if (it == null) {
            it = new OrderItem();
            it.setProductId(p.getId());
            it.setProductName(p.getName());
            it.setUnitPrice(p.getPrice());
            it.setQuantity(0);
            items.put(p.getId(), it);
        }
        it.setQuantity(it.getQuantity() + 1);
        it.recalc();
        fire();
    }

    /** Giảm 1 phần; về 0 thì bỏ khỏi giỏ. */
    public void decrease(Product p) {
        OrderItem it = items.get(p.getId());
        if (it == null) {
            return;
        }
        if (it.getQuantity() <= 1) {
            items.remove(p.getId());
        } else {
            it.setQuantity(it.getQuantity() - 1);
            it.recalc();
        }
        fire();
    }

    public int quantityOf(int productId) {
        OrderItem it = items.get(productId);
        return it == null ? 0 : it.getQuantity();
    }

    public List<OrderItem> getItems() {
        return new ArrayList<>(items.values());
    }

    public long total() {
        long sum = 0;
        for (OrderItem it : items.values()) {
            sum += it.getSubtotal();
        }
        return sum;
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public void clear() {
        items.clear();
        fire();
    }

    /**
     * Đồng bộ với danh sách món mới từ DB: bỏ món đã bị xóa, cập nhật tên/giá.
     * Không gọi listener (nơi gọi tự làm mới giao diện).
     */
    public void sync(List<Product> products) {
        Map<Integer, Product> byId = products.stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        Iterator<Map.Entry<Integer, OrderItem>> iter = items.entrySet().iterator();
        while (iter.hasNext()) {
            Map.Entry<Integer, OrderItem> e = iter.next();
            Product p = byId.get(e.getKey());
            if (p == null) {
                iter.remove();
            } else {
                OrderItem it = e.getValue();
                it.setProductName(p.getName());
                it.setUnitPrice(p.getPrice());
                it.recalc();
            }
        }
    }
}
