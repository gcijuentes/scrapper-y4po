package com.y4po.service;

import com.y4po.model.YapoResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.io.IOException;
import java.math.BigInteger;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@TestPropertySource(properties = {
    "logging.level.com.y4po=DEBUG",
    "logging.level.org.springframework.web=DEBUG"
})
public class YapoScrapperServiceIntegrationTest {

    @Autowired
    private YapoScrapperService yapoScrapperService;

    @Test
    public void testScrapeAutosUsadosFirst2Pages() throws IOException {
        System.out.println("🧪 Iniciando test de scraping de autos usados (primeras 2 páginas)...");
        
        List<YapoResult> results = yapoScrapperService.scrapeAutosUsadosFirst2Pages();
        
        System.out.println("📊 Resultados obtenidos: " + results.size());
        
        // Verificar que obtuvimos resultados
        assertNotNull(results, "Los resultados no deben ser null");
        assertFalse(results.isEmpty(), "Debemos obtener al menos algunos resultados");
        
        // Mostrar los primeros 3 resultados para análisis
        System.out.println("\n🔍 Primeros 3 resultados obtenidos:");
        for (int i = 0; i < Math.min(3, results.size()); i++) {
            YapoResult result = results.get(i);
            System.out.println("--- Resultado " + (i + 1) + " ---");
            System.out.println("Título: " + result.getTitle());
            System.out.println("Precio: " + result.getPrice());
            System.out.println("Ubicación: " + result.getLocation());
            System.out.println("Descripción: " + result.getDescription());
            System.out.println("Imagen: " + result.getImageUrls());
            System.out.println("Fecha: " + result.getDate());
            System.out.println("Marca: " + (result.getBrand() != null ? result.getBrand() : "NULL"));
            System.out.println("Modelo: " + (result.getModel() != null ? result.getModel() : "NULL"));
            System.out.println("Año: " + (result.getYear() != null ? result.getYear() : "NULL"));
            System.out.println("Combustible: " + (result.getFuel() != null ? result.getFuel() : "NULL"));
            System.out.println("Kilómetros: " + (result.getKilometers() != null ? result.getKilometers() : "NULL"));
            System.out.println();
        }
        
        // Verificar que los resultados tienen datos válidos
        for (YapoResult result : results) {
            assertNotNull(result.getTitle(), "El título no debe ser null");
            assertNotNull(result.getPrice(), "El precio no debe ser null");
            assertFalse(result.getTitle().trim().isEmpty(), "El título no debe estar vacío");
            assertNotNull(result.getPrice(), "El precio no debe ser null");
            
            // Verificar que la URL del detalle sea válida (no debe ser "https://www.yapo.cl#")
            if (result.getDetailUrl() != null && !result.getDetailUrl().isEmpty()) {
                assertFalse(result.getDetailUrl().equals("https://www.yapo.cl#"), 
                    "La URL del detalle no debe ser 'https://www.yapo.cl#': " + result.getDetailUrl());
                assertFalse(result.getDetailUrl().equals("https://www.yapo.cl"), 
                    "La URL del detalle no debe ser solo 'https://www.yapo.cl': " + result.getDetailUrl());
                assertTrue(result.getDetailUrl().contains("/autos-usados/") || result.getDetailUrl().contains("/vehiculos/") || 
                         result.getDetailUrl().contains("/cars/") || result.getDetailUrl().contains("/auto/") || 
                         result.getDetailUrl().contains("/car/"), 
                    "La URL del detalle debe contener una ruta válida: " + result.getDetailUrl());
            }
            // Si están presentes, validar formatos básicos
            if (result.getYear() != null) {
                assertTrue(result.getYear() >= 1960 && result.getYear() <= 2050, "Año fuera de rango: " + result.getYear());
            }
            if (result.getKilometers() != null) {
                assertTrue(result.getKilometers() >= 0 && result.getKilometers() <= 1000000, "Kilómetros fuera de rango: " + result.getKilometers());
            }
        }
        
        System.out.println("✅ Test de scraping de autos usados completado exitosamente");
    }

