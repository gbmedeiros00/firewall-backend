package com.firewall.backend.controllers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.firewall.backend.dto.CredentialDTO;
import com.firewall.backend.dto.VaultHealthReport;
import com.firewall.backend.services.CredentialService;
import com.firewall.backend.services.VaultHealthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/vault")
public class VaultImportController {

    @Autowired
    private CredentialService credentialService;

    @Autowired
    private VaultHealthService healthService;

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> importCsv(
            @RequestParam("file") MultipartFile file,
            @RequestParam("mapping") String mappingJson) {
        
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode mapNode = mapper.readTree(mappingJson);
            
            String titleCol = mapNode.has("title") ? mapNode.get("title").asText() : "";
            String usernameCol = mapNode.has("username") ? mapNode.get("username").asText() : "";
            String passwordCol = mapNode.has("password") ? mapNode.get("password").asText() : "";
            String urlCol = mapNode.has("url") ? mapNode.get("url").asText() : "";

            BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8));
            String headerLine = reader.readLine();
            if (headerLine == null) return ResponseEntity.badRequest().body("Arquivo CSV vazio.");

            // Detecta automaticamente se o arquivo usa vírgula ou ponto e vírgula
            int commaCount = headerLine.length() - headerLine.replace(",", "").length();
            int semicolonCount = headerLine.length() - headerLine.replace(";", "").length();
            String delimiter = semicolonCount > commaCount ? ";" : ",";
            
            // Regex flexível: Divide ignorando o delimitador se estiver dentro de aspas duplas
            String splitRegex = delimiter + "(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)";

            String[] headers = headerLine.split(splitRegex);
            Map<String, Integer> headerIndexMap = new HashMap<>();
            for (int i = 0; i < headers.length; i++) {
                headerIndexMap.put(headers[i].replace("\"", "").trim(), i);
            }

            String line;
            int importedCount = 0;

            while ((line = reader.readLine()) != null) {
                String[] values = line.split(splitRegex);
                
                String title = extractValue(values, headerIndexMap, titleCol);
                String password = extractValue(values, headerIndexMap, passwordCol);
                
                if (title != null && !title.isEmpty() && password != null && !password.isEmpty()) {
                    CredentialDTO newCred = new CredentialDTO(null, title, extractValue(values, headerIndexMap, usernameCol), password, extractValue(values, headerIndexMap, urlCol), "Importado", null, null, null, null);
                    credentialService.saveCredential(newCred);
                    importedCount++;
                }
            }
            
            return ResponseEntity.ok(Map.of(
                "message", "Sucesso. " + importedCount + " senhas importadas e criptografadas.",
                "imported", importedCount
            ));
            
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Erro ao processar arquivo: " + e.getMessage());
        }
    }

    private String extractValue(String[] values, Map<String, Integer> headerMap, String colName) {
        if (colName == null || colName.isEmpty() || !headerMap.containsKey(colName)) return "";
        int index = headerMap.get(colName);
        return (index < values.length) ? values[index].replace("\"", "").trim() : "";
    }
}