package cm.iusj.evalconf.service;

import cm.iusj.evalconf.dto.GroqRequestDTO;
import cm.iusj.evalconf.dto.GroqResponseDTO;
import cm.iusj.evalconf.dto.QuestionDTO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Service
@Slf4j
public class GroqApiService {

    @Value("${groq.api.url}")
    private String groqApiUrl;

    @Value("${groq.api.key}")
    private String groqApiKey;

    @Value("${groq.model}")
    private String groqModel;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public GroqApiService() {
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
    }

    public List<QuestionDTO> genererQuestions(
            List<String> competences,
            String niveauDifficulte,
            int nombreQuestions) {

        log.info("Génération de {} questions niveau {} pour : {}",
                nombreQuestions, niveauDifficulte, competences);

        String prompt = construirePrompt(competences, niveauDifficulte, nombreQuestions);
        String reponseJson = appellerGroq(prompt);
        return parserQuestions(reponseJson);
    }

    private String construirePrompt(List<String> competences, String niveau, int nombre) {
        return String.format("""
                Tu es un expert RH. Génère exactement %d questions
                de niveau %s pour évaluer : %s.
                
                Règles STRICTES :
                - Réponds UNIQUEMENT en JSON valide, rien d'autre
                - Chaque question a exactement 4 choix de réponse
                - Une seule bonne réponse par question
                - Questions en français
                - Niveau %s : %s
                
                Format JSON :
                [
                  {
                    "contenu": "texte de la question",
                    "niveauDifficulte": "%s",
                    "domaineCompetence": "nom du domaine",
                    "choix": ["choix A", "choix B", "choix C", "choix D"],
                    "bonneReponse": "choix A",
                    "points": %d
                  }
                ]
                """,
                nombre, niveau,
                String.join(", ", competences),
                niveau, getDescriptionNiveau(niveau),
                niveau, getPointsParNiveau(niveau)
        );
    }

    private String appellerGroq(String prompt) {

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(groqApiKey);

        GroqRequestDTO request = GroqRequestDTO.builder()
                .model(groqModel)
                .maxTokens(2000)
                .temperature(0.7)
                .messages(List.of(
                        GroqRequestDTO.Message.builder()
                                .role("system")
                                .content("Tu génères des questions d'évaluation. Tu réponds UNIQUEMENT en JSON valide.")
                                .build(),
                        GroqRequestDTO.Message.builder()
                                .role("user")
                                .content(prompt)
                                .build()
                ))
                .build();

        HttpEntity<GroqRequestDTO> entity = new HttpEntity<>(request, headers);

        try {
            ResponseEntity<GroqResponseDTO> response = restTemplate.exchange(
                    groqApiUrl,
                    HttpMethod.POST,
                    entity,
                    GroqResponseDTO.class
            );

            if (response.getBody() != null &&
                    !response.getBody().getChoices().isEmpty()) {

                String contenu = response.getBody()
                        .getChoices().get(0)
                        .getMessage()
                        .getContent();

                log.debug("Réponse brute Groq : {}", contenu);
                return contenu;
            }

        } catch (Exception e) {
            log.error("Erreur appel Groq : {}", e.getMessage());
            throw new RuntimeException("Impossible de contacter Groq : " + e.getMessage());
        }

        throw new RuntimeException("Réponse vide de Groq");
    }

    private List<QuestionDTO> parserQuestions(String json) {
        try {
            String jsonNettoye = extraireJson(json);
            return objectMapper.readValue(
                    jsonNettoye,
                    new TypeReference<List<QuestionDTO>>() {}
            );
        } catch (Exception e) {
            log.error("Erreur parsing JSON : {}", e.getMessage());
            throw new RuntimeException("Impossible de parser la réponse : " + e.getMessage());
        }
    }

    private String extraireJson(String texte) {
        int debut = texte.indexOf('[');
        int fin = texte.lastIndexOf(']');
        if (debut != -1 && fin != -1) {
            return texte.substring(debut, fin + 1);
        }
        return texte;
    }

    private String getDescriptionNiveau(String niveau) {
        return switch (niveau.toUpperCase()) {
            case "FACILE" -> "questions de base, connaissances fondamentales";
            case "INTERMEDIAIRE" -> "questions approfondies, application pratique";
            case "EXPERT" -> "questions avancées, cas complexes";
            default -> "questions de niveau standard";
        };
    }

    private int getPointsParNiveau(String niveau) {
        return switch (niveau.toUpperCase()) {
            case "FACILE" -> 1;
            case "INTERMEDIAIRE" -> 2;
            case "EXPERT" -> 3;
            default -> 1;
        };
    }
}