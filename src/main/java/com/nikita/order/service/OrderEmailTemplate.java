package com.nikita.order.service;

import java.text.NumberFormat;
import java.util.Locale;

import com.nikita.order.entity.Order;
import com.nikita.order.vo.JenisProduk;
import com.nikita.order.vo.Pelanggan;
import com.nikita.order.vo.Produk;

public final class OrderEmailTemplate {

    private OrderEmailTemplate() {
    }

    public static String render(
            Order order, Produk produk, JenisProduk jenis, Pelanggan pelanggan) {
        return """
                Halo %s,

                Order Anda berhasil dibuat.

                ================================
                DATA ORDER
                ================================
                Order ID      : %s
                Produk ID     : %s
                Pelanggan ID  : %s
                Tanggal       : %s
                Jumlah        : %s
                Total         : %s

                ================================
                DATA PRODUK
                ================================
                ID            : %s
                Nama Produk   : %s
                Harga         : %s
                Deskripsi     : %s

                JENIS PRODUK
                ID            : %s
                Jenis         : %s

                ================================
                DATA PELANGGAN
                ================================
                ID              : %s
                Nama            : %s
                Alamat          : %s
                No HP           : %s
                Email           : %s
                Jenis Kelamin   : %s
                Jenis Pelanggan : %s

                ================================

                Terima kasih.
                """.formatted(
                text(pelanggan.getNama()),
                text(order.getId()),
                text(order.getProdukId()),
                text(order.getPelangganId()),
                text(order.getTanggal()),
                text(order.getJumlah()),
                rupiah(order.getTotal()),
                text(produk.getId()),
                text(produk.getNama()),
                rupiah(produk.getHarga()),
                text(produk.getDeskripsi()),
                text(jenis == null ? null : jenis.getId()),
                text(jenis == null ? produk.getJenis() : jenis.getJenis()),
                text(pelanggan.getId()),
                text(pelanggan.getNama()),
                text(pelanggan.getAlamat()),
                text(pelanggan.getNoHp()),
                text(pelanggan.getEmail()),
                text(pelanggan.getJenisKelamin()),
                text(pelanggan.getJenisPelanggan()));
    }

    private static String rupiah(Number value) {
        if (value == null) {
            return "-";
        }
        NumberFormat format = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"));
        format.setMinimumFractionDigits(0);
        format.setMaximumFractionDigits(2);
        return "Rp" + format.format(value);
    }

    private static String text(Object value) {
        return value == null || value.toString().isBlank() ? "-" : value.toString();
    }
}
