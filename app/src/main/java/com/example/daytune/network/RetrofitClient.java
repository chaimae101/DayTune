package com.example.daytune.network;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {

    private static Retrofit geoRetrofit;
    private static Retrofit weatherRetrofit;

    public static WeatherApi geoApi() {
        if (geoRetrofit == null) {
            geoRetrofit = new Retrofit.Builder()
                    .baseUrl("https://geocoding-api.open-meteo.com/")
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return geoRetrofit.create(WeatherApi.class);
    }

    public static WeatherApi weatherApi() {
        if (weatherRetrofit == null) {
            weatherRetrofit = new Retrofit.Builder()
                    .baseUrl("https://api.open-meteo.com/")
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return weatherRetrofit.create(WeatherApi.class);
    }
}
