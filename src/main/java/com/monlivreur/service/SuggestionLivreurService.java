package com.monlivreur.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.monlivreur.dto.response.LivreurResponse;
import com.monlivreur.dto.response.SuggestionLivreurResponse;
import com.monlivreur.exception.ResourceNotFoundException;
import com.monlivreur.model.Livreur;
import com.monlivreur.repository.LivreurRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class SuggestionLivreurService {

    private final LivreurRepository livreurRepository;
    private final LivreurService livreurService;
    private final ObjectMapper objectMapper;

    @Value("${anthropic.api.url:https://api.anthropic.com/v1/messages}")
    private String anthropicApiUrl;

    @Value("${anthropic.api.key:}")
    private String anthropicApiKey;

    @Value("${anthropic.api.version:2023-06-01}")
    private String anthropicApiVersion;

    @Value("${anthropic.model:claude-sonnet-4-20250514}")
    private String anthropicModel;

    @Value("${anthropic.max-tokens:300}")
    private Integer anthropicMaxTokens;

    public SuggestionLivreurResponse suggererMeilleurLivreur(String ville) {
        List<Livreur> livreurs = livreurRepository.findByVilleIgnoreCaseAndDisponibleTrueOrderByNoteMoyenneDesc(ville);

        if (livreurs.isEmpty()) {
            throw new ResourceNotFoundException("Aucun livreur disponible trouvé pour la ville : " + ville);
        }

        if (!StringUtils.hasText(anthropicApiKey)) {
            return buildLocalSuggestion(livreurs, "LOCAL_FALLBACK",
                    "Clé Anthropic absente. Suggestion locale basée sur la note, le nombre d'avis et le tarif.");
        }

        try {
            ClaudeSelection selection = requestClaudeRecommendation(ville, livreurs);
            Livreur selectedLivreur = livreurs.stream()
                    .filter(livreur -> livreur.getId().equals(selection.livreurId()))
                    .findFirst()
                    .orElseGet(() -> pickBestFallback(livreurs));

            String explanation = StringUtils.hasText(selection.explication())
                    ? selection.explication()
                    : "Claude a sélectionné ce livreur comme meilleur compromis entre note, fiabilité et tarif.";

            return buildSuggestionResponse(selectedLivreur, explanation, "CLAUDE");
        } catch (Exception ex) {
            log.warn("Impossible d'obtenir une suggestion Anthropic, utilisation du fallback local", ex);
            return buildLocalSuggestion(livreurs, "LOCAL_FALLBACK",
                    "Fallback local utilisé après un échec Anthropic. Classement basé sur la note, le nombre d'avis et le tarif.");
        }
    }

    private ClaudeSelection requestClaudeRecommendation(String ville, List<Livreur> livreurs) throws JsonProcessingException {
        String prompt = buildPrompt(ville, livreurs);
        AnthropicRequest request = new AnthropicRequest(
                anthropicModel,
                anthropicMaxTokens,
                List.of(new AnthropicMessage("user", prompt))
        );

        AnthropicResponse response = RestClient.builder()
                .build()
                .post()
                .uri(anthropicApiUrl)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .header("x-api-key", anthropicApiKey)
                .header("anthropic-version", anthropicApiVersion)
                .body(request)
                .retrieve()
                .body(AnthropicResponse.class);

        if (response == null || response.content() == null || response.content().isEmpty()) {
            throw new IllegalStateException("Réponse Anthropic vide");
        }

        String content = response.content().stream()
                .filter(block -> "text".equals(block.type()))
                .map(AnthropicContent::text)
                .filter(StringUtils::hasText)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Aucun texte exploitable dans la réponse Anthropic"));

        return objectMapper.readValue(content, ClaudeSelection.class);
    }

    private String buildPrompt(String ville, List<Livreur> livreurs) throws JsonProcessingException {
        List<Map<String, Object>> candidats = livreurs.stream()
                .map(this::toCandidateMap)
                .toList();

        return """
                Tu es un assistant de recommandation pour une API de livraison.
                Choisis le meilleur livreur disponible pour la ville demandée en équilibrant:
                1. la note moyenne la plus élevée
                2. un nombre d'avis plus élevé quand c'est pertinent
                3. un tarif raisonnable

                Ville: %s
                Candidats JSON:
                %s

                Réponds uniquement avec un JSON valide de cette forme:
                {"livreurId": 123, "explication": "raison courte en français"}
                """.formatted(ville, objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(candidats));
    }

    private Map<String, Object> toCandidateMap(Livreur livreur) {
        Map<String, Object> candidat = new LinkedHashMap<>();
        candidat.put("id", livreur.getId());
        candidat.put("nom", livreur.getUser().getNom());
        candidat.put("prenom", livreur.getUser().getPrenom());
        candidat.put("ville", livreur.getVille());
        candidat.put("typeVehicule", livreur.getTypeVehicule() == null ? "NON_PRECISE" : livreur.getTypeVehicule().name());
        candidat.put("tarif", livreur.getTarif() == null ? 0.0 : livreur.getTarif());
        candidat.put("noteMoyenne", livreur.getNoteMoyenne() == null ? 0.0 : livreur.getNoteMoyenne());
        candidat.put("nombreAvis", livreur.getNombreAvis() == null ? 0 : livreur.getNombreAvis());
        candidat.put("disponible", livreur.isDisponible());
        return candidat;
    }

    private SuggestionLivreurResponse buildLocalSuggestion(List<Livreur> livreurs, String source, String explanation) {
        return buildSuggestionResponse(pickBestFallback(livreurs), explanation, source);
    }

    private SuggestionLivreurResponse buildSuggestionResponse(Livreur livreur, String explanation, String source) {
        LivreurResponse livreurResponse = livreurService.toResponse(livreur);
        return SuggestionLivreurResponse.builder()
                .livreur(livreurResponse)
                .explication(explanation)
                .source(source)
                .build();
    }

    private Livreur pickBestFallback(List<Livreur> livreurs) {
        return livreurs.stream()
                .max(Comparator
                        .comparing((Livreur livreur) -> livreur.getNoteMoyenne() == null ? 0.0 : livreur.getNoteMoyenne())
                        .thenComparing(livreur -> livreur.getNombreAvis() == null ? 0 : livreur.getNombreAvis())
                        .thenComparing(livreur -> livreur.getTarif() == null ? Double.MAX_VALUE : -livreur.getTarif()))
                .orElseThrow(() -> new ResourceNotFoundException("Aucun livreur disponible"));
    }

    private record AnthropicRequest(
            String model,
            Integer max_tokens,
            List<AnthropicMessage> messages
    ) {
    }

    private record AnthropicMessage(
            String role,
            String content
    ) {
    }

    private record AnthropicResponse(
            List<AnthropicContent> content
    ) {
    }

    private record AnthropicContent(
            String type,
            String text
    ) {
    }

    private record ClaudeSelection(
            Long livreurId,
            String explication
    ) {
    }
}
