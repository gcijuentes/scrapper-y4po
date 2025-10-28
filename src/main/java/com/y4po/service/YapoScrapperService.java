package com.y4po.service;

import com.y4po.model.YapoResult;

import lombok.extern.slf4j.Slf4j;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class YapoScrapperService {

    private static final String YAPO_BASE_URL = "https://www.yapo.cl";
    private static final String YAPO_AUTOS_USADOS_BASE = "https://www.yapo.cl/autos-usados";

    public List<YapoResult> scrapeAutosUsadosFirst2Pages() throws IOException {
        List<YapoResult> allResults = new ArrayList<>();
        
        try {
            // Scraping de la primera página
            List<YapoResult> page1Results = scrapePage(YAPO_AUTOS_USADOS_BASE);
            allResults.addAll(page1Results);
            
            // Scraping de la segunda página
            String page2Url = YAPO_AUTOS_USADOS_BASE + ".2";
            List<YapoResult> page2Results = scrapePage(page2Url);
            allResults.addAll(page2Results);
            
        } catch (IOException e) {
            throw new IOException("Error al hacer scraping de autos usados: " + e.getMessage());
        }
        
        return allResults;
    }

    private List<YapoResult> scrapePage(String url) throws IOException {
        List<YapoResult> results = new ArrayList<>();
        
        try {
            System.out.println("🔍 Conectando a: " + url);
            // Usar Selenium (Chrome headless) para renderizar contenido dinámico
            Document doc = loadWithSelenium(url);

            System.out.println("✅ Conexión exitosa. Título de la página: " + doc.title());
            System.out.println("📄 Tamaño del HTML: " + doc.html().length() + " caracteres");

            // Selectores específicos para autos usados en yapo.cl
            // Basándome en la información del usuario sobre la estructura real
            Elements anuncios = doc.select("div.d3-category-list__ads-container div#currentlistings div.d3-ad-tile, div.d3-category-list__ads-container div.d3-ad-tile, div#currentlistings div.d3-ad-tile, div.d3-ad-tile");
            
            System.out.println("🔍 Buscando anuncios con selectores: div.d3-category-list__ads-container div#currentlistings div.d3-ad-tile, div.d3-category-list__ads-container div.d3-ad-tile, div#currentlistings div.d3-ad-tile, div.d3-ad-tile");
            System.out.println("📊 Anuncios encontrados: " + anuncios.size());
            
            // Filtrar solo anuncios reales de vehículos (excluir botones, elementos de UI, etc.)
            Elements anunciosFiltrados = new Elements();
            int filteredOut = 0;
            for (Element anuncio : anuncios) {
                if (isRealVehicleAd(anuncio)) {
                    anunciosFiltrados.add(anuncio);
                } else {
                    filteredOut++;
                    // Debug: mostrar por qué se filtró
                    String className = anuncio.className();
                    String text = anuncio.text().substring(0, Math.min(100, anuncio.text().length()));
                    System.out.println("🔍 Elemento filtrado - Clase: " + className + " | Texto: " + text);
                }
            }
            anuncios = anunciosFiltrados;
            System.out.println("🔍 Anuncios filtrados (solo vehículos reales): " + anuncios.size() + " | Filtrados: " + filteredOut);
            
            // Si no encontramos nada, probar otros selectores
            if (anuncios.isEmpty()) {
                System.out.println("⚠️ No se encontraron anuncios con los selectores principales. Probando alternativos...");
                
                // Probar otros selectores específicos de Yapo.cl
                String[] alternativeSelectors = {
                    "div.d3-category-list__ads-container div#currentlistings div.d3-ad-tile",
                    "div#currentlistings div.d3-ad-tile",
                    "div.d3-category-list__ads-container div.d3-ad-tile",
                    "div.d3-ad-tile",
                    "div[class*='ad-tile']",
                    "div[class*='thumb']", "div[class*='listing']", "div[class*='item']", 
                    "article", "div.card", "div.product", "div.announcement"
                };
                
                for (String selector : alternativeSelectors) {
                    Elements altResults = doc.select(selector);
                    System.out.println("🔍 Selector '" + selector + "': " + altResults.size() + " elementos");
                    if (!altResults.isEmpty()) {
                        anuncios = altResults;
                        System.out.println("✅ Usando selector alternativo: " + selector);
                        break;
                    }
                }
            }
            
            // Mostrar las primeras líneas del HTML para debug
            String htmlPreview = doc.html().substring(0, Math.min(2000, doc.html().length()));
            System.out.println("🔍 Preview del HTML (primeros 2000 chars):");
            System.out.println("=".repeat(80));
            System.out.println(htmlPreview);
            System.out.println("=".repeat(80));
            
            for (Element anuncio : anuncios) {
                try {
                    // Debug: mostrar la estructura HTML del anuncio para entender mejor los selectores
                    if (results.size() < 2) { // Solo para los primeros 2 anuncios para no saturar el log
                        System.out.println("🔍 Debug HTML del anuncio " + (results.size() + 1) + ":");
                        System.out.println("   Clases CSS: " + anuncio.className());
                        System.out.println("   Enlaces encontrados:");
                        Elements links = anuncio.select("a[href]");
                        for (int i = 0; i < Math.min(3, links.size()); i++) {
                            Element link = links.get(i);
                            System.out.println("     - " + (i + 1) + ". href='" + link.attr("href") + "' | texto='" + link.text().substring(0, Math.min(50, link.text().length())) + "' | clases='" + link.className() + "'");
                        }
                    }
                    
                    YapoResult result = extractAutoUsadoData(anuncio);
                    if (result != null) {
                        results.add(result);
                        System.out.println("✅ Anuncio extraído: " + result.getTitle() + 
                                         " | Imágenes: " + result.getImageUrls().size() + 
                                         " | Precio: " + result.getPrice());
                    } else {
                        System.out.println("❌ Anuncio no pudo ser extraído");
                    }
                } catch (Exception e) {
                    System.err.println("❌ Error extrayendo anuncio: " + e.getMessage());
                    continue;
                }
            }
            
            System.out.println("📊 Total de anuncios extraídos exitosamente: " + results.size());
            
        } catch (IOException e) {
            System.err.println("❌ Error de conexión: " + e.getMessage());
            throw new IOException("Error al conectar con: " + url + " - " + e.getMessage());
        }
        
        return results;
    }

    private Document loadWithSelenium(String url) throws IOException {
        // Cargamos HtmlUnitDriver por reflexión para no requerir dependencias en compilación
        Object driver = null;
        try {
            Class<?> driverClass = Class.forName("org.openqa.selenium.htmlunit.HtmlUnitDriver");
            driver = driverClass.getConstructor(boolean.class).newInstance(true);
            // driver.setJavascriptEnabled(true)
            try {
                driverClass.getMethod("setJavascriptEnabled", boolean.class).invoke(driver, true);
            } catch (NoSuchMethodException ignored) {}

            // driver.get(url)
            driverClass.getMethod("get", String.class).invoke(driver, url);

            System.out.println("⏳ Esperando a que se cargue el contenido dinámico...");
            
            // Esperar a que se carguen los anuncios básicos
            long start = System.currentTimeMillis();
            Document parsed = Jsoup.parse((String) driverClass.getMethod("getPageSource").invoke(driver), YAPO_BASE_URL);
            while (System.currentTimeMillis() - start < 15000) {
                Elements tiles = parsed.select("div.d3-category-list__ads-container div.d3-ads-grid.d3-ads-grid--category-list div.d3-ad-tile, div.d3-ads-grid div.d3-ad-tile, div[class*='ad-tile']");
                if (!tiles.isEmpty()) break;
                try { Thread.sleep(500); } catch (InterruptedException ignored) {}
                parsed = Jsoup.parse((String) driverClass.getMethod("getPageSource").invoke(driver), YAPO_BASE_URL);
            }
            
            System.out.println("✅ Anuncios básicos cargados. Esperando imágenes lazy-loaded...");
            
            // Detectar si es una página de detalle individual
            boolean isDetailPage = url.contains("/autos-usados/") && url.matches(".*/\\d+$");
            
            if (isDetailPage) {
                System.out.println("🔍 Detectada página de detalle individual. Aplicando estrategias específicas...");
                waitForDetailPageImages(driver, driverClass, parsed);
            } else {
                System.out.println("🔍 Detectada página de listado. Aplicando estrategias estándar...");
                waitForLazyLoadedImages(driver, driverClass, parsed);
            }
            
            return parsed;
        } catch (ClassNotFoundException cnf) {
            // Si no hay Selenium/HtmlUnit en runtime, caemos a Jsoup directo
            System.out.println("⚠️ Selenium no disponible, usando Jsoup directo (limitado para lazy loading)");
            try {
                return Jsoup.connect(url)
                        .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                        .timeout(15000)
                        .get();
            } catch (IOException ioe) {
                throw ioe;
            }
        } catch (Exception e) {
            throw new IOException("Error usando Selenium (reflexión): " + e.getMessage(), e);
        } finally {
            if (driver != null) {
                try {
                    driver.getClass().getMethod("quit").invoke(driver);
                } catch (Exception ignore) {}
            }
        }
    }
    
    /**
     * Espera a que se carguen las imágenes lazy-loaded ejecutando JavaScript
     */
    private void waitForLazyLoadedImages(Object driver, Class<?> driverClass, Document parsed) {
        try {
            System.out.println("🔄 Ejecutando JavaScript para activar lazy loading...");
            
            // Ejecutar JavaScript para activar lazy loading
            String jsCode = """
                // Activar lazy loading de Swiper
                if (typeof Swiper !== 'undefined') {
                    var swipers = document.querySelectorAll('.swiper');
                    swipers.forEach(function(swiper) {
                        if (swiper.swiper && swiper.swiper.lazy) {
                            swiper.swiper.lazy.load();
                        }
                    });
                }
                
                // Activar lazy loading genérico
                var lazyImages = document.querySelectorAll('img[data-src]');
                lazyImages.forEach(function(img) {
                    if (img.dataset.src && !img.src.includes('data:image')) {
                        img.src = img.dataset.src;
                        img.classList.add('swiper-lazy-loaded');
                    }
                });
                
                // Scroll para activar más lazy loading
                window.scrollTo(0, document.body.scrollHeight);
                setTimeout(function() {
                    window.scrollTo(0, 0);
                }, 500);
                """;
            
            driverClass.getMethod("executeScript", String.class).invoke(driver, jsCode);
            
            // Esperar a que se procesen las imágenes
            System.out.println("⏳ Esperando a que se procesen las imágenes...");
            Thread.sleep(3000);
            
            // Verificar cuántas imágenes se cargaron
            String pageSource = (String) driverClass.getMethod("getPageSource").invoke(driver);
            Document updatedDoc = Jsoup.parse(pageSource, YAPO_BASE_URL);
            
            Elements loadedImages = updatedDoc.select("img[src]:not([src*='data:image'])");
            Elements lazyImages = updatedDoc.select("img[data-src]");
            
            System.out.println("📊 Imágenes cargadas: " + loadedImages.size() + " | Imágenes lazy restantes: " + lazyImages.size());
            
            // Si aún hay muchas imágenes lazy, intentar cargarlas manualmente
            if (lazyImages.size() > loadedImages.size()) {
                System.out.println("🔄 Intentando cargar imágenes lazy restantes...");
                
                String loadLazyJs = """
                    var lazyImages = document.querySelectorAll('img[data-src]');
                    lazyImages.forEach(function(img) {
                        if (img.dataset.src && !img.src.includes('data:image')) {
                            img.src = img.dataset.src;
                            img.classList.add('swiper-lazy-loaded');
                        }
                    });
                    """;
                
                driverClass.getMethod("executeScript", String.class).invoke(driver, loadLazyJs);
                Thread.sleep(2000);
            }
            
        } catch (Exception e) {
            System.out.println("⚠️ Error ejecutando JavaScript para lazy loading: " + e.getMessage());
        }
    }
    
    /**
     * Espera específica para páginas de detalle individual con galerías de imágenes
     */
    private void waitForDetailPageImages(Object driver, Class<?> driverClass, Document parsed) {
        try {
            System.out.println("🔄 Ejecutando JavaScript específico para páginas de detalle...");
            
            // JavaScript específico para páginas de detalle de Yapo.cl
            String detailPageJs = """
                // Activar galerías de imágenes en páginas de detalle
                var galleryTriggers = document.querySelectorAll('[data-gallery], .gallery-trigger, .photo-gallery-trigger, .image-gallery-trigger');
                galleryTriggers.forEach(function(trigger) {
                    if (trigger.click) {
                        trigger.click();
                    }
                });
                
                // Buscar y activar carruseles de imágenes
                var carousels = document.querySelectorAll('.carousel, .gallery, .photos-container, .images-container');
                carousels.forEach(function(carousel) {
                    // Activar lazy loading en carruseles
                    var lazyImages = carousel.querySelectorAll('img[data-src], img[data-lazy]');
                    lazyImages.forEach(function(img) {
                        if (img.dataset.src && !img.src.includes('data:image')) {
                            img.src = img.dataset.src;
                        }
                    });
                });
                
                // Activar botones de "Ver más fotos" o similares
                var morePhotosButtons = document.querySelectorAll('[class*="more"], [class*="ver-mas"], [class*="show-more"], [class*="expand"]');
                morePhotosButtons.forEach(function(button) {
                    if (button.textContent.toLowerCase().includes('foto') || 
                        button.textContent.toLowerCase().includes('imagen') ||
                        button.textContent.toLowerCase().includes('ver más')) {
                        if (button.click) {
                            button.click();
                        }
                    }
                });
                
                // Scroll para activar lazy loading
                window.scrollTo(0, document.body.scrollHeight);
                setTimeout(function() {
                    window.scrollTo(0, 0);
                }, 1000);
                
                // Activar cualquier galería de imágenes que pueda estar oculta
                var hiddenGalleries = document.querySelectorAll('.gallery[style*="display:none"], .photos[style*="display:none"], .images[style*="display:none"]');
                hiddenGalleries.forEach(function(gallery) {
                    gallery.style.display = 'block';
                });
                """;
            
            driverClass.getMethod("executeScript", String.class).invoke(driver, detailPageJs);
            
            // Esperar a que se procesen las imágenes
            System.out.println("⏳ Esperando a que se carguen las galerías de imágenes...");
            Thread.sleep(4000);
            
            // Ejecutar JavaScript adicional para asegurar que se cargan todas las imágenes
            String additionalJs = """
                // Buscar todas las imágenes lazy y forzar su carga
                var allLazyImages = document.querySelectorAll('img[data-src], img[data-lazy], img[data-original]');
                allLazyImages.forEach(function(img) {
                    if (img.dataset.src && !img.src.includes('data:image')) {
                        img.src = img.dataset.src;
                        img.classList.add('loaded');
                    } else if (img.dataset.lazy && !img.src.includes('data:image')) {
                        img.src = img.dataset.lazy;
                        img.classList.add('loaded');
                    } else if (img.dataset.original && !img.src.includes('data:image')) {
                        img.src = img.dataset.original;
                        img.classList.add('loaded');
                    }
                });
                
                // Activar cualquier slider o carrusel que pueda contener más imágenes
                var sliders = document.querySelectorAll('.slider, .swiper, .carousel, .gallery-slider');
                sliders.forEach(function(slider) {
                    // Intentar activar el slider
                    if (slider.swiper) {
                        slider.swiper.update();
                        if (slider.swiper.lazy) {
                            slider.swiper.lazy.load();
                        }
                    }
                });
                """;
            
            driverClass.getMethod("executeScript", String.class).invoke(driver, additionalJs);
            Thread.sleep(3000);
            
            // Verificar cuántas imágenes se cargaron
            String pageSource = (String) driverClass.getMethod("getPageSource").invoke(driver);
            Document updatedDoc = Jsoup.parse(pageSource, YAPO_BASE_URL);
            
            Elements loadedImages = updatedDoc.select("img[src]:not([src*='data:image']):not([src*='placeholder']):not([src*='loading'])");
            Elements lazyImages = updatedDoc.select("img[data-src], img[data-lazy], img[data-original]");
            
            System.out.println("📊 Página de detalle - Imágenes cargadas: " + loadedImages.size() + " | Imágenes lazy restantes: " + lazyImages.size());
            
            // Si aún hay imágenes lazy, intentar cargarlas una vez más
            if (lazyImages.size() > 0) {
                System.out.println("🔄 Intentando cargar imágenes lazy restantes en página de detalle...");
                
                String finalJs = """
                    var lazyImages = document.querySelectorAll('img[data-src], img[data-lazy], img[data-original]');
                    lazyImages.forEach(function(img) {
                        var src = img.dataset.src || img.dataset.lazy || img.dataset.original;
                        if (src && !img.src.includes('data:image') && !img.src.includes('placeholder')) {
                            img.src = src;
                            img.classList.add('loaded');
                        }
                    });
                    """;
                
                driverClass.getMethod("executeScript", String.class).invoke(driver, finalJs);
                Thread.sleep(2000);
            }
            
        } catch (Exception e) {
            System.out.println("⚠️ Error ejecutando JavaScript para página de detalle: " + e.getMessage());
        }
    }

    private YapoResult extractAutoUsadoData(Element anuncio) {
        try {
            // Extraer título del auto - usando selectores más específicos para evitar botones
            String title = "";
            Element titleElement = anuncio.select(".d3-ad-tile__title, .ad-tile__title, h3.d3-ad-tile__title, h3.ad-tile__title, .d3-ad-tile__title a, .ad-tile__title a").first();
            if (titleElement != null) {
                title = titleElement.text().trim();
                // Si el título contiene "Añadir a favoritos", intentar con otros selectores
                if (title.contains("Añadir a favoritos") || title.contains("Add to favorites")) {
                    titleElement = anuncio.select("h3, h2, .title, a[title]:not(.d3-ad-tile__favorite), a[title]:not(.ad-tile__favorite)").first();
                    if (titleElement != null) {
                        title = titleElement.text().trim();
                    }
                }
            }

            // Extraer precio - usando selectores específicos de Yapo.cl
            BigInteger price = null;
            Element priceElement = anuncio.select(".d3-ad-tile__price, .ad-tile__price, .price, .amount, strong, span[class*='price']").first();
            if (priceElement != null) {
                price = cleanPrice(priceElement.text().trim());
            }

            // Extraer ubicación - usando selectores específicos de Yapo.cl
            String location = "";
            Element locationElement = anuncio.select(".d3-ad-tile__location, .ad-tile__location, .location, .region, .city, span[class*='location']").first();
            if (locationElement != null) {
                location = locationElement.text().trim();
            }

            // Extraer descripción o características del auto
            String description = "";
            Element descElement = anuncio.select(".d3-ad-tile__description, .ad-tile__description, .description, .summary, p, span[class*='desc']").first();
            if (descElement != null) {
                description = descElement.text().trim();
            }

            // Extraer TODAS las URLs de imágenes disponibles
            List<String> imageUrls = new ArrayList<>();
            
            // Detectar tipo de anuncio de manera más robusta
            boolean isProAd = anuncio.hasClass("d3-ad-tile--pro") || 
                             anuncio.select(".d3-photos-carousel__items").size() > 0 ||
                             anuncio.select(".swiper-wrapper").size() > 0 ||
                             anuncio.select("img[data-src]").size() > 1;
            
            System.out.println("🔍 Iniciando extracción de imágenes del anuncio...");
            System.out.println("   Clases del anuncio: " + anuncio.className());
            System.out.println("   Carruseles encontrados: " + anuncio.select(".d3-photos-carousel__items, .swiper-wrapper").size());
            System.out.println("   Imágenes lazy encontradas: " + anuncio.select("img[data-src]").size());
            System.out.println("   Tipo de anuncio: " + (isProAd ? "PRO (carrusel)" : "Normal (imagen única)"));
            
            if (isProAd) {
                // Para anuncios PRO: buscar carruseles con múltiples imágenes
                System.out.println("🔍 Extrayendo imágenes de anuncio PRO (carrusel)...");
                extractImagesFromProAd(anuncio, imageUrls);
            } else {
                // Para anuncios normales: buscar imagen única
                System.out.println("🔍 Extrayendo imagen de anuncio normal...");
                extractImagesFromNormalAd(anuncio, imageUrls);
            }
            
            System.out.println("📊 Total de imágenes encontradas: " + imageUrls.size());
            
            // Logging detallado del array de imágenes
            System.out.println("🔍 LOGGING DETALLADO DEL ARRAY DE IMÁGENES:");
            System.out.println("=".repeat(80));
            if (imageUrls.isEmpty()) {
                System.out.println("❌ ARRAY VACÍO: No se encontraron imágenes válidas");
                            } else {
                System.out.println("✅ ARRAY CON " + imageUrls.size() + " IMÁGENES:");
                for (int i = 0; i < imageUrls.size(); i++) {
                    System.out.println("   [" + i + "] " + imageUrls.get(i));
                            }
                        }
            System.out.println("=".repeat(80));
            
            if (imageUrls.isEmpty()) {
                System.out.println("⚠️ No se encontraron imágenes válidas en el anuncio");
                
                // Debug: mostrar todas las imágenes encontradas (válidas o no)
                Elements allImages = anuncio.select("img");
                System.out.println("🔍 Debug: " + allImages.size() + " imágenes totales encontradas en el anuncio:");
                for (int i = 0; i < Math.min(10, allImages.size()); i++) {
                    Element img = allImages.get(i);
                    String src = img.attr("src");
                    String dataSrc = img.attr("data-src");
                    String dataLazy = img.attr("data-lazy");
                    String dataOriginal = img.attr("data-original");
                    String className = img.className();
                    System.out.println("   " + (i + 1) + ". src='" + src + "' | data-src='" + dataSrc + "' | data-lazy='" + dataLazy + "' | data-original='" + dataOriginal + "' | clase='" + className + "'");
                }
                
                if (allImages.size() > 10) {
                    System.out.println("   ... y " + (allImages.size() - 10) + " imágenes más");
                }
            }

            // Extraer URL del detalle
            String detailUrl = "";
            // Buscar el enlace principal del anuncio con selectores más específicos
            Element linkElement = anuncio.select(".d3-ad-tile__title a, .ad-tile__title a, h3 a, h2 a, .title a, a[href*='/autos-usados/'], a[href*='/vehiculos/'], a[href*='/cars/']").first();
            
            if (linkElement != null) {
                detailUrl = linkElement.attr("href");
                if (detailUrl != null && !detailUrl.isEmpty() && !detailUrl.equals("#")) {
                    if (!detailUrl.startsWith("http")) {
                        detailUrl = YAPO_BASE_URL + detailUrl;
                    }
                } else {
                    // Si no hay href válido, buscar en otros elementos
                    linkElement = anuncio.select("a[href]:not([href='#']):not([href='']):not([href*='javascript:'])").first();
                    if (linkElement != null) {
                        detailUrl = linkElement.attr("href");
                        if (!detailUrl.startsWith("http")) {
                            detailUrl = YAPO_BASE_URL + detailUrl;
                        }
                    }
                }
            }
            
            // Si aún no tenemos URL válida, intentar construir una basada en el título
            if (detailUrl == null || detailUrl.isEmpty() || detailUrl.equals("https://www.yapo.cl")) {
                // Buscar cualquier enlace que no sea un botón o elemento de UI
                Elements allLinks = anuncio.select("a[href]:not([href='#']):not([href='']):not([href*='javascript:']):not(.btn):not(.button):not(.favorite):not(.share)");
                for (Element link : allLinks) {
                    String href = link.attr("href");
                    if (href != null && !href.isEmpty() && !href.equals("#") && 
                        (href.contains("/autos-usados/") || href.contains("/vehiculos/") || href.contains("/cars/") || 
                         href.contains("/auto/") || href.contains("/car/"))) {
                        detailUrl = href;
                        if (!detailUrl.startsWith("http")) {
                            detailUrl = YAPO_BASE_URL + detailUrl;
                        }
                        break;
                    }
                }
            }
            
            // Validar que la URL del detalle sea válida
            if (detailUrl == null || detailUrl.isEmpty() || detailUrl.equals("https://www.yapo.cl") || detailUrl.equals("#")) {
                detailUrl = ""; // Si no podemos obtener una URL válida, dejamos vacío
                System.out.println("⚠️ No se pudo extraer una URL válida del detalle para: " + title);
            }

            // Extraer fecha de publicación usando el método mejorado
            String date = extractDateFromAd(anuncio);

            // Solo retornar si tenemos al menos título y precio
            if (!title.isEmpty() && price != null) {
                // Extraer campos adicionales del título y descripción
                String lowerTitle = title.toLowerCase();
                String lowerDesc = description != null ? description.toLowerCase() : "";

                String brand = extractBrand(lowerTitle);
                String model = extractModel(lowerTitle, brand);
                Integer year = extractYear(lowerTitle + " " + lowerDesc);
                String fuel = extractFuel(lowerTitle + " " + lowerDesc);
                Integer kilometers = extractKilometers(lowerTitle + " " + lowerDesc);
                
                // Mejorar la extracción de fecha usando el helper
                String publicationDate = extractPublicationDate(date + " " + lowerTitle + " " + lowerDesc);
                if (publicationDate != null) {
                    date = publicationDate;
                }

                // Debug: mostrar qué se extrajo
                System.out.println("🔍 Debug extracción - Título: '" + title + "' | Precio: '" + price + "' | Imágenes: " + imageUrls.size());
                if (!imageUrls.isEmpty()) {
                    System.out.println("   📸 Primera imagen: " + imageUrls.get(0));
                }
                System.out.println("   🔗 URL del detalle: " + detailUrl);
                System.out.println("   📅 Fecha de publicación: " + date);
                System.out.println("   🧩 Campos: marca=" + brand + ", modelo=" + model + ", año=" + year + ", combustible=" + fuel + ", kms=" + kilometers);

                YapoResult result = new YapoResult(title, price, location, description, imageUrls, detailUrl, date);
                result.setBrand(brand);
                result.setModel(model);
                result.setYear(year);
                result.setFuel(fuel);
                result.setKilometers(kilometers);
                return result;
            }
            
            // Si no se pudo extraer, mostrar qué datos faltan
            StringBuilder missingData = new StringBuilder();
            if (title.isEmpty()) missingData.append("título ");
            if (price == null) missingData.append("precio ");
            if (missingData.length() > 0) {
                missingData.setLength(missingData.length() - 1); // remover último espacio
                System.err.println("❌ Anuncio no pudo ser extraído - faltan datos: " + missingData.toString());
                // Debug: mostrar qué elementos se encontraron
                System.err.println("   🔍 Elementos encontrados en el anuncio:");
                System.err.println("   - Título: '" + title + "'");
                System.err.println("   - Precio: '" + price + "'");
                System.err.println("   - Imágenes: " + imageUrls.size());
            }
            
        } catch (Exception e) {
            // Log del error para debugging
            System.err.println("❌ Error extrayendo datos del anuncio: " + e.getMessage());
            System.err.println("   Stack trace: " + e.getClass().getSimpleName());
        }
        
        return null;
    }
    
    /**
     * Verifica si un elemento es un anuncio real de vehículo
     * Filtra botones, elementos de UI, y otros elementos no relevantes
     */
    private boolean isRealVehicleAd(Element anuncio) {
        if (anuncio == null) {
            return false;
        }
        
        // Excluir elementos que claramente no son anuncios de vehículos
        String className = anuncio.className().toLowerCase();
        String text = anuncio.text().toLowerCase();
        
        // Excluir botones y elementos de UI muy específicos
        if (className.contains("button") || 
            className.contains("btn") ||
            className.contains("favorite") ||
            className.contains("like") ||
            className.contains("share") ||
            className.contains("nav") ||
            className.contains("menu") ||
            className.contains("toolbar") ||
            className.contains("pagination") ||
            className.contains("filter") ||
            className.contains("sort")) {
            return false;
        }
        
        // Excluir elementos con texto que claramente no corresponde a vehículos
        if (text.contains("añadir a favoritos") ||
            text.contains("add to favorites") ||
            text.contains("compartir") ||
            text.contains("share") ||
            text.contains("me gusta") ||
            text.contains("like") ||
            text.contains("navegación") ||
            text.contains("navigation") ||
            text.contains("menú") ||
            text.contains("menu") ||
            text.contains("filtrar") ||
            text.contains("filter") ||
            text.contains("ordenar") ||
            text.contains("sort") ||
            text.contains("página") ||
            text.contains("page")) {
            return false;
        }
        
        // Verificar que tenga al menos un título O precio (indicadores de anuncio real)
        Element titleElement = anuncio.select(".d3-ad-tile__title, .ad-tile__title, .title, h3, h2, a[title]").first();
        Element priceElement = anuncio.select(".d3-ad-tile__price, .ad-tile__price, .price, .amount, strong, span[class*='price']").first();
        
        // Debe tener al menos título O precio para ser considerado un anuncio real
        boolean hasTitle = (titleElement != null && !titleElement.text().trim().isEmpty());
        boolean hasPrice = (priceElement != null && !priceElement.text().trim().isEmpty());
        
        // Si tiene título, verificar que no sea un texto de UI
        if (hasTitle) {
            String titleText = titleElement.text().toLowerCase().trim();
            if (titleText.contains("añadir a favoritos") || 
                titleText.contains("add to favorites") ||
                titleText.contains("compartir") ||
                titleText.contains("share")) {
                return false;
            }
        }
        
        return hasTitle || hasPrice;
    }
    
    /**
     * Valida si una URL de imagen es válida de manera simple
     */
    private boolean isValidVehicleImage(String imageUrl) {
        if (imageUrl == null || imageUrl.isEmpty()) {
            return false;
        }
        
        String lowerUrl = imageUrl.toLowerCase();
        
        // Excluir solo lo más obvio: placeholders y iconos muy pequeños
        if (lowerUrl.contains("placeholder") || 
            lowerUrl.contains("loading") ||
            lowerUrl.contains("16x16") || 
            lowerUrl.contains("24x24") || 
            lowerUrl.contains("32x32") ||
            lowerUrl.contains("no-image")) {
            System.out.println("   ❌ Imagen rechazada por ser placeholder/icono: " + imageUrl);
            return false;
        }
        
        // Si es de dominios confiables, aceptarla directamente
        String[] trustedDomains = {
            "yapo.cl", "yapo.com", "encuentra24.com", "chileautos.cl",
            "autoscout24.cl", "autos.cl", "photos.encuentra24.com",
            "storage.googleapis.com", "e24static.com"
        };
        
        for (String domain : trustedDomains) {
            if (lowerUrl.contains(domain)) {
                System.out.println("   ✅ Imagen aceptada por dominio confiable '" + domain + "': " + imageUrl);
            return true;
            }
        }
        
        // Para otras URLs, verificar que parezca una imagen válida
        if (lowerUrl.contains(".jpg") || lowerUrl.contains(".jpeg") || 
            lowerUrl.contains(".png") || lowerUrl.contains(".webp") || 
            lowerUrl.contains(".gif")) {
            System.out.println("   ✅ Imagen aceptada por extensión válida: " + imageUrl);
            return true;
        }
        
        System.out.println("   ❌ Imagen rechazada por no ser válida: " + imageUrl);
        return false;
    }

    public List<YapoResult> scrapeAutosUsadosByBrand(String brand) throws IOException {
        String searchUrl = YAPO_AUTOS_USADOS_BASE + "?q=f_make." + brand.toUpperCase();
        
        List<YapoResult> allResults = new ArrayList<>();
        
        try {
            // Scraping de la primera página con filtro de marca
            List<YapoResult> page1Results = scrapePage(searchUrl);
            allResults.addAll(page1Results);
            
            // Scraping de la segunda página con filtro de marca
            String page2Url = YAPO_AUTOS_USADOS_BASE + ".2?q=f_make." + brand.toUpperCase();
            List<YapoResult> page2Results = scrapePage(page2Url);
            allResults.addAll(page2Results);
            
        } catch (IOException e) {
            throw new IOException("Error al buscar autos usados de la marca " + brand + ": " + e.getMessage());
        }
        
        return allResults;
    }

    public List<YapoResult> scrapeAutosUsadosByPriceRange(int minPrice, int maxPrice) throws IOException {
        String searchUrl = YAPO_AUTOS_USADOS_BASE + "?price_from=" + minPrice + "&price_to=" + maxPrice;
        
        List<YapoResult> allResults = new ArrayList<>();
        
        try {
            // Scraping de la primera página con filtro de precio
            List<YapoResult> page1Results = scrapePage(searchUrl);
            allResults.addAll(page1Results);
            
            // Scraping de la segunda página con filtro de precio
            String page2Url = YAPO_AUTOS_USADOS_BASE + ".2?price_from=" + minPrice + "&price_to=" + maxPrice;
            List<YapoResult> page2Results = scrapePage(page2Url);
            allResults.addAll(page2Results);
            
        } catch (IOException e) {
            throw new IOException("Error al buscar autos usados en el rango de precio " + minPrice + "-" + maxPrice + ": " + e.getMessage());
        }
        
        return allResults;
    }

    public List<YapoResult> scrapeAutosUsadosByBrandAndPriceRange(String brand, int minPrice, int maxPrice) throws IOException {
        String searchUrl = YAPO_AUTOS_USADOS_BASE + "?q=f_make." + brand.toUpperCase() + "&price_from=" + minPrice + "&price_to=" + maxPrice;
        
        List<YapoResult> allResults = new ArrayList<>();
        
        try {
            // Scraping de la primera página con filtros combinados
            List<YapoResult> page1Results = scrapePage(searchUrl);
            allResults.addAll(page1Results);
            
            // Scraping de la segunda página con filtros combinados
            String page2Url = YAPO_AUTOS_USADOS_BASE + ".2?q=f_make." + brand.toUpperCase() + "&price_from=" + minPrice + "&price_to=" + maxPrice;
            List<YapoResult> page2Results = scrapePage(page2Url);
            allResults.addAll(page2Results);
            
        } catch (IOException e) {
            throw new IOException("Error al buscar autos usados de la marca " + brand + " en el rango de precio " + minPrice + "-" + maxPrice + ": " + e.getMessage());
        }
        
        return allResults;
    }

    /**
     * Método específico para hacer scraping de una página de detalle individual
     * Útil para probar la extracción de múltiples imágenes en páginas específicas
     */
    public YapoResult scrapeDetailPage(String detailUrl) throws IOException {
        System.out.println("🔍 Iniciando scraping de página de detalle: " + detailUrl);
        
        try {
            Document doc = loadWithSelenium(detailUrl);
            
            System.out.println("✅ Página de detalle cargada. Título: " + doc.title());
            
            // Crear un elemento artificial que contenga toda la página para extraer datos
            Element pageElement = new Element("div");
            pageElement.html(doc.html());
            
            // Extraer datos usando el método existente
            YapoResult result = extractAutoUsadoData(pageElement);
            
            if (result != null) {
                System.out.println("✅ Datos extraídos exitosamente:");
                System.out.println("   Título: " + result.getTitle());
                System.out.println("   Precio: " + result.getPrice());
                System.out.println("   Imágenes encontradas: " + result.getImageUrls().size());
                
                // Logging detallado del array final de imágenes
                System.out.println("\n🔍 ARRAY FINAL DE IMÁGENES EN YapoResult:");
                System.out.println("=".repeat(80));
                if (result.getImageUrls().isEmpty()) {
                    System.out.println("❌ ARRAY VACÍO: No se encontraron imágenes válidas");
                } else {
                    System.out.println("✅ ARRAY CON " + result.getImageUrls().size() + " IMÁGENES:");
                    for (int i = 0; i < result.getImageUrls().size(); i++) {
                        System.out.println("   [" + i + "] " + result.getImageUrls().get(i));
                    }
                }
                System.out.println("=".repeat(80));
                
                if (!result.getImageUrls().isEmpty()) {
                    System.out.println("\n📸 URLs de imágenes:");
                    for (int i = 0; i < result.getImageUrls().size(); i++) {
                        System.out.println("     " + (i + 1) + ". " + result.getImageUrls().get(i));
                    }
                }
            } else {
                System.out.println("❌ No se pudieron extraer datos de la página de detalle");
            }
            
            return result;
            
        } catch (IOException e) {
            throw new IOException("Error al hacer scraping de página de detalle: " + e.getMessage());
        }
    }

    // === Helpers de extracción de campos adicionales ===
    private String extractBrand(String text) {
        if (text == null) return null;
        
        // Debug: mostrar el texto que se está analizando
        System.out.println("🔍 Analizando texto para marca: '" + text.substring(0, Math.min(100, text.length())) + "'");
        
        // Lista expandida de marcas comunes en Chile
        String[] commonBrands = {
            "bmw", "audi", "mercedes", "toyota", "honda", "chevrolet", "hyundai", "kia", "nissan", 
            "ford", "mazda", "peugeot", "renault", "volkswagen", "suzuki", "jeep", "subaru", 
            "citroen", "fiat", "chery", "volvo", "mini", "mitsubishi", "daihatsu", "opel", 
            "seat", "skoda", "alfa romeo", "land rover", "range rover", "jaguar", "porsche",
            "ferrari", "lamborghini", "maserati", "aston martin", "bentley", "rolls royce",
            "lexus", "infiniti", "acura", "cadillac", "buick", "pontiac", "oldsmobile",
            "saturn", "hummer", "dodge", "chrysler", "daihatsu", "isuzu", "mazda"
        };
        
        String lowerText = text.toLowerCase();
        for (String brand : commonBrands) {
            if (lowerText.contains(brand)) {
                System.out.println("✅ Marca encontrada: " + brand);
                return capitalize(brand);
            }
        }
        
        // Si no encontramos marca conocida, intentar extraer del título
        // Buscar patrones como "Auto [Marca]" o "[Marca] [Modelo]"
        String[] words = lowerText.split("\\s+");
        for (int i = 0; i < words.length; i++) {
            String word = words[i].replaceAll("[^a-z]", "");
            if (word.length() >= 3 && word.length() <= 12) {
                // Verificar si la siguiente palabra parece ser un modelo (números, letras)
                if (i + 1 < words.length) {
                    String nextWord = words[i + 1].replaceAll("[^a-z0-9]", "");
                    if (nextWord.matches(".*\\d.*") || nextWord.length() >= 2) {
                        System.out.println("🔍 Posible marca por contexto: " + word);
                        return capitalize(word);
                    }
                }
            }
        }
        
        System.out.println("❌ No se encontró marca en: " + text.substring(0, Math.min(50, text.length())));
        return null;
    }

    private String extractModel(String text, String brand) {
        if (text == null) return null;
        
        System.out.println("🔍 Analizando texto para modelo: '" + text.substring(0, Math.min(100, text.length())) + "'");
        
        // Si tenemos marca, buscar modelo después de ella
        if (brand != null) {
            int idx = text.toLowerCase().indexOf(brand.toLowerCase());
            if (idx >= 0) {
                String tail = text.substring(idx + brand.length()).trim();
                System.out.println("🔍 Texto después de marca: '" + tail.substring(0, Math.min(50, tail.length())) + "'");
                
                // Buscar modelo en las primeras palabras
                String[] tokens = tail.split("\\s+");
                for (String token : tokens) {
                    String clean = token.replaceAll("[^a-zA-Z0-9-]", "");
                    if (clean.length() >= 2 && clean.length() <= 15) {
                        // Excluir años y palabras muy comunes
                        if (!clean.matches("19[6-9][0-9]|20[0-4][0-9]") && 
                            !clean.matches("auto|carro|vehiculo|usado|nuevo|excelente|buen|estado")) {
                            System.out.println("✅ Modelo encontrado: " + clean);
                            return clean.toUpperCase();
                        }
                    }
                }
            }
        }
        
        // Si no encontramos modelo por marca, buscar patrones comunes
        String[] words = text.split("\\s+");
        for (String word : words) {
            String clean = word.replaceAll("[^a-zA-Z0-9-]", "");
            if (clean.matches("[A-Za-z]+\\d+[A-Za-z]*") || // Patrón como "320i", "A3", "Corolla"
               clean.matches("\\d+[A-Za-z]+") || // Patrón como "3Series", "5Series"
               clean.matches("[A-Za-z]{2,}\\d{1,2}")) { // Patrón como "X5", "A4"
                System.out.println("✅ Modelo encontrado por patrón: " + clean);
                return clean.toUpperCase();
            }
        }
        
        System.out.println("❌ No se encontró modelo");
        return null;
    }

    private Integer extractYear(String text) {
        if (text == null) return null;
        
        System.out.println("🔍 Analizando texto para año: '" + text.substring(0, Math.min(100, text.length())) + "'");
        
        // Patrón más flexible para años - solo números
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\b(19[6-9][0-9]|20[0-4][0-9])\\b").matcher(text);
        if (m.find()) {
            try { 
                int year = Integer.parseInt(m.group(1));
                System.out.println("✅ Año encontrado: " + year);
                return year;
            } catch (NumberFormatException ignored) {}
        }
        
        // Buscar años en formato abreviado (ej: '23 para 2023)
        java.util.regex.Matcher m2 = java.util.regex.Pattern.compile("\\b'([0-9]{2})\\b").matcher(text);
        if (m2.find()) {
            try {
                int shortYear = Integer.parseInt(m2.group(1));
                int fullYear = shortYear <= 50 ? 2000 + shortYear : 1900 + shortYear;
                System.out.println("✅ Año encontrado (abreviado): " + fullYear);
                return fullYear;
            } catch (NumberFormatException ignored) {}
        }
        
        System.out.println("❌ No se encontró año");
        return null;
    }

    private String extractFuel(String text) {
        if (text == null) return null;
        
        System.out.println("🔍 Analizando texto para combustible: '" + text.substring(0, Math.min(100, text.length())) + "'");
        
        String lowerText = text.toLowerCase();
        
        // Patrones más específicos para combustible
        if (lowerText.contains("diesel") || lowerText.contains("petro")) return "Diesel";
        if (lowerText.contains("gasolina") || lowerText.contains("petrol") || lowerText.contains("bencina")) return "Gasolina";
        if (lowerText.contains("híbrido") || lowerText.contains("hibrid") || lowerText.contains("hybrid")) return "Híbrido";
        if (lowerText.contains("eléctrico") || lowerText.contains("electric") || lowerText.contains("ev")) return "Eléctrico";
        if (lowerText.contains("gnv") || lowerText.contains("gpl") || lowerText.contains("glp") || lowerText.contains("gas")) return "Gas";
        if (lowerText.contains("biodiesel") || lowerText.contains("bio")) return "Biodiesel";
        if (lowerText.contains("etanol") || lowerText.contains("ethanol")) return "Etanol";
        
        // Buscar en patrones más específicos
        if (lowerText.matches(".*\\b(?:diesel|gasolina|híbrido|eléctrico|gnv|gpl)\\b.*")) {
            // Extraer la palabra exacta
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\b(diesel|gasolina|híbrido|eléctrico|gnv|gpl|hibrid|electric|petrol|bencina)\\b").matcher(lowerText);
            if (m.find()) {
                String fuel = m.group(1);
                System.out.println("✅ Combustible encontrado: " + fuel);
                return capitalize(fuel);
            }
        }
        
        System.out.println("❌ No se encontró combustible");
        return null;
    }

    private Integer extractKilometers(String text) {
        if (text == null) return null;
        
        System.out.println("🔍 Analizando texto para kilómetros: '" + text.substring(0, Math.min(100, text.length())) + "'");
        
        // Patrones más flexibles para kilómetros
        // Formato: 120.000 km, 120000 km, 120k km, 120 mil km
        java.util.regex.Matcher m1 = java.util.regex.Pattern.compile("(\\d{1,3}(?:[. ]\\d{3})+|\\d{4,6})\\s*(?:km|kilometros|kilómetros)").matcher(text);
        if (m1.find()) {
            String raw = m1.group(1).replace(".", "").replace(" ", "");
            try { 
                int kms = Integer.parseInt(raw);
                System.out.println("✅ Kilómetros encontrados: " + kms);
                return kms;
            } catch (NumberFormatException ignored) {}
        }
        
        // Formato: 120k km, 150k km
        java.util.regex.Matcher m2 = java.util.regex.Pattern.compile("(\\d{2,3})k\\s*(?:km|kilometros|kilómetros)").matcher(text);
        if (m2.find()) {
            try { 
                int kms = Integer.parseInt(m2.group(1)) * 1000;
                System.out.println("✅ Kilómetros encontrados (formato k): " + kms);
                return kms;
            } catch (NumberFormatException ignored) {}
        }
        
        // Formato: 120 mil km, 150 mil km
        java.util.regex.Matcher m3 = java.util.regex.Pattern.compile("(\\d{2,3})\\s*mil\\s*(?:km|kilometros|kilómetros)").matcher(text);
        if (m3.find()) {
            try { 
                int kms = Integer.parseInt(m3.group(1)) * 1000;
                System.out.println("✅ Kilómetros encontrados (formato mil): " + kms);
                return kms;
            } catch (NumberFormatException ignored) {}
        }
        
        // Formato: solo números grandes que podrían ser kilómetros
        java.util.regex.Matcher m4 = java.util.regex.Pattern.compile("\\b(\\d{5,6})\\b").matcher(text);
        if (m4.find()) {
            try { 
                int kms = Integer.parseInt(m4.group(1));
                // Solo considerar como kilómetros si está en un rango razonable
                if (kms >= 1000 && kms <= 999999) {
                    System.out.println("✅ Kilómetros encontrados (por contexto): " + kms);
                    return kms;
                }
            } catch (NumberFormatException ignored) {}
        }
        
        System.out.println("❌ No se encontraron kilómetros");
        return null;
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
    
    /**
     * Extrae la fecha de publicación del texto
     * Maneja formatos como "Publicado 24/08/2025", "24/08/2025", etc.
     */
    private String extractPublicationDate(String text) {
        if (text == null || text.isEmpty()) return null;
        
        System.out.println("🔍 Analizando texto para fecha: '" + text.substring(0, Math.min(100, text.length())) + "'");
        
        // Patrón para fechas en formato ISO 8601 (2025-01-15, 2025-01-15T10:30:00, etc.)
        java.util.regex.Matcher isoDateMatcher = java.util.regex.Pattern.compile("(\\d{4}-\\d{2}-\\d{2})").matcher(text);
        if (isoDateMatcher.find()) {
            String isoDate = isoDateMatcher.group(1);
            try {
                // Convertir de ISO (YYYY-MM-DD) a formato DD/MM/YYYY
                String[] parts = isoDate.split("-");
                if (parts.length == 3) {
                    String formattedDate = parts[2] + "/" + parts[1] + "/" + parts[0];
                    System.out.println("✅ Fecha ISO convertida: " + formattedDate);
                    return formattedDate;
                }
            } catch (Exception e) {
                // Si falla, intentar otros formatos
            }
        }
        
        // Patrón para fechas en formato dd/mm/yyyy o dd-mm-yyyy
        java.util.regex.Matcher dateMatcher = java.util.regex.Pattern.compile("(\\d{1,2}[/-]\\d{1,2}[/-]\\d{4})").matcher(text);
        if (dateMatcher.find()) {
            String date = dateMatcher.group(1);
            System.out.println("✅ Fecha encontrada (formato completo): " + date);
            return date;
        }
        
        // Patrón para fechas en formato dd/mm/yy o dd-mm-yy (años de 2 dígitos)
        java.util.regex.Matcher shortDateMatcher = java.util.regex.Pattern.compile("(\\d{1,2}[/-]\\d{1,2}[/-]\\d{2})").matcher(text);
        if (shortDateMatcher.find()) {
            String shortDate = shortDateMatcher.group(1);
            // Convertir año de 2 dígitos a 4 dígitos
            String[] parts = shortDate.split("[/-]");
            if (parts.length == 3) {
                int year = Integer.parseInt(parts[2]);
                int fullYear = year <= 50 ? 2000 + year : 1900 + year;
                String fullDate = parts[0] + "/" + parts[1] + "/" + fullYear;
                System.out.println("✅ Fecha convertida (año corto): " + fullDate);
                return fullDate;
            }
        }
        
        // Buscar fechas relativas como "Hace 2 días", "Hace 3 horas", etc.
        java.util.regex.Matcher relativeMatcher = java.util.regex.Pattern.compile("hace\\s+(\\d+)\\s+(días?|horas?|minutos?)", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(text);
        if (relativeMatcher.find()) {
            String amount = relativeMatcher.group(1);
            String unit = relativeMatcher.group(2).toLowerCase();
            System.out.println("✅ Fecha relativa encontrada: hace " + amount + " " + unit);
            
            // Convertir a fecha aproximada (esto es una aproximación)
            java.time.LocalDate now = java.time.LocalDate.now();
            java.time.LocalDate relativeDate;
            
            if (unit.startsWith("día")) {
                relativeDate = now.minusDays(Integer.parseInt(amount));
            } else if (unit.startsWith("hora")) {
                relativeDate = now.minusDays(1); // Aproximación: si es horas, asumimos que es hoy o ayer
            } else if (unit.startsWith("minuto")) {
                relativeDate = now; // Si es minutos, asumimos que es hoy
            } else {
                relativeDate = now;
            }
            
            String formattedDate = String.format("%02d/%02d/%04d", 
                relativeDate.getDayOfMonth(), 
                relativeDate.getMonthValue(), 
                relativeDate.getYear());
            System.out.println("✅ Fecha relativa convertida: " + formattedDate);
            return formattedDate;
        }
        
        // Buscar fechas con texto como "Publicado", "Fecha", etc.
        if (text.toLowerCase().contains("publicado") ||
            text.toLowerCase().contains("fecha") ||
            text.toLowerCase().contains("date") ||
            text.toLowerCase().contains("creado") ||
            text.toLowerCase().contains("subido")) {
            
            // Extraer solo la parte numérica de la fecha
            java.util.regex.Matcher anyDateMatcher = java.util.regex.Pattern.compile("(\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4})").matcher(text);
            if (anyDateMatcher.find()) {
                String date = anyDateMatcher.group(1);
                System.out.println("✅ Fecha extraída del texto con palabra clave: " + date);
                return date;
            }
        }
        
        // Buscar patrones de fecha más flexibles (solo números)
        java.util.regex.Matcher flexibleMatcher = java.util.regex.Pattern.compile("(\\d{1,2})[/-](\\d{1,2})[/-](\\d{2,4})").matcher(text);
        if (flexibleMatcher.find()) {
            String day = flexibleMatcher.group(1);
            String month = flexibleMatcher.group(2);
            String year = flexibleMatcher.group(3);
            
            // Validar que sea una fecha válida
            try {
                int dayInt = Integer.parseInt(day);
                int monthInt = Integer.parseInt(month);
                int yearInt = Integer.parseInt(year);
                
                if (yearInt < 100) {
                    yearInt = yearInt <= 50 ? 2000 + yearInt : 1900 + yearInt;
                }
                
                if (dayInt >= 1 && dayInt <= 31 && monthInt >= 1 && monthInt <= 12 && yearInt >= 2020 && yearInt <= 2030) {
                    String date = String.format("%02d/%02d/%04d", dayInt, monthInt, yearInt);
                    System.out.println("✅ Fecha encontrada (patrón flexible): " + date);
                    return date;
                }
            } catch (NumberFormatException e) {
                // Ignorar si no se puede parsear
            }
        }
        
        System.out.println("❌ No se encontró fecha en: " + text.substring(0, Math.min(50, text.length())));
        return null;
    }
    
    /**
     * Limpia el precio eliminando el símbolo de moneda, descuentos y otros caracteres no numéricos
     * Ejemplo: "$41.900.000 -2%" -> 41900000
     */
    public BigInteger cleanPrice(String price) {
        if (price == null || price.trim().isEmpty()) {
            return null;
        }
        
        // Eliminar símbolos de moneda ($, CLP, etc.)
        String cleaned = price.replaceAll("[\\$\\s]+", "");
        
        // Eliminar descuentos (ej: -2%, -5%, etc.)
        cleaned = cleaned.replaceAll("\\s*-\\s*\\d+%?\\s*", "");
        
        // Eliminar otros caracteres no deseados pero mantener puntos y comas para separadores de miles
        cleaned = cleaned.replaceAll("[^\\d.,]", "");
        
        // Limpiar espacios extra
        cleaned = cleaned.trim();
        
        try {
            // Remover TODOS los separadores de miles (puntos y comas) antes de convertir
            String numericOnly = cleaned.replaceAll("[.,]", "");
            BigInteger result = new BigInteger(numericOnly);
            
            System.out.println("🔍 Precio original: '" + price + "' -> Limpiado: " + result + " (sin separadores)");
            
            return result;
        } catch (NumberFormatException e) {
            System.err.println("❌ Error al convertir precio a número: '" + cleaned + "' del original: '" + price + "'");
            return null;
        }
    }
    
    /**
     * Extrae la fecha de publicación del anuncio usando múltiples estrategias
     */
    private String extractDateFromAd(Element anuncio) {
        String date = "";
        
        System.out.println("🔍 Iniciando extracción de fecha del anuncio...");
        
        // Buscar fecha con selectores más específicos y actualizados para Yapo.cl
        String[] dateSelectors = {
            // Selectores específicos de Yapo.cl (más actualizados)
            ".d3-ad-tile__date",
            ".ad-tile__date", 
            ".d3-ad-tile__time",
            ".ad-tile__time",
            ".d3-ad-tile__published",
            ".ad-tile__published",
            ".d3-ad-tile__meta",
            ".ad-tile__meta",
            ".d3-ad-tile__info",
            ".ad-tile__info",
            // Nuevos selectores más específicos de Yapo
            "span.d3-ad-tile__date",
            "div.d3-ad-tile__date",
            ".d3-ad-tile__meta span",
            ".ad-tile__meta span",
            
            // Selectores genéricos de fecha
            ".date",
            ".time", 
            ".published",
            ".publication-date",
            ".post-date",
            ".created-date",
            ".meta",
            ".info",
            ".timestamp",
            
            // Elementos HTML semánticos con sus atributos
            "time",
            "time[datetime]",
            "time[title]",
            "[datetime]",
            
            // Selectores con atributos más específicos
            "span[class*='date']",
            "div[class*='date']", 
            "span[class*='time']",
            "div[class*='time']",
            "span[class*='published']",
            "div[class*='published']",
            "span[class*='meta']",
            "div[class*='meta']",
            "span[class*='info']",
            "div[class*='info']",
            "span[class*='timestamp']",
            "div[class*='timestamp']",
            
            // Selectores por contenido de texto (más amplios)
            "span:contains(Publicado)",
            "div:contains(Publicado)",
            "span:contains(publicado)",
            "div:contains(publicado)",
            "span:contains(Fecha)",
            "div:contains(Fecha)",
            "span:contains(fecha)",
            "div:contains(fecha)",
            "span:contains(Creado)",
            "div:contains(Creado)",
            "span:contains(creado)",
            "div:contains(creado)",
            "span:contains(Subido)",
            "div:contains(Subido)",
            "span:contains(subido)",
            "div:contains(subido)",
            
            // Selectores adicionales para fechas relativas
            "span:contains(hace)",
            "div:contains(hace)",
            "span:contains(días)",
            "div:contains(días)",
            "span:contains(horas)",
            "div:contains(horas)",
            "span:contains(minutos)",
            "div:contains(minutos)",
            "span:contains(ayer)",
            "div:contains(ayer)",
            "span:contains(hoy)",
            "div:contains(hoy)",
            
            // Selectores más genéricos para capturar cualquier elemento con fecha
            "*:contains(Publicado)",
            "*:contains(publicado)",
            "*:contains(Fecha)",
            "*:contains(fecha)",
            "*:contains(hace)",
            "*:contains(días)",
            "*:contains(horas)",
            "*:contains(minutos)"
        };
        
        // Probar cada selector hasta encontrar una fecha
        for (String selector : dateSelectors) {
            try {
                Element dateElement = anuncio.select(selector).first();
                if (dateElement != null) {
                    // Primero intentar extraer de atributos HTML como datetime
                    String datetime = dateElement.attr("datetime");
                    if (!datetime.isEmpty()) {
                        System.out.println("🔍 Atributo datetime encontrado: '" + datetime + "'");
                        String extractedDate = extractPublicationDate(datetime);
                        if (extractedDate != null && !extractedDate.isEmpty()) {
                            System.out.println("✅ Fecha extraída de datetime: " + extractedDate);
                            return extractedDate;
                        }
                    }
                    
                    // Intentar otros atributos
                    String[] dateAttributes = {"title", "data-date", "data-time", "data-timestamp"};
                    for (String attr : dateAttributes) {
                        String attrValue = dateElement.attr(attr);
                        if (!attrValue.isEmpty()) {
                            System.out.println("🔍 Atributo '" + attr + "' encontrado: '" + attrValue + "'");
                            String extractedDate = extractPublicationDate(attrValue);
                            if (extractedDate != null && !extractedDate.isEmpty()) {
                                System.out.println("✅ Fecha extraída de " + attr + ": " + extractedDate);
                                return extractedDate;
                            }
                        }
                    }
                    
                    String dateText = dateElement.text().trim();
                    if (!dateText.isEmpty()) {
                        System.out.println("🔍 Selector '" + selector + "' encontró: '" + dateText + "'");
                        
                        // Intentar extraer fecha usando el helper mejorado
                        String extractedDate = extractPublicationDate(dateText);
                        if (extractedDate != null && !extractedDate.isEmpty()) {
                            System.out.println("✅ Fecha extraída exitosamente: " + extractedDate);
                            return extractedDate;
                        }
                        
                        // Si no se pudo extraer con el helper, buscar patrones directamente
                        java.util.regex.Matcher dateMatcher = java.util.regex.Pattern.compile("(\\d{1,2}[/-]\\d{1,2}[/-]\\d{4})").matcher(dateText);
                        if (dateMatcher.find()) {
                            date = dateMatcher.group(1);
                            System.out.println("✅ Fecha encontrada directamente: " + date);
                            return date;
                        }
                        
                        // Buscar fechas con año de 2 dígitos
                        java.util.regex.Matcher shortDateMatcher = java.util.regex.Pattern.compile("(\\d{1,2}[/-]\\d{1,2}[/-]\\d{2})").matcher(dateText);
                        if (shortDateMatcher.find()) {
                            String shortDate = shortDateMatcher.group(1);
                            // Convertir año de 2 dígitos a 4 dígitos
                            String[] parts = shortDate.split("[/-]");
                            if (parts.length == 3) {
                                int year = Integer.parseInt(parts[2]);
                                int fullYear = year <= 50 ? 2000 + year : 1900 + year;
                                date = parts[0] + "/" + parts[1] + "/" + fullYear;
                                System.out.println("✅ Fecha convertida (año corto): " + date);
                                return date;
                            }
                        }
                    }
                }
            } catch (Exception e) {
                // Continuar con el siguiente selector si hay error
                System.out.println("⚠️ Error con selector '" + selector + "': " + e.getMessage());
            }
        }
        
        // Si no encontramos fecha con los selectores específicos, buscar en todo el texto del anuncio
        if (date.isEmpty()) {
            System.out.println("🔍 Buscando fecha en todo el texto del anuncio...");
            String allText = anuncio.text();
            
            // Usar el helper mejorado para buscar en todo el texto
            String extractedDate = extractPublicationDate(allText);
            if (extractedDate != null && !extractedDate.isEmpty()) {
                System.out.println("✅ Fecha encontrada en texto completo: " + extractedDate);
                return extractedDate;
            }
            
            // Buscar patrones de fecha directamente en el texto completo
            java.util.regex.Matcher dateMatcher = java.util.regex.Pattern.compile("(\\d{1,2}[/-]\\d{1,2}[/-]\\d{4})").matcher(allText);
            if (dateMatcher.find()) {
                date = dateMatcher.group(1);
                System.out.println("✅ Fecha encontrada en texto completo (patrón directo): " + date);
                return date;
            }
            
            // Buscar fechas con año de 2 dígitos en texto completo
            java.util.regex.Matcher shortDateMatcher = java.util.regex.Pattern.compile("(\\d{1,2}[/-]\\d{1,2}[/-]\\d{2})").matcher(allText);
            if (shortDateMatcher.find()) {
                String shortDate = shortDateMatcher.group(1);
                // Convertir año de 2 dígitos a 4 dígitos
                String[] parts = shortDate.split("[/-]");
                if (parts.length == 3) {
                    int year = Integer.parseInt(parts[2]);
                    int fullYear = year <= 50 ? 2000 + year : 1900 + year;
                    date = parts[0] + "/" + parts[1] + "/" + fullYear;
                    System.out.println("✅ Fecha encontrada en texto completo (año corto): " + date);
                    return date;
                }
            }
        }
        
        if (date.isEmpty()) {
            System.out.println("❌ No se pudo encontrar fecha en el anuncio. Dejando campo vacío en lugar de usar fecha actual.");
            
            // Debug: mostrar la estructura HTML del anuncio para entender mejor los selectores
            System.out.println("🔍 Debug HTML del anuncio (primeros 500 caracteres):");
            String htmlPreview = anuncio.html().substring(0, Math.min(500, anuncio.html().length()));
            System.out.println("=".repeat(80));
            System.out.println(htmlPreview);
            System.out.println("=".repeat(80));
            
            // Debug: mostrar todos los elementos que contienen texto
            Elements allElements = anuncio.select("*");
            System.out.println("🔍 Elementos con texto encontrados:");
            for (int i = 0; i < Math.min(10, allElements.size()); i++) {
                Element element = allElements.get(i);
                String text = element.text().trim();
                if (!text.isEmpty() && text.length() < 100) {
                    System.out.println("   - " + element.tagName() + " (clase: " + element.className() + "): '" + text + "'");
                }
            }
            
            // Dejar el campo vacío en lugar de usar fecha actual
            date = "";
            System.out.println("⚠️ Fecha dejada vacía (no se usará fecha actual)");
        }
        
        return date;
    }
    
    /**
     * Extrae la URL de una imagen desde un elemento de manera simple
     */
    private String extractImageUrl(Element imgElement) {
        if (imgElement == null) return null;
        
        // Buscar data-src primero (para lazy loading)
        String dataSrc = imgElement.attr("data-src");
        if (dataSrc != null && !dataSrc.trim().isEmpty() && !dataSrc.startsWith("data:image")) {
            System.out.println("   ✅ data-src encontrado: " + dataSrc.trim());
            return dataSrc.trim();
        }
        
        // Buscar data-original (para anuncios normales)
        String dataOriginal = imgElement.attr("data-original");
        if (dataOriginal != null && !dataOriginal.trim().isEmpty() && !dataOriginal.startsWith("data:image")) {
            System.out.println("   ✅ data-original encontrado: " + dataOriginal.trim());
            return dataOriginal.trim();
        }
        
        // Si no hay data-src válido, buscar src
        String src = imgElement.attr("src");
        if (src != null && !src.trim().isEmpty() && !src.startsWith("data:image")) {
            System.out.println("   ✅ src encontrado: " + src.trim());
            return src.trim();
        }
        
        System.out.println("   ❌ No se encontró URL válida en la imagen");
        return null;
    }
    
    /**
     * Normaliza una URL de imagen para asegurar que sea válida y completa
     */
    private String normalizeImageUrl(String imageUrl) {
        if (imageUrl == null || imageUrl.isEmpty()) return null;
        
        // Limpiar espacios y caracteres no deseados
        imageUrl = imageUrl.trim().replaceAll("\\s+", "");
        
        // Si es una URL relativa, convertir a absoluta
        if (!imageUrl.startsWith("http") && !imageUrl.startsWith("data:")) {
            // Si empieza con //, agregar https:
            if (imageUrl.startsWith("//")) {
                imageUrl = "https:" + imageUrl;
            }
            // Si empieza con /, agregar el dominio base
            else if (imageUrl.startsWith("/")) {
                imageUrl = YAPO_BASE_URL + imageUrl;
            }
            // Si no empieza con nada, agregar el dominio base
            else {
                imageUrl = YAPO_BASE_URL + "/" + imageUrl;
            }
        }
        
        // Remover parámetros de tamaño o calidad si existen (opcional)
        // imageUrl = imageUrl.replaceAll("\\?[^/]*$", ""); // Comentado para mantener calidad
        
        return imageUrl;
    }
    
    
    /**
     * Extrae imágenes de anuncios PRO (con carruseles)
     */
    private void extractImagesFromProAd(Element anuncio, List<String> imageUrls) {
        // Buscar carruseles de imágenes en anuncios PRO
        Elements carouselContainers = anuncio.select(".d3-photos-carousel__items, .swiper-wrapper, .photos-carousel");
        System.out.println("   Carruseles encontrados: " + carouselContainers.size());
        
        for (Element container : carouselContainers) {
            Elements carouselImages = container.select("img");
            System.out.println("   Imágenes en carrusel: " + carouselImages.size());
            
            for (int i = 0; i < carouselImages.size(); i++) {
                Element img = carouselImages.get(i);
                System.out.println("   🔍 Imagen " + (i + 1) + ": data-src='" + img.attr("data-src") + "'");
                
                String imageUrl = extractImageUrl(img);
                
                if (imageUrl != null && !imageUrl.isEmpty()) {
                    String normalizedUrl = normalizeImageUrl(imageUrl);
                    if (normalizedUrl != null && isValidVehicleImage(normalizedUrl) && !imageUrls.contains(normalizedUrl)) {
                        imageUrls.add(normalizedUrl);
                        System.out.println("   ✅ Agregada: " + normalizedUrl);
                    }
                }
            }
        }
        
        // Buscar TODAS las imágenes lazy-loaded en el anuncio (no solo si no hay carruseles)
        Elements lazyImages = anuncio.select("img[data-src]");
        System.out.println("   Imágenes lazy encontradas: " + lazyImages.size());
        
        for (Element img : lazyImages) {
            String imageUrl = extractImageUrl(img);
            if (imageUrl != null && !imageUrl.isEmpty()) {
                String normalizedUrl = normalizeImageUrl(imageUrl);
                if (normalizedUrl != null && isValidVehicleImage(normalizedUrl) && !imageUrls.contains(normalizedUrl)) {
                    imageUrls.add(normalizedUrl);
                    System.out.println("   ✅ Imagen lazy agregada: " + normalizedUrl);
                }
            }
        }
        
        // Buscar también imágenes con clases específicas de Swiper
        Elements swiperImages = anuncio.select(".swiper-lazy, .swiper-lazy-loaded, .d3-photos-carousel__photo");
        System.out.println("   Imágenes con clases Swiper: " + swiperImages.size());
        
        for (Element img : swiperImages) {
            String imageUrl = extractImageUrl(img);
            if (imageUrl != null && !imageUrl.isEmpty()) {
                String normalizedUrl = normalizeImageUrl(imageUrl);
                if (normalizedUrl != null && isValidVehicleImage(normalizedUrl) && !imageUrls.contains(normalizedUrl)) {
                    imageUrls.add(normalizedUrl);
                    System.out.println("   ✅ Imagen Swiper agregada: " + normalizedUrl);
                }
            }
        }
        
        // Si aún no tenemos suficientes imágenes, buscar cualquier imagen en el anuncio
        if (imageUrls.size() <= 1) {
            System.out.println("   ⚠️ Pocas imágenes encontradas, buscando todas las imágenes del anuncio...");
            Elements allImages = anuncio.select("img");
            System.out.println("   Imágenes totales en anuncio: " + allImages.size());
            
            for (Element img : allImages) {
                String imageUrl = extractImageUrl(img);
                if (imageUrl != null && !imageUrl.isEmpty()) {
                    String normalizedUrl = normalizeImageUrl(imageUrl);
                    if (normalizedUrl != null && isValidVehicleImage(normalizedUrl) && !imageUrls.contains(normalizedUrl)) {
                        imageUrls.add(normalizedUrl);
                        System.out.println("   ✅ Imagen adicional agregada: " + normalizedUrl);
                    }
                }
            }
        }
    }
    
    /**
     * Extrae imagen de anuncios normales (imagen única)
     */
    private void extractImagesFromNormalAd(Element anuncio, List<String> imageUrls) {
        // Para anuncios normales, buscar la imagen principal
        Element mainImage = anuncio.select(".d3-ad-tile__photo, .ad-tile__photo, .d3-ad-tile__image, .ad-tile__image").first();
        
        if (mainImage != null) {
            System.out.println("   Imagen principal encontrada");
            System.out.println("   - src: " + mainImage.attr("src"));
            System.out.println("   - data-original: " + mainImage.attr("data-original"));
            System.out.println("   - data-src: " + mainImage.attr("data-src"));
            
            String imageUrl = extractImageUrl(mainImage);
            
            if (imageUrl != null && !imageUrl.isEmpty()) {
                String normalizedUrl = normalizeImageUrl(imageUrl);
                if (normalizedUrl != null && isValidVehicleImage(normalizedUrl)) {
                    imageUrls.add(normalizedUrl);
                    System.out.println("   ✅ Imagen principal agregada: " + normalizedUrl);
                }
            }
        } else {
            System.out.println("   ⚠️ No se encontró imagen principal, buscando cualquier imagen...");
            
            // Fallback: buscar cualquier imagen en el anuncio
            Elements allImages = anuncio.select("img");
            System.out.println("   Imágenes totales encontradas: " + allImages.size());
            
            for (Element img : allImages) {
                String imageUrl = extractImageUrl(img);
                if (imageUrl != null && !imageUrl.isEmpty()) {
                    String normalizedUrl = normalizeImageUrl(imageUrl);
                    if (normalizedUrl != null && isValidVehicleImage(normalizedUrl) && !imageUrls.contains(normalizedUrl)) {
                        imageUrls.add(normalizedUrl);
                        System.out.println("   ✅ Imagen fallback agregada: " + normalizedUrl);
                        break; // Solo tomar la primera imagen válida para anuncios normales
                    }
                }
            }
        }
    }
    
}
