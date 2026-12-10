package com.example.trabalho.clinicaveterinaria.core.report;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.HashMap;

import org.springframework.core.io.ClassPathResource;

import net.sf.jasperreports.engine.JRDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.util.JRLoader;


public final class JaspersoftUtil {

    private JaspersoftUtil() {
    }

    public static byte[] gerarPdf(
            String nomeRelatorio,
            Map<String, Object> parametros,
            JRDataSource dataSource) {

        ClassPathResource resource = new ClassPathResource(
                "relatorios/" + nomeRelatorio + ".jasper");

        try (InputStream inputStream = resource.getInputStream()) {

            JasperPrint jasperPrint = JasperFillManager.fillReport(
                    inputStream,
                    new HashMap<>(parametros),
                    dataSource
            );

            return JasperExportManager.exportReportToPdf(jasperPrint);

        } catch (JRException | IOException e) {
            throw new IllegalStateException(
                    "Erro ao gerar o relatório: " + nomeRelatorio, e);
        }
    }

    public static JasperReport carregarRelatorio(String nomeRelatorio) {

        ClassPathResource resource = new ClassPathResource(
                "relatorios/" + nomeRelatorio + ".jasper");

        try (InputStream inputStream = resource.getInputStream()) {

            return (JasperReport) JRLoader.loadObject(inputStream);

        } catch (JRException | IOException e) {

            throw new IllegalStateException(
                    "Erro ao carregar o relatório: "
                            + nomeRelatorio, e);
        }
    }
}