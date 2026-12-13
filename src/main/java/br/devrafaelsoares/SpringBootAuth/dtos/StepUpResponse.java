package br.devrafaelsoares.SpringBootAuth.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;

public record StepUpResponse(@JsonProperty("challenge_id") String challengeId) {}
