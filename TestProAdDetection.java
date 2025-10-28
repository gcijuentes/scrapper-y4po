import com.y4po.service.YapoScrapperService;
import com.y4po.model.YapoResult;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

/**
 * Prueba específica para detectar anuncios PRO correctamente
 */
public class TestProAdDetection {
    
    public static void main(String[] args) {
        System.out.println("🚀 Probando detección de anuncios PRO...");
        System.out.println("=".repeat(80));
        
        try {
            YapoScrapperService service = new YapoScrapperService();
            
            // HTML de anuncio PRO (con carrusel) - basado en el HTML que me mostraste
            String proAdHtml = """
                <div class="d3-ad-tile d3-ad-tile--fullwidth d3-ad-tile--bordered d3-ad-tile--feat d3-ad-tile--feat-silver">
                    <div class="d3-photos-carousel__items swiper-wrapper">
                        <div class="d3-photos-carousel__item swiper-slide">
                            <img class="d3-photos-carousel__photo swiper-lazy" 
                                 data-src="https://photos.encuentra24.com/t_or_fh_m/f_auto/v1/cl/30/27/46/97/30274697_08afdc" 
                                 src="data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7">
                        </div>
                        <div class="d3-photos-carousel__item swiper-slide">
                            <img class="d3-photos-carousel__photo swiper-lazy" 
                                 data-src="https://photos.encuentra24.com/t_or_fh_m/f_auto/v1/cl/30/27/46/97/30274697_657efc" 
                                 src="data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7">
                        </div>
                        <div class="d3-photos-carousel__item swiper-slide">
                            <img class="d3-photos-carousel__photo swiper-lazy" 
                                 data-src="https://photos.encuentra24.com/t_or_fh_m/f_auto/v1/cl/30/27/46/97/30274697_5ba4cd" 
                                 src="data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7">
                        </div>
                        <div class="d3-photos-carousel__item swiper-slide">
                            <img class="d3-photos-carousel__photo swiper-lazy" 
                                 data-src="https://photos.encuentra24.com/t_or_fh_m/f_auto/v1/cl/30/27/46/97/30274697_e509a4" 
                                 src="data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7">
                        </div>
                        <div class="d3-photos-carousel__item swiper-slide">
                            <img class="d3-photos-carousel__photo swiper-lazy" 
                                 data-src="https://photos.encuentra24.com/t_or_fh_m/f_auto/v1/cl/30/27/46/97/30274697_c7ce63" 
                                 src="data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7">
                        </div>
                    </div>
                </div>
                """;
            
            // Probar anuncio PRO
            System.out.println("\n📋 PROBANDO ANUNCIO PRO (debería detectar 5 imágenes):");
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
                
                if (proResult.getImageUrls().size() >= 5) {
                    System.out.println("🎉 ÉXITO: Se extrajeron todas las imágenes del carrusel");
                } else {
                    System.out.println("⚠️ PROBLEMA: Solo se extrajeron " + proResult.getImageUrls().size() + " de 5 imágenes esperadas");
                }
            } else {
                System.out.println("❌ No se pudo procesar el anuncio PRO");
            }
            
        } catch (Exception e) {
            System.err.println("\n❌ ERROR durante la prueba: " + e.getMessage());
            e.printStackTrace();
        }
        
        System.out.println("\n🏁 Prueba completada.");
    }
}
