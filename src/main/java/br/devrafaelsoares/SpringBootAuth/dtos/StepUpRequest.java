package br.devrafaelsoares.SpringBootAuth.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@AllArgsConstructor
@NoArgsConstructor
public class StepUpRequest {

    @NotBlank(message = "O desafio é obrigatório")
    @JsonProperty("challenge_id")
    private String challengeId;

    @NotBlank(message = "O código é obrigatório")
    private String code;

}
