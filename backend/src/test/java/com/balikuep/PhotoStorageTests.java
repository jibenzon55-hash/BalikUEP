package com.balikuep;

import com.balikuep.common.ApiException;
import com.balikuep.config.AppProperties;
import com.balikuep.photo.Photo;
import com.balikuep.photo.PhotoStorage;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Uses a small local server in place of Cloudinary. */
class PhotoStorageTests {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0};

    private final List<String> requests = new ArrayList<>();
    private HttpServer server;
    private int replyStatus = 200;
    private String reply = """
            {"secure_url": "https://photos.test/1.png", "public_id": "balikuep/1"}""";

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.ISO_8859_1);
            requests.add(exchange.getRequestURI() + "\n" + body);
            byte[] answer = reply.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(replyStatus, answer.length);
            exchange.getResponseBody().write(answer);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void uploadsThePhotoAndReturnsItsAddress() {
        Photo photo = storage().upload(file(PNG));
        assertThat(photo).isEqualTo(new Photo("https://photos.test/1.png", "balikuep/1"));
        assertThat(requests).singleElement().asString()
                .startsWith("/v1_1/demo/image/upload")
                .contains("c_limit,h_1600,w_1600", "signature")
                .doesNotContain("my-secret");
    }

    @Test
    void acceptsOnlyJpgPngAndWebp() {
        byte[] jpg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
        byte[] webp = "RIFF1234WEBPVP8 ".getBytes(StandardCharsets.US_ASCII);
        storage().upload(file(jpg));
        storage().upload(file(webp));
        assertThat(requests).hasSize(2);

        for (String other : List.of("GIF89a", "<svg></svg>", "RIFF1234WAVE", "", "%PDF-1.7")) {
            assertProblem(storage(), other.getBytes(StandardCharsets.US_ASCII), 400);
        }
        assertThat(requests).hasSize(2);
    }

    @Test
    void aBrokenPhotoIsTheUsersProblem() {
        replyStatus = 400;
        reply = """
                {"error": {"message": "Invalid image file"}}""";
        assertProblem(storage(), PNG, 400);
    }

    @Test
    void aWrongKeyOrNoConnectionMeansPhotosAreUnavailable() {
        replyStatus = 401;
        reply = """
                {"error": {"message": "Invalid Signature"}}""";
        assertProblem(storage(), PNG, 503);
        replyStatus = 502;
        reply = "<html>Bad gateway</html>";
        assertProblem(storage(), PNG, 503);
        PhotoStorage offline = storage();
        server.stop(0);
        assertProblem(offline, PNG, 503);
    }

    @Test
    void withoutAValidAddressPhotosAreOff() {
        for (String url : new String[] {null, "", "my-key", "cloudinary://<your_api_key>:<your_api_secret>@demo"}) {
            PhotoStorage off = new PhotoStorage(new AppProperties(null, null, url, null));
            assertProblem(off, PNG, 503);
            off.delete("balikuep/1");
        }
    }

    @Test
    void aFailedDeleteIsIgnored() {
        storage().delete("balikuep/1");
        assertThat(requests.getFirst()).startsWith("/v1_1/demo/image/destroy").contains("balikuep/1");
        replyStatus = 500;
        reply = "{}";
        storage().delete("balikuep/1");
        storage().delete(null);
        assertThat(requests).hasSize(2);
    }

    private PhotoStorage storage() {
        String url = "cloudinary://my-key:my-secret@demo?upload_prefix=http://localhost:" + server.getAddress().getPort();
        return new PhotoStorage(new AppProperties(null, null, url, null));
    }

    private static MockMultipartFile file(byte[] content) {
        return new MockMultipartFile("photo", "photo.png", "image/png", content);
    }

    private static void assertProblem(PhotoStorage storage, byte[] content, int status) {
        assertThatThrownBy(() -> storage.upload(file(content)))
                .isInstanceOfSatisfying(ApiException.class,
                        problem -> assertThat(problem.getStatus().value()).isEqualTo(status));
    }
}
