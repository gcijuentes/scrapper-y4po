import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class TestYapoRequest {
    
    public static void main(String[] args) {
        String url = "https://www.yapo.cl/autos-usados?q=f_make.BMW";
        
        try {
            // Crear cliente HTTP con configuración realista
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(15))
                    .build();
            
            // Crear request con headers realistas
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8")
                    .header("Accept-Language", "es-ES,es;q=0.8,en-US;q=0.5,en;q=0.3")
                    .header("Accept-Encoding", "gzip, deflate, br")
                    .header("DNT", "1")
                    .header("Connection", "keep-alive")
                    .header("Upgrade-Insecure-Requests", "1")
                    .GET()
                    .build();
            
            System.out.println("Haciendo petición a: " + url);
            System.out.println("Headers enviados:");
            request.headers().map().forEach((k, v) -> System.out.println(k + ": " + v));
            System.out.println();
            
            // Ejecutar la petición
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            
            System.out.println("Status Code: " + response.statusCode());
            System.out.println("Response Headers:");
            response.headers().map().forEach((k, v) -> System.out.println(k + ": " + v));
            System.out.println();
            
            // Mostrar las primeras 2000 caracteres del HTML
            String html = response.body();
            System.out.println("Primeros 2000 caracteres del HTML:");
            System.out.println("=".repeat(80));
            System.out.println(html.substring(0, Math.min(2000, html.length())));
            System.out.println("=".repeat(80));
            
            // Buscar patrones específicos
            System.out.println("\nAnálisis del HTML:");
            System.out.println("¿Contiene 'BMW'?: " + html.contains("BMW"));
            System.out.println("¿Contiene 'precio'?: " + html.contains("precio"));
            System.out.println("¿Contiene 'div.thumb'?: " + html.contains("div.thumb"));
            System.out.println("¿Contiene 'class=\"thumb\"'?: " + html.contains("class=\"thumb\""));
            System.out.println("¿Contiene 'class=\"price\"'?: " + html.contains("class=\"price\""));
            System.out.println("¿Contiene 'class=\"title\"'?: " + html.contains("class=\"title\""));
            
            // Buscar patrones de protección anti-bot
            System.out.println("\nBúsqueda de protección anti-bot:");
            System.out.println("¿Contiene 'captcha'?: " + html.contains("captcha"));
            System.out.println("¿Contiene 'cloudflare'?: " + html.contains("cloudflare"));
            System.out.println("¿Contiene 'blocked'?: " + html.contains("blocked"));
            System.out.println("¿Contiene 'access denied'?: " + html.contains("access denied"));
            System.out.println("¿Contiene 'forbidden'?: " + html.contains("forbidden"));
            System.out.println("¿Contiene 'rate limit'?: " + html.contains("rate limit"));
            
            // Buscar estructura de anuncios
            System.out.println("\nEstructura de anuncios:");
            if (html.contains("div.thumb")) {
                System.out.println("✓ Encontrado 'div.thumb'");
            } else {
                System.out.println("✗ NO encontrado 'div.thumb'");
            }
            
            if (html.contains("class=\"thumb\"")) {
                System.out.println("✓ Encontrado 'class=\"thumb\"'");
            } else {
                System.out.println("✗ NO encontrado 'class=\"thumb\"'");
            }
            
            // Buscar otras posibles estructuras
            String[] possibleSelectors = {
                "article", "div.listing", "div.item", "div.product", 
                "div.announcement", "div.ad", "div.card"
            };
            
            System.out.println("\nBuscando otros selectores posibles:");
            for (String selector : possibleSelectors) {
                if (html.contains(selector)) {
                    System.out.println("✓ Encontrado: " + selector);
                }
            }
            
        } catch (IOException | InterruptedException e) {
            System.err.println("Error en la petición: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
