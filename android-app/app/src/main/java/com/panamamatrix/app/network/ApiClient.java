package com.panamamatrix.app.network;

import android.content.Context;

import com.panamamatrix.app.util.TokenStorage;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class ApiClient {
    private static volatile String currentUrl = "";
    private static volatile PanamaApiService cachedService;

    private ApiClient() {}

    public static synchronized PanamaApiService getService(String baseUrl, Context context) {
        String normalized = normalizeUrl(baseUrl);
        if (cachedService == null || !normalized.equals(currentUrl)) {
            TokenStorage tokenStorage = context != null ? new TokenStorage(context) : null;

            OkHttpClient client = new OkHttpClient.Builder()
                    .connectTimeout(5, TimeUnit.SECONDS)
                    .readTimeout(20, TimeUnit.SECONDS)
                    .writeTimeout(10, TimeUnit.SECONDS)
                    .addInterceptor(chain -> {
                        Request original = chain.request();
                        if (tokenStorage != null && tokenStorage.isAuthenticated()) {
                            String token = tokenStorage.getAccessToken();
                            if (token != null && !token.isEmpty()) {
                                Request authed = original.newBuilder()
                                        .header("Authorization", "Bearer " + token)
                                        .build();
                                return chain.proceed(authed);
                            }
                        }
                        return chain.proceed(original);
                    })
                    .build();

            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(normalized)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();

            cachedService = retrofit.create(PanamaApiService.class);
            currentUrl = normalized;
        }
        return cachedService;
    }

    public static synchronized PanamaApiService getService(String baseUrl) {
        return getService(baseUrl, null);
    }

    public static String normalizeUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) {
            return "http://10.0.2.2:8080/";
        }
        String url = rawUrl.trim();
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "http://" + url;
        }
        if (!url.endsWith("/")) {
            url = url + "/";
        }
        return url;
    }
}
