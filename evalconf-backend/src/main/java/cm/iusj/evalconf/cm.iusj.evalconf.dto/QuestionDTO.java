package cm.iusj.evalconf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestionDTO {

    private String contenu;
    private String niveauDifficulte;
    private String domaineCompetence;
    private List<String> choix;
    private String bonneReponse;
    private int points;
}