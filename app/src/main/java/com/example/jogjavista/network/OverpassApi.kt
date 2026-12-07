
package com.example.jogjavista.network

import com.example.jogjavista.data.OverpassResponse
import retrofit2.Call
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

interface OverpassApi {

    @FormUrlEncoded
    @POST("interpreter")
    fun getTourismPlaces(
        @Field("data") query: String
    ): Call<OverpassResponse>
}