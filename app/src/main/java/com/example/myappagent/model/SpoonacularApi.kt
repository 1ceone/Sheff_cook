package com.example.myappagent.model

import com.example.myappagent.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface SpoonacularApi {
    @GET("recipes/complexSearch")
    suspend fun search(
        @Query("query") query: String,
        @Query("diet") diet: String? = null,
        @Query("number") number: Int = 20,
        @Query("addRecipeInformation") details: Boolean = true,
        @Query("includeIngredients") ingredients: String? = null
    ): SearchResponse

    @GET("recipes/findByIngredients")
    suspend fun byIngredients(
        @Query("ingredients") ingredients: String,
        @Query("number") number: Int = 20,
        @Query("ranking") ranking: Int = 1
    ): List<RecipeSummary>

    @GET("recipes/{id}/information")
    suspend fun detail(@Path("id") id: Int, @Query("includeNutrition") nutrition: Boolean = true): RecipeDetail

    @GET("recipes/random")
    suspend fun random(@Query("number") number: Int = 1): RandomResponse
}

object RecipeNetwork {
    val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    val api: SpoonacularApi by lazy {
        val client = OkHttpClient.Builder().callTimeout(25, java.util.concurrent.TimeUnit.SECONDS).addInterceptor { chain ->
            val url = chain.request().url.newBuilder()
                .addQueryParameter("apiKey", BuildConfig.SPOONACULAR_API_KEY).build()
            chain.proceed(chain.request().newBuilder().url(url).build())
        }.build()
        Retrofit.Builder().baseUrl("https://api.spoonacular.com/")
            .client(client).addConverterFactory(MoshiConverterFactory.create(moshi))
            .build().create(SpoonacularApi::class.java)
    }
}
