package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.HeaderMap
import retrofit2.http.POST

@JsonClass(generateAdapter = true)
data class ChimoneyItem(
    @Json(name = "email") val email: String,
    @Json(name = "valueInUSD") val valueInUSD: Double,
    @Json(name = "phone") val phone: String? = null
)

@JsonClass(generateAdapter = true)
data class ChimoneyPayoutRequest(
    @Json(name = "chimoneys") val chimoneys: List<ChimoneyItem>,
    @Json(name = "subAccount") val subAccount: String? = null
)

@JsonClass(generateAdapter = true)
data class MomoItem(
    @Json(name = "country") val country: String,
    @Json(name = "phoneNumber") val phoneNumber: String,
    @Json(name = "phone") val phone: String? = null,
    @Json(name = "phone_number") val phone_number: String? = null,
    @Json(name = "valueInUSD") val valueInUSD: Double,
    @Json(name = "paymentMethod") val paymentMethod: String = "momo"
)

@JsonClass(generateAdapter = true)
data class MomoPayoutRequest(
    @Json(name = "momos") val momos: List<MomoItem>,
    @Json(name = "subAccount") val subAccount: String? = null
)

@JsonClass(generateAdapter = true)
data class AirtimeItem(
    @Json(name = "country") val country: String,
    @Json(name = "phoneNumber") val phoneNumber: String,
    @Json(name = "phone") val phone: String? = null,
    @Json(name = "phone_number") val phone_number: String? = null,
    @Json(name = "valueInUSD") val valueInUSD: Double
)

@JsonClass(generateAdapter = true)
data class AirtimePayoutRequest(
    @Json(name = "airtimes") val airtimes: List<AirtimeItem>,
    @Json(name = "subAccount") val subAccount: String? = null
)

@JsonClass(generateAdapter = true)
data class ChimoneyResponse(
    @Json(name = "status") val status: String,
    @Json(name = "message") val message: String? = null,
    @Json(name = "error") val error: String? = null
)

interface ChimoneyService {
    @POST("v1/payouts/chimoney")
    suspend fun payoutToChimoney(
        @HeaderMap headers: Map<String, String>,
        @Body request: ChimoneyPayoutRequest
    ): Response<ChimoneyResponse>

    @POST("v1/payouts/mobile-money")
    suspend fun payoutToMomo(
        @HeaderMap headers: Map<String, String>,
        @Body request: MomoPayoutRequest
    ): Response<ChimoneyResponse>

    @POST("v1/payouts/airtime")
    suspend fun payoutToAirtime(
        @HeaderMap headers: Map<String, String>,
        @Body request: AirtimePayoutRequest
    ): Response<ChimoneyResponse>
}
