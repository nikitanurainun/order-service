package com.nikita.order.vo;

public class JenisProduk {
    private Long id;

    private String jenis;

    public JenisProduk() {
    }

    public JenisProduk(String jenis) {
        this.jenis = jenis;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getJenis() {
        return jenis;
    }

    public void setJenis(String jenis) {
        this.jenis = jenis;
    }

}
