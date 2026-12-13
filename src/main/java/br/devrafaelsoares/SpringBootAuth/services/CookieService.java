package br.devrafaelsoares.SpringBootAuth.services;

import jakarta.servlet.http.HttpServletResponse;

public interface CookieService {

    void addAuthCookie(HttpServletResponse response, String token);

    void removeAuthCookie(HttpServletResponse response);

    void addDeviceCookie(HttpServletResponse response, String deviceToken);

    void addRefreshCookie(HttpServletResponse response, String refreshToken);

    void removeRefreshCookie(HttpServletResponse response);

}