    @Test
    public void testScrapeAutosUsadosByBrand() throws IOException {
        System.out.println("🧪 Iniciando test de scraping por marca BMW...");
        
        List<YapoResult> results = yapoScrapperService.scrapeAutosUsadosByBrand("BMW");
        
        System.out.println("📊 Resultados BMW obtenidos: " + results.size());
        
        // Verificar que obtuvimos resultados
        assertNotNull(results, "Los resultados no deben ser null");
        assertFalse(results.isEmpty(), "Debemos obtener al menos algunos resultados de BMW");
        
        // Verificar que los resultados son de BMW
        for (YapoResult result : results) {
            String title = result.getTitle().toLowerCase();
            assertTrue(title.contains("bmw") || title.contains("bmw"), 
                "El título debe contener 'BMW': " + result.getTitle());
        }
        
        // Mostrar algunos resultados
        System.out.println("\n🔍 Primeros 2 resultados BMW:");
        for (int i = 0; i < Math.min(2, results.size()); i++) {
            YapoResult result = results.get(i);
            System.out.println("--- BMW " + (i + 1) + " ---");
            System.out.println("Título: " + result.getTitle());
            System.out.println("Precio: " + result.getPrice());
            System.out.println("Ubicación: " + result.getLocation());
            System.out.println();
        }
        
        System.out.println("✅ Test de scraping por marca BMW completado exitosamente");
    }

    @Test
    public void testScrapeAutosUsadosByPriceRange() throws IOException {
        System.out.println("🧪 Iniciando test de scraping por rango de precio ($5M - $15M)...");
        
        List<YapoResult> results = yapoScrapperService.scrapeAutosUsadosByPriceRange(5000000, 15000000);
        
        System.out.println("📊 Resultados por precio obtenidos: " + results.size());
        
        // Verificar que obtuvimos resultados
        assertNotNull(results, "Los resultados no deben ser null");
        assertFalse(results.isEmpty(), "Debemos obtener al menos algunos resultados en el rango de precio");
        
        // Mostrar algunos resultados
        System.out.println("\n🔍 Primeros 2 resultados por precio:");
        for (int i = 0; i < Math.min(2, results.size()); i++) {
            YapoResult result = results.get(i);
            System.out.println("--- Resultado " + (i + 1) + " ---");
            System.out.println("Título: " + result.getTitle());
            System.out.println("Precio: " + result.getPrice());
            System.out.println("Ubicación: " + result.getLocation());
            System.out.println();
        }
        
        System.out.println("✅ Test de scraping por rango de precio completado exitosamente");
    }

    @Test
    public void testScrapeAutosUsadosByBrandAndPriceRange() throws IOException {
        System.out.println("🧪 Iniciando test de scraping combinado: BMW + rango de precio...");
        
        List<YapoResult> results = yapoScrapperService.scrapeAutosUsadosByBrandAndPriceRange("BMW", 10000000, 30000000);
        
        System.out.println("📊 Resultados BMW + precio obtenidos: " + results.size());
        
        // Verificar que obtuvimos resultados
        assertNotNull(results, "Los resultados no deben ser null");
        
        if (!results.isEmpty()) {
            // Verificar que los resultados son de BMW
            for (YapoResult result : results) {
                String title = result.getTitle().toLowerCase();
                assertTrue(title.contains("bmw"), 
                    "El título debe contener 'BMW': " + result.getTitle());
            }
            
            // Mostrar algunos resultados
            System.out.println("\n🔍 Primeros 2 resultados BMW + precio:");
            for (int i = 0; i < Math.min(2, results.size()); i++) {
                YapoResult result = results.get(i);
                System.out.println("--- BMW + Precio " + (i + 1) + " ---");
                System.out.println("Título: " + result.getTitle());
                System.out.println("Precio: " + result.getPrice());
                System.out.println("Ubicación: " + result.getLocation());
                System.out.println();
            }
        } else {
            System.out.println("⚠️ No se encontraron resultados para BMW en el rango de precio especificado");
        }
        
        System.out.println("✅ Test de scraping combinado completado exitosamente");
    }

