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
public class CVAnalyseDTO {

    private Long employeId;
    private List<String> competences;
    private List<String> experiences;
    private List<String> diplomes;
    private String niveauGlobal;
}