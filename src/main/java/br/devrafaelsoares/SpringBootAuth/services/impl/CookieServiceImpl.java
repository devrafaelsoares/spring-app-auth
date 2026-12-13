package br.devrafaelsoares.SpringBootAuth.services.impl;

import br.devrafaelsoares.SpringBootAuth.config.CookieProperties;
import br.devrafaelsoares.SpringBootAuth.config.JwtProperties;
import br.devrafaelsoares.SpringBootAuth.services.CookieService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CookieServiceImpl implements CookieService {

    private final CookieProperties cookieProperties;
    private final JwtProperties jwtProperties;

    @Override
    public void addAuthCookie(HttpServletResponse response, String token) {
        ResponseCookie cookie = buildCookie(token, (int) (jwtProperties.getExpiration() / 1000));
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    @Override
    public void removeAuthCookie(HttpServletResponse response) {
        ResponseCookie cookie = buildCookie("", 0);
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    @Override
    public void addDeviceCookie(HttpServletResponse response, String deviceToken) {
        ResponseCookie cookie = buildCookie(
                cookieProperties.getDeviceName(), deviceToken, cookieProperties.getDeviceMaxAge(), cookieProperties.getPath());
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    @Override
    public void addRefreshCookie(HttpServletResponse response, String refreshToken) {
        ResponseCookie cookie = buildCookie(
                cookieProperties.getRefreshName(), refreshToken,
                (int) jwtProperties.getRefreshExpiration().toSeconds(), cookieProperties.getRefreshPath());
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    @Override
    public void removeRefreshCookie(HttpServletResponse response) {
        ResponseCookie cookie = buildCookie(cookieProperties.getRefreshName(), "", 0, cookieProperties.getRefreshPath());
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private ResponseCookie buildCookie(String value, int maxAge) {
        return buildCookie(cookieProperties.getName(), value, maxAge, cookieProperties.getPath());
    }

    private ResponseCookie buildCookie(String name, String value, int maxAge, String path) {
        ResponseCookie.ResponseCookieBuilder builder = ResponseCookie
                .from(name, value)
                .httpOnly(cookieProperties.isHttpOnly())
                .secure(cookieProperties.isSecure())
                .sameSite(cookieProperties.getSameSite())
                .path(path)
                .maxAge(maxAge);

        if (cookieProperties.getDomain() != null) {
            builder.domain(cookieProperties.getDomain());
        }

        return builder.build();
    }

}
