package com.example.daytune.network;

import com.example.daytune.network.model.GeoResponse;
import com.example.daytune.network.model.WeatherResponse;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface WeatherApi {

    @GET("v1/search")
    Call<GeoResponse> geocodeCity(
            @Query("name") String city,
            @Query("count") int count,
            @Query("language") String language,
            @Query("format") String format
    );

    @GET("v1/forecast")
    Call<WeatherResponse> getCurrentWeather(
            @Query("latitude") double lat,
            @Query("longitude") double lon,
            @Query("current_weather") boolean currentWeather
    );
}
