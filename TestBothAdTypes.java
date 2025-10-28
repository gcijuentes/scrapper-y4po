import com.y4po.service.YapoScrapperService;
import com.y4po.model.YapoResult;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

/**
 * Prueba para ambos tipos de anuncios: PRO y Normal
 */
public class TestBothAdTypes {
    
    public static void main(String[] args) {
        System.out.println("🚀 Probando extracción de imágenes para ambos tipos de anuncios...");
        System.out.println("=".repeat(80));
        
        try {
            YapoScrapperService service = new YapoScrapperService();
            
            // HTML de anuncio PRO (con carrusel)
            String proAdHtml = """
                <div class="d3-ad-tile d3-ad-tile--pro">
                    <div class="d3-photos-carousel__items swiper-wrapper">
                        <div class="d3-photos-carousel__item swiper-slide">
                            <img class="d3-photos-carousel__photo swiper-lazy" data-src="https://photos.encuentra24.com/t_or_fh_m/f_auto/v1/cl/30/27/46/97/30274697_08afdc" src="data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7">
                        </div>
                        <div class="d3-photos-carousel__item swiper-slide">
                            <img class="d3-photos-carousel__photo swiper-lazy" data-src="https://photos.encuentra24.com/t_or_fh_m/f_auto/v1/cl/30/27/46/97/30274697_657efc" src="data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7">
                        </div>
                        <div class="d3-photos-carousel__item swiper-slide">
                            <img class="d3-photos-carousel__photo swiper-lazy" data-src="https://photos.encuentra24.com/t_or_fh_m/f_auto/v1/cl/30/27/46/97/30274697_5ba4cd" src="data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7">
                        </div>
                    </div>
                </div>
                """;
            
            // HTML de anuncio normal (imagen única)
            String normalAdHtml = """
                <div class="d3-ad-tile d3-ad-tile--fullwidth d3-ad-tile--bordered d3-ad-tile--feat d3-ad-tile--feat-silver">
                    <div class="d3-ad-tile__cover">
                        <img class="d3-ad-tile__photo lazy lazy-loaded" 
                             data-original="https://photos.encuentra24.com/t_or_fh_m/f_auto/v1/cl/31/29/42/68/31294268_28d48d" 
                             src="https://photos.encuentra24.com/t_or_fh_m/f_auto/v1/cl/31/29/42/68/31294268_28d48d" 
                             alt="Vendo BMW 320i">
                    </div>
                </div>
                """;
            
            // Probar anuncio PRO
            System.out.println("\n📋 PROBANDO ANUNCIO PRO (carrusel):");
            System.out.println("-".repeat(50));
            Element proElement = new Element("div");
            proElement.html(proAdHtml);
            YapoResult proResult = service.extractAutoUsadoData(proElement);
            
            if (proResult != null) {
                System.out.println("✅ Anuncio PRO procesado:");
                System.out.println("   Imágenes extraídas: " + proResult.getImageUrls().size());
                for (int i = 0; i < proResult.getImageUrls().size(); i++) {
                    System.out.println("   " + (i + 1) + ". " + proResult.getImageUrls().get(i));
                }
            } else {
                System.out.println("❌ No se pudo procesar el anuncio PRO");
            }
            
            // Probar anuncio normal
            System.out.println("\n📋 PROBANDO ANUNCIO NORMAL (imagen única):");
            System.out.println("-".repeat(50));
            Element normalElement = new Element("div");
            normalElement.html(normalAdHtml);
            YapoResult normalResult = service.extractAutoUsadoData(normalElement);
            
            if (normalResult != null) {
                System.out.println("✅ Anuncio normal procesado:");
                System.out.println("   Imágenes extraídas: " + normalResult.getImageUrls().size());
                for (int i = 0; i < normalResult.getImageUrls().size(); i++) {
                    System.out.println("   " + (i + 1) + ". " + normalResult.getImageUrls().get(i));
                }
            } else {
                System.out.println("❌ No se pudo procesar el anuncio normal");
            }
            
            // Resumen
            System.out.println("\n📊 RESUMEN:");
            System.out.println("=".repeat(80));
            System.out.println("Anuncio PRO: " + (proResult != null ? proResult.getImageUrls().size() : 0) + " imágenes");
            System.out.println("Anuncio Normal: " + (normalResult != null ? normalResult.getImageUrls().size() : 0) + " imágenes");
            
            if (proResult != null && proResult.getImageUrls().size() >= 3) {
                System.out.println("✅ ÉXITO: Anuncio PRO extrajo múltiples imágenes");
            } else {
                System.out.println("⚠️ ADVERTENCIA: Anuncio PRO no extrajo suficientes imágenes");
            }
            
            if (normalResult != null && normalResult.getImageUrls().size() == 1) {
                System.out.println("✅ ÉXITO: Anuncio normal extrajo imagen única");
            } else {
                System.out.println("⚠️ ADVERTENCIA: Anuncio normal no extrajo imagen correctamente");
            }
            
        } catch (Exception e) {
            System.err.println("\n❌ ERROR durante la prueba: " + e.getMessage());
            e.printStackTrace();
        }
        
        System.out.println("\n🏁 Prueba completada.");
    }
}
