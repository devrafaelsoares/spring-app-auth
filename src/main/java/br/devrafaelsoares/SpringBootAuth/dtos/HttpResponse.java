package br.devrafaelsoares.SpringBootAuth.dtos;

import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Builder
@RequiredArgsConstructor
public class HttpResponse<T> {

    private final LocalDateTime moment = LocalDateTime.now();
    private final T data;
    private final String message;
    private final int status;

}
