CREATE TABLE IF NOT EXISTS order_summary (
    id BIGINT PRIMARY KEY,
    produk_id BIGINT NOT NULL,
    pelanggan_id BIGINT NOT NULL,
    tanggal DATE NOT NULL,
    jumlah INTEGER NOT NULL,
    total DECIMAL(38, 2) NOT NULL
);