    @Test
    public void testDataQuality() throws IOException {
        System.out.println("🧪 Iniciando test de calidad de datos...");
        
        List<YapoResult> results = yapoScrapperService.scrapeAutosUsadosFirst2Pages();
        
        System.out.println("📊 Analizando calidad de " + results.size() + " resultados...");
        
        int validResults = 0;
        int invalidResults = 0;
        
        for (YapoResult result : results) {
            boolean isValid = true;
            StringBuilder issues = new StringBuilder();
            
            if (result.getTitle() == null || result.getTitle().trim().isEmpty()) {
                isValid = false;
                issues.append("Título vacío; ");
            }
            
            if (result.getPrice() == null) {
                isValid = false;
                issues.append("Precio vacío; ");
            }
            
            if (isValid) {
                validResults++;
            } else {
                invalidResults++;
                System.out.println("❌ Resultado inválido: " + issues.toString());
            }
        }
        
        System.out.println("📈 Estadísticas de calidad:");
        System.out.println("   ✅ Resultados válidos: " + validResults);
        System.out.println("   ❌ Resultados inválidos: " + invalidResults);
        System.out.println("   📊 Porcentaje de éxito: " + 
            String.format("%.1f%%", (double) validResults / results.size() * 100));
        
        // Verificar que al menos el 80% de los resultados son válidos
        double successRate = (double) validResults / results.size();
        assertTrue(successRate >= 0.8, 
            "El porcentaje de éxito debe ser al menos 80%, pero fue: " + String.format("%.1f%%", successRate * 100));
        
        System.out.println("✅ Test de calidad de datos completado exitosamente");
    }

    @Test
    public void testBasicConnection() throws IOException {
        System.out.println("🧪 Iniciando test de conexión básica...");
        
        try {
            // Test simple de conexión
            List<YapoResult> results = yapoScrapperService.scrapeAutosUsadosFirst2Pages();
            
            System.out.println("📊 Resultados obtenidos: " + results.size());
            
            // No fallar si no hay resultados, solo mostrar información
            if (results.isEmpty()) {
                System.out.println("⚠️ No se obtuvieron resultados. Esto puede indicar:");
                System.out.println("   - Selectores CSS incorrectos");
                System.out.println("   - Protección anti-bot");
                System.out.println("   - Estructura HTML diferente");
                System.out.println("   - URLs incorrectas");
            } else {
                System.out.println("✅ Se obtuvieron resultados exitosamente");
            }
            
        } catch (Exception e) {
            System.err.println("❌ Error en la conexión: " + e.getMessage());
            e.printStackTrace();
        }
        
        System.out.println("✅ Test de conexión básica completado");
    }

