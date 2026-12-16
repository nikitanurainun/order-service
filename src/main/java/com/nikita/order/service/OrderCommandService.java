package com.nikita.order.service;

import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;

import tools.jackson.databind.ObjectMapper;

import com.nikita.order.event.RabbitMessageEvent;
import com.nikita.order.repository.OrderCommandRepository;
import com.nikita.order.config.RabbitMQConfig;
import com.nikita.order.dto.CreateOrderRequest;
import com.nikita.order.dto.UpdateOrderRequest;
import com.nikita.order.entity.Order;
import com.nikita.order.event.OrderEvent;
import com.nikita.order.vo.Produk;
import com.nikita.order.vo.Pelanggan;
import com.nikita.order.vo.JenisProduk;

@Service
@Slf4j
public class OrderCommandService {

    private final OrderCommandRepository repository;
    private final DiscoveryClient discoveryClient;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;
    public OrderCommandService(
            OrderCommandRepository repository,
            DiscoveryClient discoveryClient,
            RestTemplate restTemplate,
            ObjectMapper objectMapper,
            ApplicationEventPublisher eventPublisher) {
        this.repository = repository;
        this.discoveryClient = discoveryClient;
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
public Order createOrder(
        CreateOrderRequest request,
        String authorizationHeader) {
             log.info("Permintaan membuat order");

    Order order = new Order();

    // Mengambil produk sekaligus menghitung total pesanan.
    Produk produk = applyData(
            order,
            request.produkId(),
            request.pelangganId(),
            request.tanggal(),
            request.jumlah());

    // Mengambil informasi pelanggan dengan token pengguna. (Disini aturan pelanggan)
    Pelanggan pelanggan = fetchPelanggan(
            request.pelangganId(),
            authorizationHeader);

    JenisProduk jenisProduk = fetchJenisProduk(produk);

    order.setRevision(1);
    Order saved = repository.saveAndFlush(order);

    // Menyimpan event untuk layanan query.
    recordEvent(saved, "CREATED", saved.getRevision());

    // Membuat isi email menggunakan template.
    String email = OrderEmailTemplate.render(
            saved,
            produk,
            jenisProduk,
            pelanggan);

    eventPublisher.publishEvent(new RabbitMessageEvent(
            "",
            RabbitMQConfig.EMAIL_QUEUE,
            email));

    return saved;
}

    @Transactional
    public Order updateOrder(Long id, UpdateOrderRequest request) {
        log.info("Permintaan update order dengan id {}", id);
        Order order = requireOrder(id);

        applyData(
                order,
                request.produkId(),
                request.pelangganId(),
                request.tanggal(),
                request.jumlah());

        order.setRevision(order.getRevision() + 1);
        Order saved = repository.saveAndFlush(order);

        recordEvent(saved, "UPDATED", saved.getRevision());

        return saved;
    }

    @Transactional
    public void deleteOrder(Long id) {
        log.info("Permintaan hapus order dengan id {}", id);
        Order order = requireOrder(id);

        recordEvent(order, "DELETED", order.getRevision() + 1);
        repository.delete(order);
    }

    public Long currentPelangganId(String authorizationHeader) {
    var instances = discoveryClient.getInstances("PELANGGAN");
    if (instances.isEmpty()) {
        throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Pelanggan service belum tersedia");
    }

    HttpHeaders headers = new HttpHeaders();
    headers.set(HttpHeaders.AUTHORIZATION, authorizationHeader);

    String url = instances.getFirst().getUri() + "/api/pelanggan/me";
    try {
        var response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                new HttpEntity<Void>(headers),
                com.nikita.order.vo.Pelanggan.class
        );
        var pelanggan = response.getBody();
        if (pelanggan == null || pelanggan.getId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Respons profil pelanggan tidak valid");
        }
        return pelanggan.getId();
    } catch (org.springframework.web.client.HttpClientErrorException.NotFound ex) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Buat profil pelanggan terlebih dahulu");
    }
}
    //Mengambil order berdasarkan id
    private Order requireOrder(Long id) {
        return repository.findById(id) // mengambil dari repository dan mencari id
                 .orElseThrow(() -> {
                log.warn("Order dengan id {} tidak ditemukan", id);

                return new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order tidak ditemukan");
            });
    }

    private Produk applyData(
            Order order,
            Long produkId,
            Long pelangganId,
            LocalDate tanggal,
            Integer jumlah) {

        if (produkId == null || produkId <= 0
                || pelangganId == null || pelangganId <= 0
                || tanggal == null
                || jumlah == null || jumlah <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Produk, pelanggan, tanggal, dan jumlah positif wajib diisi");
        }

        Produk produk = fetchProduk(produkId);

        if (produk.getHarga() == null
                || !Double.isFinite(produk.getHarga())
                || produk.getHarga() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "Harga produk tidak valid");
        }

        BigDecimal total = BigDecimal.valueOf(produk.getHarga())
                .multiply(BigDecimal.valueOf(jumlah));

        order.setProdukId(produkId);
        order.setPelangganId(pelangganId);
        order.setTanggal(tanggal);
        order.setJumlah(jumlah);
        order.setTotal(total);

        return produk;
    }

    private Produk fetchProduk(Long produkId) {
        var instances = discoveryClient.getInstances("PRODUK");

        if (instances.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Produk service belum tersedia di Eureka");
        }

        try {
            Produk produk = restTemplate.getForObject(
                    instances.getFirst().getUri()
                            + "/api/produk/" + produkId,
                    Produk.class);

            if (produk == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Respons produk kosong");
            }

            return produk;

        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Produk tidak ditemukan");
            }

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Produk service gagal merespons", ex);

        } catch (RestClientException ex) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Produk service tidak dapat dihubungi", ex);
        }
    }
    private Pelanggan fetchPelanggan(
        Long pelangganId,
        String authorizationHeader) {

    return fetchDetail(
            "PELANGGAN",
            "/api/pelanggan/" + pelangganId,
            Pelanggan.class,
            "Pelanggan",
            authorizationHeader);
}

    private JenisProduk fetchJenisProduk(Produk produk) {
        if (produk.getJenis() == null || produk.getJenis().isBlank()) {
            return null;
        }

       JenisProduk[] jenis = fetchDetail(
        "PRODUK",
        "/api/produk/jenis",
        JenisProduk[].class,
        "Jenis produk",
        null);

        for (JenisProduk item : jenis) {
            if (item != null && item.getJenis() != null
                    && item.getJenis().equalsIgnoreCase(produk.getJenis().trim())) {
                return item;
            }
        }

        // Produk lama mungkin belum mempunyai entri di tabel jenis_produk.
        return null;
    }

    private <T> T fetchDetail(
        String serviceName,
        String path,
        Class<T> responseType,
        String label,
        String authorizationHeader) {

    var instances = discoveryClient.getInstances(serviceName);
    if (instances.isEmpty()) {
        throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                serviceName + " service belum tersedia di Eureka");
    }

    try {
        HttpHeaders headers = new HttpHeaders();

        if (authorizationHeader != null) {
            headers.set(
                    HttpHeaders.AUTHORIZATION,
                    authorizationHeader);
        }

        T response = restTemplate.exchange(
                instances.getFirst().getUri() + path,
                HttpMethod.GET,
                new HttpEntity<Void>(headers),
                responseType
        ).getBody();

        if (response == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Respons " + label + " kosong");
        }

        return response;

    } catch (RestClientResponseException ex) {
        if (ex.getStatusCode().value() == 404) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    label + " tidak ditemukan");
        }

        throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                serviceName + " service gagal merespons",
                ex);

    } catch (RestClientException ex) {
        throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                serviceName + " service tidak dapat dihubungi",
                ex);
    }
}

    private void recordEvent(
        Order order,
        String eventType,
        long version) {

    OrderEvent event = new OrderEvent(
            UUID.randomUUID().toString(),
            1,
            eventType,
            order.getId(),
            version,
            order.getProdukId(),
            order.getPelangganId(),
            order.getTanggal(),
            order.getJumlah(),
            order.getTotal());

    event.validate();

    String payload = objectMapper.writeValueAsString(event);

    eventPublisher.publishEvent(new RabbitMessageEvent(
            RabbitMQConfig.ORDER_EXCHANGE,
            "order." + eventType.toLowerCase(Locale.ROOT),
            payload));
    }
}