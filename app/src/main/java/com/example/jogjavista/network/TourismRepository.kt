
package com.example.jogjavista.network

import com.example.jogjavista.data.OverpassResponse
import com.example.jogjavista.data.TourismPlace
import okhttp3.OkHttpClient
import retrofit2.*
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object TourismRepository {

    // Dua server Overpass API
    private val endpoints = listOf(
        "https://overpass.private.coffee/api/",
        "https://overpass-api.de/api/"
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(50, TimeUnit.SECONDS)
        .writeTimeout(50, TimeUnit.SECONDS)
        .callTimeout(60, TimeUnit.SECONDS)
        .addInterceptor { chain ->

            val request = chain.request()
                .newBuilder()
                .header(
                    "User-Agent",
                    "JogjaVista/1.0 Android Application"
                )
                .build()

            chain.proceed(request)
        }
        .build()

    private val apis = endpoints.map { endpoint ->

        Retrofit.Builder()
            .baseUrl(endpoint)
            .client(client)
            .addConverterFactory(
                GsonConverterFactory.create()
            )
            .build()
            .create(OverpassApi::class.java)
    }

    // Cache pencarian
    var cachedPlaces: List<TourismPlace> = emptyList()
        private set

    private val searchCache =
        mutableMapOf<String, List<TourismPlace>>()

    private var activeCall: Call<OverpassResponse>? = null

    private var requestVersion = 0

    // Membersihkan kata kunci pencarian
    private fun sanitizeKeyword(
        keyword: String
    ): String {

        return keyword.trim()
            .filter {
                it.isLetterOrDigit() ||
                        it.isWhitespace() ||
                        it == '-' ||
                        it == '\''
            }
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    // Membatalkan pencarian sebelumnya
    fun cancelSearch() {

        requestVersion++

        activeCall?.cancel()
        activeCall = null
    }

    // Fungsi utama pencarian wisata
    fun fetchPlaces(
        keyword: String,
        callback: (Result<List<TourismPlace>>) -> Unit
    ) {

        cancelSearch()

        val currentVersion = requestVersion

        val safeKeyword = sanitizeKeyword(keyword)
        val cacheKey = safeKeyword.lowercase()

        // Validasi kata kunci
        if (safeKeyword.length < 3) {

            callback(
                Result.failure(
                    Exception(
                        "Masukkan minimal 3 karakter."
                    )
                )
            )

            return
        }

        // Mengambil hasil dari cache
        if (searchCache.containsKey(cacheKey)) {

            val cached = searchCache[cacheKey] ?: emptyList()

            cachedPlaces = cached

            callback(Result.success(cached))

            return
        }

        // Kueri berdasarkan nama destinasi
        val query = """
            [out:json][timeout:25];

            (
              nwr
                ["name"~"${safeKeyword}",i]
                ["tourism"]
                (-8.205346,110.003609,-7.541897,110.834633);

              nwr
                ["name"~"${safeKeyword}",i]
                ["historic"]
                (-8.205346,110.003609,-7.541897,110.834633);
            );

            out center tags;
        """.trimIndent()

        // Mengirim request ke endpoint
        fun executeRequest(endpointIndex: Int) {

            if (currentVersion != requestVersion) return

            val call = apis[endpointIndex]
                .getTourismPlaces(query)

            activeCall = call

            call.enqueue(
                object : Callback<OverpassResponse> {

                    override fun onResponse(
                        call: Call<OverpassResponse>,
                        response: Response<OverpassResponse>
                    ) {

                        if (currentVersion != requestVersion) {
                            return
                        }

                        if (response.isSuccessful) {

                            val body = response.body()

                            if (body == null) {

                                activeCall = null

                                callback(
                                    Result.failure(
                                        Exception(
                                            "Respons API kosong."
                                        )
                                    )
                                )

                                return
                            }

                            if (!body.remark.isNullOrBlank()) {

                                activeCall = null

                                callback(
                                    Result.failure(
                                        Exception(body.remark)
                                    )
                                )

                                return
                            }

                            val places = body.elements
                                .mapNotNull {
                                    it.toTourismPlace()
                                }
                                .distinctBy {
                                    it.id
                                }
                                .sortedBy {
                                    it.name
                                }

                            // Simpan hasil, termasuk hasil kosong
                            cachedPlaces = places
                            searchCache[cacheKey] = places

                            activeCall = null

                            // Hasil kosong bukan error server
                            callback(
                                Result.success(places)
                            )

                        } else {

                            val status = response.code()

                            // Tutup error body sebelum mencoba server cadangan
                            response.errorBody()?.close()

                            // Fallback hanya sekali untuk
                            // error sementara dari server
                            if (
                                status in listOf(502, 503, 504) &&
                                endpointIndex < apis.lastIndex
                            ) {

                                executeRequest(
                                    endpointIndex + 1
                                )

                                return
                            }

                            activeCall = null

                            val message = when (status) {

                                429 ->
                                    "HTTP 429: Permintaan terlalu banyak. Coba lagi nanti."

                                502, 503, 504 ->
                                    "HTTP $status: Kedua server Overpass sedang sibuk."

                                400 ->
                                    "HTTP 400: Kueri API tidak valid."

                                else ->
                                    "HTTP $status: ${response.message()}"
                            }

                            callback(
                                Result.failure(
                                    Exception(message)
                                )
                            )
                        }
                    }

                    override fun onFailure(
                        call: Call<OverpassResponse>,
                        t: Throwable
                    ) {

                        if (currentVersion != requestVersion) {
                            return
                        }

                        if (call.isCanceled) return

                        // Mencoba endpoint kedua jika
                        // terjadi gangguan koneksi server pertama
                        if (endpointIndex < apis.lastIndex) {

                            executeRequest(
                                endpointIndex + 1
                            )

                            return
                        }

                        activeCall = null

                        callback(
                            Result.failure(
                                Exception(
                                    "Koneksi Overpass gagal: ${t.localizedMessage}"
                                )
                            )
                        )
                    }
                }
            )
        }

        executeRequest(0)
    }
}