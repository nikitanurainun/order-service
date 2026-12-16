package com.nikita.order.controller;

import java.util.List;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.nikita.order.dto.CreateOrderRequest;
import com.nikita.order.dto.UpdateOrderRequest;
import com.nikita.order.entity.Order;
import com.nikita.order.repository.OrderCommandRepository;
import com.nikita.order.service.OrderCommandService;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/order")
public class OrderCommandController {

    private final OrderCommandService service;
    private final OrderCommandRepository repository;

    public OrderCommandController(
            OrderCommandService service,
            OrderCommandRepository repository
    ) {
        this.service = service;
        this.repository = repository;
    }

    @PostMapping
    public ResponseEntity<Order> create(
            @RequestBody CreateOrderRequest request,
            @AuthenticationPrincipal Jwt jwt,
            HttpServletRequest httpRequest
    ) {
        Long pelangganId = request.pelangganId();
        if (!isAdmin(jwt)) {
            Long ownId = service.currentPelangganId(
                    httpRequest.getHeader(HttpHeaders.AUTHORIZATION));
            if (pelangganId != null && !pelangganId.equals(ownId)) {
                throw forbidden();
            }
            pelangganId = ownId; // memastikan bahwa pelangganId yang digunakan untuk pembuatan order adalah milik pengguna yang melakukan permintaan.
        }

        CreateOrderRequest safeRequest = new CreateOrderRequest(
                request.produkId(), pelangganId,
                request.tanggal(), request.jumlah());
        return ResponseEntity.status(HttpStatus.CREATED)
        .body(service.createOrder(
                safeRequest,
                httpRequest.getHeader(HttpHeaders.AUTHORIZATION)));
    }

    @PutMapping("/{id}")
    public Order update(
            @PathVariable Long id,
            @RequestBody UpdateOrderRequest request,
            @AuthenticationPrincipal Jwt jwt,
            HttpServletRequest httpRequest
    ) {
        Order existing = cariOrder(id);
        Long pelangganId = request.pelangganId();
        if (!isAdmin(jwt)) { /// Memeriksa apakah pengguna yang melakukan permintaan adalah admin. Jika bukan admin, maka hanya diperbolehkan mengelola order miliknya sendiri.
            Long ownId = service.currentPelangganId(
                    httpRequest.getHeader(HttpHeaders.AUTHORIZATION));
            if (!ownId.equals(existing.getPelangganId())) { // memeriksa hak akses pengguna terhadap order yang dimaksud. Jika pengguna bukan admin dan bukan pemilik order, maka akan dilemparkan pengecualian forbidden.
                throw forbidden();
            }
            if (pelangganId != null && !pelangganId.equals(ownId)) {
                throw forbidden();
            }
            pelangganId = ownId; // memastikan bahwa pelangganId yang digunakan untuk pembaruan adalah milik pengguna yang melakukan permintaan.
        }

        UpdateOrderRequest safeRequest = new UpdateOrderRequest(
                request.produkId(), pelangganId,
                request.tanggal(), request.jumlah());
        return service.updateOrder(id, safeRequest);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt,
            HttpServletRequest httpRequest
    ) {
        Order existing = cariOrder(id);
        if (!isAdmin(jwt)) {// Memeriksa apakah pengguna yang melakukan permintaan adalah admin. Jika bukan admin, maka hanya diperbolehkan mengelola order miliknya sendiri.
            Long ownId = service.currentPelangganId(
                    httpRequest.getHeader(HttpHeaders.AUTHORIZATION));
            if (!ownId.equals(existing.getPelangganId())) {
                throw forbidden();
            }
        }
        service.deleteOrder(id);
        return ResponseEntity.noContent().build();
    }

    private Order cariOrder(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order tidak ditemukan"));
    }

    private boolean isAdmin(Jwt jwt) { //menyatakan pengguna adalah ADMIN dengan memeriksa token JWT untuk klaim "roles" yang berisi
        List<String> roles = jwt.getClaimAsStringList("roles");
        return roles != null && roles.contains("ADMIN");
    }

    private ResponseStatusException forbidden() { // Membuat pengecualian ResponseStatusException dengan status FORBIDDEN dan pesan yang sesuai ketika pengguna mencoba mengelola order yang bukan miliknya.
        return new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Anda hanya boleh mengelola order sendiri");
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<String> handleConflict() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body("Order berubah bersamaan. Baca ulang sebelum mencoba lagi.");
    }
}