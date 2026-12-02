package com.quanan.dao;

/** Lỗi truy cập cơ sở dữ liệu (bọc SQLException để UI không phải try/catch từng chỗ). */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
