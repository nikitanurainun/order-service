package com.nikita.order.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "orders")
public class Order {
     @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long produkId;

    private Long pelangganId;

    private LocalDate tanggal;

    private Integer jumlah;

    private BigDecimal total;
    @JsonIgnore
    private long revision;

    @JsonIgnore
    @Version
    private Long lockVersion;

    public Order() {
    }

    public Order(
            Long produkId,
            Long pelangganId,
            LocalDate tanggal,
            Integer jumlah,
            BigDecimal total) {

        this.produkId = produkId;
        this.pelangganId = pelangganId;
        this.tanggal = tanggal;
        this.jumlah = jumlah;
        this.total = total;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProdukId() {
        return produkId;
    }

    public void setProdukId(Long produkId) {
        this.produkId = produkId;
    }

    public Long getPelangganId() {
        return pelangganId;
    }

    public void setPelangganId(Long pelangganId) {
        this.pelangganId = pelangganId;
    }

    public LocalDate getTanggal() {
        return tanggal;
    }

    public void setTanggal(LocalDate tanggal) {
        this.tanggal = tanggal;
    }

    public Integer getJumlah() {
        return jumlah;
    }

    public void setJumlah(Integer jumlah) {
        this.jumlah = jumlah;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public long getRevision() {
    return revision;
    }

    public void setRevision(long revision) {
    this.revision = revision;
    }


}
