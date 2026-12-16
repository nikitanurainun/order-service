package com.nikita.order.vo;



public class Produk {
    private Long id;
    private String nama;
    private String deskripsi;
    private Double harga;
    private String jenis;

    public Produk() {
    }

    public Produk(String nama, String deskripsi, Double harga, String jenis) {
        this.nama = nama;
        this.deskripsi = deskripsi;
        this.harga = harga;
        this.jenis = jenis;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNama() {
        return nama;
    }

    public void setNama(String nama) {
        this.nama = nama;
    }

    public String getDeskripsi() {
        return deskripsi;
    }

    public void setDeskripsi(String deskripsi) {
        this.deskripsi = deskripsi;
    }

    public Double getHarga() {
        return harga;
    }

    public void setHarga(Double harga) {
        this.harga = harga;
    }

    public String getJenis() {
        return jenis;
    }

    public void setJenis(String jenis) {
        this.jenis = jenis;
    }
}