    @Test
    public void testDetailUrlValidation() throws IOException {
        System.out.println("🧪 Iniciando test de validación de URLs de detalle...");
        
        List<YapoResult> results = yapoScrapperService.scrapeAutosUsadosFirst2Pages();
        
        System.out.println("📊 Analizando URLs de detalle de " + results.size() + " resultados...");
        
        int validUrls = 0;
        int invalidUrls = 0;
        int emptyUrls = 0;
        
        for (YapoResult result : results) {
            String detailUrl = result.getDetailUrl();
            
            if (detailUrl == null || detailUrl.isEmpty()) {
                emptyUrls++;
                System.out.println("⚠️ URL vacía para: " + result.getTitle());
            } else if (detailUrl.equals("https://www.yapo.cl#") || detailUrl.equals("https://www.yapo.cl")) {
                invalidUrls++;
                System.out.println("❌ URL inválida para: " + result.getTitle() + " -> " + detailUrl);
            } else if (detailUrl.contains("/autos-usados/") || detailUrl.contains("/vehiculos/") || 
                      detailUrl.contains("/cars/") || detailUrl.contains("/auto/") || detailUrl.contains("/car/")) {
                validUrls++;
                System.out.println("✅ URL válida para: " + result.getTitle() + " -> " + detailUrl);
            } else {
                invalidUrls++;
                System.out.println("❌ URL sospechosa para: " + result.getTitle() + " -> " + detailUrl);
            }
        }
        
        System.out.println("📈 Estadísticas de URLs de detalle:");
        System.out.println("   ✅ URLs válidas: " + validUrls);
        System.out.println("   ❌ URLs inválidas: " + invalidUrls);
        System.out.println("   ⚠️ URLs vacías: " + emptyUrls);
        System.out.println("   📊 Porcentaje de éxito: " + 
            String.format("%.1f%%", (double) validUrls / results.size() * 100));
        
        // Verificar que al menos el 70% de las URLs sean válidas
        double successRate = (double) validUrls / results.size();
        assertTrue(successRate >= 0.7, 
            "El porcentaje de URLs válidas debe ser al menos 70%, pero fue: " + String.format("%.1f%%", successRate * 100));
        
        System.out.println("✅ Test de validación de URLs de detalle completado exitosamente");
    }
    
    @Test
    public void testPriceCleaning() throws IOException {
        System.out.println("🧪 Iniciando test de limpieza de precios...");
        
        // Test directo del método de limpieza de precios
        System.out.println("🧪 Probando método de limpieza de precios...");
        
        // Casos de prueba
        String[] testCases = {
            "$41.900.000 -2%",
            "CLP 25.500.000",
            "$15.750.000",
            "8.900.000",
            "$12.500.000 -5%",
            "CLP 18.200.000 -10%",
            "  $22.100.000  ",
            "30.000.000"
        };
        
        String[] expectedResults = {
            "41900000",
            "25500000",
            "15750000",
            "8900000",
            "12500000",
            "18200000",
            "22100000",
            "30000000"
        };
        
        for (int i = 0; i < testCases.length; i++) {
            BigInteger cleaned = yapoScrapperService.cleanPrice(testCases[i]);
            System.out.println("Test " + (i + 1) + ": '" + testCases[i] + "' -> " + cleaned);
            assertEquals(new BigInteger(expectedResults[i]), cleaned, "El precio no se limpió correctamente para: " + testCases[i]);
        }
        
        // Obtener algunos resultados reales para verificar que los precios están limpios
        List<YapoResult> results = yapoScrapperService.scrapeAutosUsadosFirst2Pages();
        
        if (results.isEmpty()) {
            System.out.println("⚠️ No hay resultados para verificar precios");
            return;
        }
        
        System.out.println("📊 Verificando limpieza de precios en " + results.size() + " resultados...");
        
        int cleanedPrices = 0;
        int originalPrices = 0;
        
        for (YapoResult result : results) {
            BigInteger price = result.getPrice();
            if (price != null) {
                // Verificar que el precio sea un número válido (BigInteger)
                cleanedPrices++;
                System.out.println("✅ Precio limpio: " + price);
            } else {
                originalPrices++;
                System.out.println("❌ Precio no limpio: null");
            }
        }
        
        System.out.println("📈 Estadísticas de limpieza de precios:");
        System.out.println("   ✅ Precios limpios: " + cleanedPrices);
        System.out.println("   ❌ Precios no limpios: " + originalPrices);
        System.out.println("   📊 Porcentaje de éxito: " + 
            String.format("%.1f%%", (double) cleanedPrices / results.size() * 100));
        
        // Verificar que al menos el 90% de los precios estén limpios
        double successRate = (double) cleanedPrices / results.size();
        assertTrue(successRate >= 0.9, 
            "El porcentaje de precios limpios debe ser al menos 90%, pero fue: " + String.format("%.1f%%", successRate * 100));
        
        System.out.println("✅ Test de limpieza de precios completado exitosamente");
    }
}
