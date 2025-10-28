import com.y4po.service.YapoScrapperService;
import com.y4po.model.YapoResult;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

/**
 * Prueba específica para la extracción de imágenes del carrusel Swiper
 */
public class TestImageExtraction {
    
    public static void main(String[] args) {
        System.out.println("🚀 Probando extracción de imágenes del carrusel Swiper...");
        System.out.println("=".repeat(80));
        
        try {
            YapoScrapperService service = new YapoScrapperService();
            
            // HTML de prueba con el carrusel que me mostraste
            String testHtml = """
                <div class="d3-photos-carousel__items swiper-wrapper">
                    <div class="d3-photos-carousel__item swiper-slide">
                        <img class="d3-photos-carousel__photo swiper-lazy" data-src="https://photos.encuentra24.com/t_or_fh_m/f_auto/v1/cl/30/27/46/97/30274697_08afdc" src="data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7" onerror="this.src='https://storage.googleapis.com/e24static/images/no-image.jpg'">
                        <div class="d3-photos-carousel__swiper-lazy-preloader"></div>
                    </div>
                    <div class="d3-photos-carousel__item swiper-slide">
                        <img class="d3-photos-carousel__photo swiper-lazy" data-src="https://photos.encuentra24.com/t_or_fh_m/f_auto/v1/cl/30/27/46/97/30274697_657efc" src="data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7" onerror="this.src='https://storage.googleapis.com/e24static/images/no-image.jpg'">
                        <div class="d3-photos-carousel__swiper-lazy-preloader"></div>
                    </div>
                    <div class="d3-photos-carousel__item swiper-slide">
                        <img class="d3-photos-carousel__photo swiper-lazy" data-src="https://photos.encuentra24.com/t_or_fh_m/f_auto/v1/cl/30/27/46/97/30274697_5ba4cd" src="data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7" onerror="this.src='https://storage.googleapis.com/e24static/images/no-image.jpg'">
                        <div class="d3-photos-carousel__swiper-lazy-preloader"></div>
                    </div>
                    <div class="d3-photos-carousel__item swiper-slide">
                        <img class="d3-photos-carousel__photo swiper-lazy" data-src="https://photos.encuentra24.com/t_or_fh_m/f_auto/v1/cl/30/27/46/97/30274697_e509a4" src="data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7" onerror="this.src='https://storage.googleapis.com/e24static/images/no-image.jpg'">
                        <div class="d3-photos-carousel__swiper-lazy-preloader"></div>
                    </div>
                    <div class="d3-photos-carousel__item swiper-slide">
                        <img class="d3-photos-carousel__photo swiper-lazy" data-src="https://photos.encuentra24.com/t_or_fh_m/f_auto/v1/cl/30/27/46/97/30274697_c7ce63" src="data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7" onerror="this.src='https://storage.googleapis.com/e24static/images/no-image.jpg'">
                        <div class="d3-photos-carousel__swiper-lazy-preloader"></div>
                    </div>
                </div>
                """;
            
            // Crear un elemento de prueba
            Element testElement = new Element("div");
            testElement.html(testHtml);
            
            System.out.println("📋 HTML de prueba creado con " + testElement.select("img").size() + " imágenes");
            
            // Probar extracción de datos
            YapoResult result = service.extractAutoUsadoData(testElement);
            
            if (result != null) {
                System.out.println("\n✅ RESULTADO DE LA PRUEBA:");
                System.out.println("=".repeat(80));
                System.out.println("Imágenes extraídas: " + result.getImageUrls().size());
                
                if (!result.getImageUrls().isEmpty()) {
                    System.out.println("\n📸 URLs de imágenes extraídas:");
                    for (int i = 0; i < result.getImageUrls().size(); i++) {
                        System.out.println("   " + (i + 1) + ". " + result.getImageUrls().get(i));
                    }
                    
                    if (result.getImageUrls().size() >= 5) {
                        System.out.println("\n🎉 ÉXITO: Se extrajeron todas las imágenes esperadas!");
                    } else {
                        System.out.println("\n⚠️ ADVERTENCIA: Solo se extrajeron " + result.getImageUrls().size() + " de 5 imágenes esperadas");
                    }
                } else {
                    System.out.println("\n❌ ERROR: No se extrajeron imágenes");
                }
            } else {
                System.out.println("\n❌ ERROR: No se pudo extraer datos del elemento de prueba");
            }
            
        } catch (Exception e) {
            System.err.println("\n❌ ERROR durante la prueba: " + e.getMessage());
            e.printStackTrace();
        }
        
        System.out.println("\n🏁 Prueba completada.");
    }
}