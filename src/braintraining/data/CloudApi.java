package braintraining.data;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Online veritabanıyla (Supabase) konuşan sınıf.
 *
 * Veritabanındaki tablolara doğrudan erişilmez; oyun yalnızca veritabanında yazılmış
 * fonksiyonları çağırır ("register_player", "record_play", "get_leaderboard" …).
 * Her çağrı bir HTTP POST isteğidir: adres {@code /rest/v1/rpc/<fonksiyon>}, gövde
 * parametrelerin JSON hâli, cevap da JSON'dur.
 *
 * Aynı kod hem bilgisayarda hem tarayıcıda çalışır: tarayıcıda CheerpJ bu isteği
 * tarayıcının kendi {@code fetch}'i ile gönderir.
 *
 * Buradaki anahtar "publishable" (herkese açık) anahtardır; uygulamaların içine konması
 * için tasarlanmıştır. Verileri koruyan şey anahtar değil, veritabanındaki
 * fonksiyonların kurallarıdır (bkz. {@code database/schema.sql}).
 */
public final class CloudApi {

    private static final String DEFAULT_URL = "https://avwydppomgryqdclfnob.supabase.co";
    private static final String DEFAULT_KEY = "sb_publishable_d-h1o61zefaV0zYoxQA47g_tTfn8S7O";
    private static final int TIMEOUT_MS = 10_000;

    private final String baseUrl;
    private final String apiKey;

    public CloudApi() {
        this(System.getProperty("braintraining.cloudUrl", DEFAULT_URL),
             System.getProperty("braintraining.cloudKey", DEFAULT_KEY));
    }

    public CloudApi(String baseUrl, String apiKey) {
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
    }

    /**
     * Veritabanındaki bir fonksiyonu çağırır ve cevabı JSON'dan çevrilmiş hâliyle döndürür.
     *
     * @throws CloudException sunucuya ulaşılamazsa ya da fonksiyon hata verirse;
     *                        mesajı kullanıcıya gösterilebilecek Türkçe bir cümledir
     */
    public Object call(String function, Map<String, Object> params) throws CloudException {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(baseUrl + "/rest/v1/rpc/" + function).openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            connection.setDoOutput(true);
            connection.setRequestProperty("apikey", apiKey);
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("Accept", "application/json");

            byte[] body = Json.write(params).getBytes(StandardCharsets.UTF_8);
            try (OutputStream out = connection.getOutputStream()) {
                out.write(body);
            }

            int status = connection.getResponseCode();
            String response = read(status < 400 ? connection.getInputStream() : connection.getErrorStream());
            if (status >= 400) {
                throw new CloudException(errorMessage(response));
            }
            return response.isBlank() ? null : Json.parse(response);
        } catch (IOException e) {
            throw new CloudException("Sunucuya bağlanılamadı. İnternet bağlantını kontrol et.", e);
        } catch (IllegalArgumentException e) {
            throw new CloudException("Sunucudan beklenmeyen bir cevap geldi.", e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /** Hata cevabındaki "message" alanı (veritabanı fonksiyonlarının Türkçe mesajı). */
    private static String errorMessage(String response) {
        try {
            Object json = Json.parse(response);
            if (json instanceof Map<?, ?> map && map.get("message") instanceof String message) {
                return message;
            }
        } catch (IllegalArgumentException ignored) {
            // JSON değilse genel mesaj gösterilir
        }
        return "Sunucuda bir hata oluştu.";
    }

    private static String read(InputStream in) throws IOException {
        if (in == null) {
            return "";
        }
        try (in) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            in.transferTo(bytes);
            return bytes.toString(StandardCharsets.UTF_8);
        }
    }
}
